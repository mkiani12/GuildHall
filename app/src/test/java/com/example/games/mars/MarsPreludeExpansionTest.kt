package com.example.games.mars

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsBotAi
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsPromptKind
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.model.MarsTag
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsCorpSelectionOverlay
import com.example.games.mars.ui.screens.MarsMatchWorkspaceScreen
import com.example.games.mars.ui.screens.MarsPassAndPlaySetupScreen
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsStateCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MarsPreludeExpansionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun twoSeats(botSecond: Boolean = false) = listOf(
        MarsSeatConfig(id = "p1", name = "Aria", isBot = false),
        MarsSeatConfig(id = "p2", name = "Kian", isBot = botSecond),
    )

    @Test
    fun `prelude catalog has exact 35 preludes 7 project cards 5 corporations and preserves vanilla counts`() {
        assertEquals(35, MarsCardCatalog.preludeCards.size)
        assertTrue(MarsCardCatalog.preludeCards.all { it.category == MarsCardCategory.PRELUDE_PINK && it.isPreludeExpansion })
        assertEquals(35, MarsCardCatalog.preludeCards.map { it.id }.distinct().size)

        assertEquals(7, MarsCardCatalog.preludeProjectCards.size)
        assertTrue(MarsCardCatalog.preludeProjectCards.all { it.isPreludeExpansion })

        // Base + Corporate Era counts untouched when preludeEnabled = false
        assertEquals(208, MarsCardCatalog.allCards.size)
        assertEquals(208, MarsCardCatalog.deckForRuleset(corporateEra = true, preludeEnabled = false).size)
        assertEquals(215, MarsCardCatalog.deckForRuleset(corporateEra = true, preludeEnabled = true).size)
        assertEquals(144, MarsCardCatalog.deckForRuleset(corporateEra = false, preludeEnabled = true).size)

        assertEquals(12, MarsCorpCatalog.playableCorps(corporateEra = true, preludeEnabled = false).size)
        assertEquals(17, MarsCorpCatalog.playableCorps(corporateEra = true, preludeEnabled = true).size)
        assertEquals(15, MarsCorpCatalog.playableCorps(corporateEra = false, preludeEnabled = true).size)
    }

    @Test
    fun `solo prelude sets 12 generations and deals 4 preludes requiring 2 to start`() {
        val solo = MarsRulesEngine.createMatch(
            matchId = "solo_prelude",
            mode = MarsPlayMode.SOLO_14_GEN,
            seats = listOf(MarsSeatConfig(id = "p1", name = "Commander", isBot = false)),
            corporateEra = true,
            draftEnabled = false,
            preludeEnabled = true,
            seed = 77L,
        )

        assertTrue(solo.preludeEnabled)
        assertEquals(12, solo.maxSoloGenerations)
        assertEquals(4, solo.players.first().offeredPreludeIds.size)
        assertEquals(31, solo.preludeDeckIds.size)

        // Confirming with only 1 Prelude must fail validation
        val invalidConfirm = MarsRulesEngine.applyAction(
            solo,
            MarsPlayerAction(
                kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                playerId = "p1",
                corporationId = MarsCorpCatalog.BEGINNER,
                preludeIds = solo.players.first().offeredPreludeIds.take(1),
            ),
        )
        assertTrue(invalidConfirm.isFailure)

        // Confirming with 2 Preludes transitions into MARS_PRELUDE phase and Moshi round-trips cleanly
        val chosen2 = solo.players.first().offeredPreludeIds.take(2)
        val afterConfirm = MarsRulesEngine.applyAction(
            solo,
            MarsPlayerAction(
                kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                playerId = "p1",
                corporationId = MarsCorpCatalog.BEGINNER,
                preludeIds = chosen2,
            ),
        ).getOrThrow()

        assertEquals(MarsPhase.MARS_PRELUDE, afterConfirm.phase)
        assertEquals(chosen2, afterConfirm.players.first().pendingPreludeIds)
        assertEquals(2, afterConfirm.preludeDiscardIds.size)

        val decoded = MarsStateCodec.decodeState(MarsStateCodec.encodeState(afterConfirm))
        assertNotNull(decoded)
        assertEquals(afterConfirm.phase, decoded!!.phase)
        assertEquals(afterConfirm.maxSoloGenerations, decoded.maxSoloGenerations)
        assertEquals(chosen2, decoded.players.first().pendingPreludeIds)
    }

    @Test
    fun `point luna valley trust cheung shing vitor and robinson industries work per official rules`() {
        val base = MarsRulesEngine.createMatch(
            matchId = "corp_powers",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = twoSeats(),
            corporateEra = true,
            draftEnabled = false,
            preludeEnabled = true,
            seed = 123L,
        )

        // 1. Point Luna draws on startup (own Earth tag) and Earth Preludes
        val lunaStart = base.copy(
            players = listOf(
                base.players[0].copy(
                    offeredCorpIds = listOf(MarsCorpCatalog.POINT_LUNA, MarsCorpCatalog.CREDICOR),
                    offeredPreludeIds = listOf("p01_allied_banks", "p08_donation", "p27_power_generation", "p20_metals_company"),
                ),
                base.players[1].copy(
                    offeredCorpIds = listOf(MarsCorpCatalog.VALLEY_TRUST, MarsCorpCatalog.CREDICOR),
                    offeredPreludeIds = listOf("p20_metals_company", "p33_supply_drop", "p27_power_generation", "p08_donation"),
                ),
            ),
        )
        val s1 = MarsRulesEngine.applyAction(
            lunaStart,
            MarsPlayerAction(
                kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                playerId = "p1",
                corporationId = MarsCorpCatalog.POINT_LUNA,
                cardIds = emptyList(),
                preludeIds = listOf("p01_allied_banks", "p08_donation"),
            ),
        ).getOrThrow()
        assertEquals(1, s1.playerById("p1")!!.handCardIds.size) // +1 from Point Luna's Earth tag

        val s2 = MarsRulesEngine.applyAction(
            s1,
            MarsPlayerAction(
                kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                playerId = "p2",
                corporationId = MarsCorpCatalog.VALLEY_TRUST,
                cardIds = emptyList(),
                preludeIds = listOf("p20_metals_company", "p33_supply_drop"),
            ),
        ).getOrThrow()
        assertEquals(MarsPhase.MARS_PRELUDE, s2.phase)

        // p1 plays Allied Banks (Earth tag) -> Point Luna draws another card + +4 MC prod + 3 MC
        val handBefore = s2.playerById("p1")!!.handCardIds.size
        val s3 = MarsRulesEngine.applyAction(
            s2,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = "p1", cardId = "p01_allied_banks"),
        ).getOrThrow()
        assertEquals(handBefore + 1, s3.playerById("p1")!!.handCardIds.size)
        assertEquals(4, s3.playerById("p1")!!.production.mc)
        assertEquals(41, s3.playerById("p1")!!.resources.mc)

        // p1 plays Donation (+21 M€) -> advances turn to p2 in MARS_PRELUDE
        val s4 = MarsRulesEngine.applyAction(
            s3,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = "p1", cardId = "p08_donation"),
        ).getOrThrow()
        assertEquals("p2", s4.activePlayer!!.id)

        // p2 plays both simple Preludes -> transitions to MARS_ACTION with p1 first player
        val s5 = MarsRulesEngine.applyAction(
            s4,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = "p2", cardId = "p20_metals_company"),
        ).getOrThrow()
        val s6 = MarsRulesEngine.applyAction(
            s5,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = "p2", cardId = "p33_supply_drop"),
        ).getOrThrow()
        assertEquals(MarsPhase.MARS_ACTION, s6.phase)
        assertEquals("p1", s6.activePlayer!!.id)

        // Pass turn from p1 to p2 (Valley Trust) -> Valley Trust's mandatory Gen 1 first action opens CHOOSE_VALLEY_TRUST_PRELUDE!
        val afterP1Pass = MarsRulesEngine.applyAction(
            s6,
            MarsPlayerAction(kind = MarsActionKind.PASS_GENERATION, playerId = "p1"),
        ).getOrThrow()
        assertEquals("p2", afterP1Pass.activePlayer!!.id)
        assertEquals(MarsPromptKind.CHOOSE_VALLEY_TRUST_PRELUDE, afterP1Pass.pendingPrompt?.kind)
        assertEquals(3, afterP1Pass.pendingPrompt?.candidateCardIds?.size)

        val pickedValley = afterP1Pass.pendingPrompt!!.candidateCardIds.first()
        val afterValleyResolve = MarsRulesEngine.applyAction(
            afterP1Pass,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_CARD_PROMPT, playerId = "p2", cardId = pickedValley),
        ).getOrThrow()
        assertEquals(1, afterValleyResolve.playerById("p2")!!.actionsTakenThisTurn)

        // 2. Verify Cheung Shing MARS (-2 Building) & Vitor (Free Award + +3 M€ on >=0 VP card, not -VP card) & Robinson Industries
        val pCheung = MarsPlayerState(
            seatIndex = 0,
            id = "c1",
            name = "Cheung",
            corporationId = MarsCorpCatalog.CHEUNG_SHING_MARS,
            resources = MarsResourceBundle(mc = 40),
            handCardIds = listOf("p36_house_printing"),
        )
        assertEquals(8, MarsRulesEngine.effectiveCardCost(pCheung, MarsCardCatalog.get("p36_house_printing")!!))

        val vitorState = base.copy(
            phase = MarsPhase.MARS_ACTION,
            activePlayerIndex = 0,
            players = listOf(
                MarsPlayerState(
                    seatIndex = 0,
                    id = "p1",
                    name = "VitorPlayer",
                    corporationId = MarsCorpCatalog.VITOR,
                    resources = MarsResourceBundle(mc = 45),
                    handCardIds = listOf("p36_house_printing", "c097_nuclear_zone"),
                    corpFirstActionDone = true,
                    setupConfirmed = true,
                ),
                base.players[1].copy(
                    id = "p2",
                    corporationId = MarsCorpCatalog.ROBINSON_INDUSTRIES,
                    resources = MarsResourceBundle(mc = 20),
                    production = MarsResourceBundle(mc = 0, steel = 1, titanium = 1, plants = 1, energy = 1, heat = 1),
                    setupConfirmed = true,
                ),
            ),
        )
        // House Printing costs 10, gives 1 VP -> Vitor refunds +3 M€ -> net 38 M€
        val afterPositiveVp = MarsRulesEngine.applyAction(
            vitorState,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = "p36_house_printing"),
        ).getOrThrow()
        assertEquals(38, afterPositiveVp.playerById("p1")!!.resources.mc)

        // Nuclear Zone costs 10, gives -2 VP -> Vitor does NOT refund +3 M€ -> 28 M€
        val afterNegativeVp = MarsRulesEngine.applyAction(
            afterPositiveVp,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = "c097_nuclear_zone"),
        ).getOrThrow()
        assertEquals(28, afterNegativeVp.playerById("p1")!!.resources.mc)

        // Resolve Nuclear Zone tile -> auto-advances turn to Robinson Industries (p2), which boosts sole lowest track MC (0 -> +1)
        val nucHex = afterNegativeVp.pendingPrompt!!.validHexIds.first()
        val p2Turn = MarsRulesEngine.applyAction(
            afterNegativeVp,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_HEX_PROMPT, playerId = "p1", hexId = nucHex),
        ).getOrThrow()
        assertEquals("p2", p2Turn.activePlayer!!.id)
        val afterRobinson = MarsRulesEngine.applyAction(
            p2Turn,
            MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = "p2", cardId = MarsCorpCatalog.ROBINSON_INDUSTRIES),
        ).getOrThrow()
        assertEquals(16, afterRobinson.playerById("p2")!!.resources.mc)
        assertEquals(1, afterRobinson.playerById("p2")!!.production.mc)
    }

    @Test
    fun `ecology experts experimental forest wild tag lava tube settlement and psychrophiles work cleanly`() {
        val hexes = TharsisAtlas.createInitialHexes()
        val match = MarsRulesEngine.createMatch(
            matchId = "special_prelude",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = twoSeats(),
            corporateEra = true,
            draftEnabled = false,
            preludeEnabled = true,
            seed = 99L,
        )

        // 1. Experimental Forest places Greenery + reveals 2 Plant-tagged cards; Tharsis still gets opening City after Prelude!
        val preludeState = match.copy(
            phase = MarsPhase.MARS_PRELUDE,
            activePlayerIndex = 0,
            players = listOf(
                MarsPlayerState(
                    seatIndex = 0,
                    id = "p1",
                    name = "Aria",
                    corporationId = MarsCorpCatalog.THARSIS_REPUBLIC,
                    resources = MarsResourceBundle(mc = 40),
                    handCardIds = listOf("c072_birds"), // Birds requires 13% O2!
                    pendingPreludeIds = listOf("p10_ecology_experts", "p12_experimental_forest"),
                    setupConfirmed = true,
                ),
                match.players[1].copy(pendingPreludeIds = emptyList(), setupConfirmed = true),
            ),
        )
        val afterEco = MarsRulesEngine.applyAction(
            preludeState,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = "p1", cardId = "p10_ecology_experts"),
        ).getOrThrow()
        assertEquals(MarsPromptKind.PLAY_CARD_FROM_PRELUDE, afterEco.pendingPrompt?.kind)
        assertTrue("c072_birds" in afterEco.pendingPrompt!!.candidateCardIds)

        val afterBirds = MarsRulesEngine.applyAction(
            afterEco,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_CARD_PROMPT, playerId = "p1", cardId = "c072_birds"),
        ).getOrThrow()
        assertTrue("c072_birds" in afterBirds.playerById("p1")!!.playedCardIds)
        assertEquals(MarsPhase.MARS_PRELUDE, afterBirds.phase)

        val afterForest = MarsRulesEngine.applyAction(
            afterBirds,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = "p1", cardId = "p12_experimental_forest"),
        ).getOrThrow()
        assertEquals(MarsPromptKind.PLACE_TILE, afterForest.pendingPrompt?.kind)
        assertEquals(2, afterForest.playerById("p1")!!.handCardIds.count { cid ->
            MarsTag.PLANT in MarsCardCatalog.get(cid)!!.tags
        })

        // Placing Greenery finishes MARS_PRELUDE -> enters MARS_ACTION -> queues Tharsis Republic mandatory Gen 1 City!
        val afterGreeneryHex = MarsRulesEngine.applyAction(
            afterForest,
            MarsPlayerAction(
                kind = MarsActionKind.RESOLVE_HEX_PROMPT,
                playerId = "p1",
                hexId = afterForest.pendingPrompt!!.validHexIds.first(),
            ),
        ).getOrThrow()
        assertEquals(MarsPhase.MARS_ACTION, afterGreeneryHex.phase)
        assertEquals(MarsPromptKind.PLACE_TILE, afterGreeneryHex.pendingPrompt?.kind)
        assertEquals(MarsCorpCatalog.THARSIS_REPUBLIC, afterGreeneryHex.pendingPrompt?.sourceCardId)

        // 2. Wild Tag (Research Coordination): satisfies tag requirement for Builder & Space Hotels without counting toward Scientist Award!
        val wildPlayer = MarsPlayerState(
            seatIndex = 0,
            id = "w1",
            name = "WildTest",
            corporationId = MarsCorpCatalog.INVENTRIX,
            resources = MarsResourceBundle(mc = 40),
            playedCardIds = listOf("p40_research_coordination", "p28_research_network"),
            handCardIds = listOf("p42_space_hotels"), // Requires 2 Earth tags -> 2 Wild tags cover both!
        )
        val checkHotels = MarsRulesEngine.evaluateCardPlayability(match, wildPlayer, MarsCardCatalog.get("p42_space_hotels")!!)
        assertTrue(checkHotels.canPlay)
        assertEquals(2, MarsRulesEngine.milestoneProgress(match, wildPlayer, MarsMilestone.BUILDER).first)
        assertEquals(1, MarsRulesEngine.awardScoreForPlayer(match, wildPlayer, MarsAward.SCIENTIST)) // Inventrix has 1 Science; Wild does NOT boost Scientist!

        // 3. Lava Tube Settlement places City on volcanic hex even adjacent to an existing city!
        val volcanicHex = hexes.first { it.isVolcanic }
        val adjCityHex = TharsisAtlas.neighborsOf(volcanicHex, hexes).first { !it.isOffBoard && !it.isOceanReserved }
        val crowdedHexes = hexes.map {
            if (it.id == adjCityHex.id) it.copy(tileType = com.example.games.mars.model.MarsTileType.CITY, ownerId = "p2") else it
        }
        val lavaValid = TharsisAtlas.validHexIdsForTile(
            com.example.games.mars.model.MarsTileType.CITY,
            "p1",
            crowdedHexes,
            "p37_lava_tube_settlement",
        )
        assertTrue(volcanicHex.id in lavaValid)

        // 4. Psychrophiles accumulates microbes and spends them at 2 M€ each for Plant cards!
        val psychoActionState = match.copy(
            phase = MarsPhase.MARS_ACTION,
            activePlayerIndex = 0,
            players = listOf(
                MarsPlayerState(
                    seatIndex = 0,
                    id = "p1",
                    name = "Aria",
                    corporationId = MarsCorpCatalog.CREDICOR,
                    resources = MarsResourceBundle(mc = 10),
                    playedCardIds = listOf("p39_psychrophiles"),
                    cardResources = mapOf("p39_psychrophiles" to 3), // 6 M€ for Plant cards
                    handCardIds = listOf("c022_black_polar_dust"),
                ),
                match.players[1],
            ),
        )
        val plantCard = MarsCardCatalog.allCards.first { MarsTag.PLANT in it.tags && it.cost in 10..15 && it.requirement.minTemp == null && it.requirement.minOxygen == null && it.requirement.minOceans == null }
        val stateWithPlantCard = psychoActionState.copy(
            players = listOf(
                psychoActionState.players[0].copy(handCardIds = listOf(plantCard.id)),
                psychoActionState.players[1],
            ),
        )
        val pCardCheck = MarsRulesEngine.evaluateCardPlayability(stateWithPlantCard, stateWithPlantCard.players[0], plantCard)
        assertTrue(pCardCheck.canPlay)
        assertTrue(pCardCheck.suggestedPayment.psychrophilesMicrobes > 0)
        val afterPlantPlay = MarsRulesEngine.applyAction(
            stateWithPlantCard,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = plantCard.id),
        ).getOrThrow()
        assertTrue((afterPlantPlay.playerById("p1")!!.cardResources["p39_psychrophiles"] ?: 0) < 3)

        // 5. Unaffordable Paid Prelude fallback discards for +15 M€
        val brokePreludeState = match.copy(
            phase = MarsPhase.MARS_PRELUDE,
            activePlayerIndex = 0,
            players = listOf(
                MarsPlayerState(
                    seatIndex = 0,
                    id = "p1",
                    name = "Broke",
                    corporationId = MarsCorpCatalog.PHOBOLOG,
                    resources = MarsResourceBundle(mc = 1),
                    pendingPreludeIds = listOf("p06_business_empire"), // Costs 6 M€
                    setupConfirmed = true,
                ),
                match.players[1].copy(pendingPreludeIds = emptyList(), setupConfirmed = true),
            ),
        )
        val afterFallback = MarsRulesEngine.applyAction(
            brokePreludeState,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = "p1", cardId = "p06_business_empire"),
        ).getOrThrow()
        assertEquals(16, afterFallback.playerById("p1")!!.resources.mc)
        assertEquals(MarsPhase.MARS_ACTION, afterFallback.phase)
    }

    @Test
    fun `bots cleanly complete full prelude setup and prelude play phase without getting stuck`() {
        var state = MarsRulesEngine.createMatch(
            matchId = "bot_prelude_sim",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig(id = "b1", name = "Bot1", isBot = true),
                MarsSeatConfig(id = "b2", name = "Bot2", isBot = true),
                MarsSeatConfig(id = "b3", name = "Bot3", isBot = true),
            ),
            corporateEra = true,
            draftEnabled = true,
            preludeEnabled = true,
            seed = 2026L,
        )

        var safetySteps = 0
        while (state.phase != MarsPhase.MARS_ACTION && safetySteps < 60) {
            safetySteps++
            val botId = state.pendingPrompt?.playerId ?: when (state.phase) {
                MarsPhase.MARS_CORP_SELECT -> state.players.first { !it.setupConfirmed }.id
                MarsPhase.MARS_PRELUDE -> state.activePlayer!!.id
                else -> error("Unexpected phase ${state.phase}")
            }
            val move = MarsBotAi.chooseNextAction(state, botId)
            assertNotNull("Bot $botId must produce action in ${state.phase}", move)
            state = MarsRulesEngine.applyAction(state, move!!).getOrThrow()
        }

        assertEquals(MarsPhase.MARS_ACTION, state.phase)
        assertTrue(state.players.all { it.pendingPreludeIds.isEmpty() })
        assertTrue(state.players.any { it.playedCardIds.isNotEmpty() })
    }

    @Test
    fun `setup screen prelude toggle updates solo limit label to 12-Gen`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MarsSessionViewModel(app)

        composeTestRule.setContent {
            val uiState by vm.uiState.collectAsState()
            GuildHallTheme(isPersian = false, darkTheme = true) {
                MarsPassAndPlaySetupScreen(
                    uiState = uiState,
                    viewModel = vm,
                    onStartMatch = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("mars_mode_solo_btn").assertTextContains("14-Gen Solo", substring = true)
        composeTestRule.onNodeWithTag("mars_pnp_settings_summary").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_prelude_toggle_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guild_match_settings_done_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_mode_solo_btn").performScrollTo().assertTextContains("12-Gen Solo", substring = true)
    }

    @Test
    fun `corp overlay requires 2 preludes and transitions into prelude launch deck in Persian Light theme`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MarsSessionViewModel(app)
        vm.setPreludeEnabled(true)
        vm.startLocalMatch()
        val match = vm.uiState.value.matchState!!
        assertTrue(match.preludeEnabled)
        val p1 = match.players.first()

        composeTestRule.setContent {
            val uiState by vm.uiState.collectAsState()
            GuildHallTheme(isPersian = true, darkTheme = false) {
                if (uiState.matchState?.phase == MarsPhase.MARS_CORP_SELECT) {
                    MarsCorpSelectionOverlay(
                        player = uiState.matchState!!.players.first(),
                        strings = MarsStringBundle(isPersian = true),
                        onConfirm = { corpId, kept, preludes ->
                            vm.confirmCorpSelection(p1.id, corpId, kept, preludes)
                        },
                    )
                } else {
                    MarsMatchWorkspaceScreen(
                        uiState = uiState,
                        viewModel = vm,
                        onExitToHub = {},
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("mars_confirm_corp_btn").assertIsNotEnabled()
        p1.offeredPreludeIds.take(2).forEach { pid ->
            composeTestRule.onNodeWithTag("mars_corp_select_list").performScrollToKey("pre_$pid")
            composeTestRule.onNodeWithTag("mars_prelude_option_$pid").performClick()
        }
        composeTestRule.onNodeWithTag("mars_confirm_corp_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        val latest = vm.uiState.value.matchState!!
        latest.players.drop(1).forEach { botP ->
            if (!botP.setupConfirmed) {
                vm.confirmCorpSelection(botP.id, MarsCorpCatalog.BEGINNER, emptyList(), botP.offeredPreludeIds.take(2))
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(MarsPhase.MARS_PRELUDE, vm.uiState.value.matchState?.phase)
        composeTestRule.onNodeWithTag("mars_prelude_play_panel").assertIsDisplayed()
        val firstPrelude = vm.uiState.value.matchState!!.players.first().pendingPreludeIds.first()
        composeTestRule.onNodeWithTag("mars_prelude_play_list").performScrollToKey(firstPrelude)
        composeTestRule.onNodeWithTag("mars_play_prelude_$firstPrelude").assertIsDisplayed()
    }
}
