package com.example.games.mars

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.core.theme.GuildHallTheme
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.engine.MarsBotAi
import com.example.games.mars.engine.MarsLogFilterMode
import com.example.games.mars.engine.MarsLogGroupingHelper
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsLogCategory
import com.example.games.mars.model.MarsLogEntry
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsTelemetryLogDialog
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
class MarsTelemetryLogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun multiGenerationSimulationPopulatesStructuredLogWithCardDetailsAndProduction() {
        var state = MarsRulesEngine.createMatch(
            matchId = "telemetry_sim",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig(id = "bot_1", name = "Ares AI", isBot = true, colorHex = 0xFFEF6C00L),
                MarsSeatConfig(id = "bot_2", name = "Helios AI", isBot = true, colorHex = 0xFF1E88E5L),
                MarsSeatConfig(id = "bot_3", name = "Tharsis AI", isBot = true, colorHex = 0xFF43A047L),
            ),
            corporateEra = true,
            draftEnabled = true,
            seed = 202501L,
        )

        var steps = 0
        while (state.phase != MarsPhase.MARS_GAME_OVER && state.generation < 3 && steps < 2500) {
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
            assertNotNull("Bot $actorId must return action in phase ${state.phase}", action)
            state = MarsRulesEngine.applyAction(state, action!!).getOrThrow()
            steps++
        }

        assertTrue("Expected simulation to advance at least to Gen 2", state.generation >= 2)
        assertTrue("turnLog must remain populated", state.turnLog.isNotEmpty())
        assertTrue("structuredLog must be populated", state.structuredLog.isNotEmpty())

        val generationsSeen = state.structuredLog.map { it.generation }.toSet()
        assertTrue("Expected structuredLog entries across multiple generations", generationsSeen.size >= 2)
        assertTrue(
            "Expected CORPORATION entries",
            state.structuredLog.any { it.category == MarsLogCategory.CORPORATION }
        )

        val playedEntries = state.structuredLog.filter { it.category == MarsLogCategory.CARD_PLAYED }
        assertTrue("Expected at least one CARD_PLAYED entry across two generations", playedEntries.isNotEmpty())
        assertTrue(
            "CARD_PLAYED entries should specify cardId, paidCostMc, and paymentSummary",
            playedEntries.all { !it.cardId.isNullOrBlank() && it.paidCostMc != null && it.paymentSummary.isNotBlank() }
        )

        val tileEntries = state.structuredLog.filter { it.category == MarsLogCategory.TILE_PLACED }
        if (tileEntries.isNotEmpty()) {
            assertTrue(
                "TILE_PLACED entries should include hexLabel",
                tileEntries.any { it.hexLabel.isNotBlank() }
            )
        }

        assertTrue(
            "Expected GENERATION production breakdown entries",
            state.structuredLog.any { it.category == MarsLogCategory.GENERATION && it.detailEn.contains("M€") }
        )
    }

    @Test
    fun codecRoundTripAndLegacyTurnLogFallbackWorkCleanly() {
        val sampleCard = MarsCardCatalog.byId["c128_ecological_zone"] ?: MarsCardCatalog.allCards.first()
        val structured = listOf(
            MarsLogEntry(
                id = 1,
                generation = 1,
                category = MarsLogCategory.CORPORATION,
                actorPlayerId = "p2",
                actorName = "Rival Bot",
                actorColorHex = 0xFF1E88E5L,
                titleEn = "Selected Corporation",
                titleFa = "انتخاب شرکت",
                detailEn = "Chose Saturn Systems",
                detailFa = "شرکت Saturn Systems را انتخاب کرد",
            ),
            MarsLogEntry(
                id = 2,
                generation = 2,
                category = MarsLogCategory.CARD_PLAYED,
                actorPlayerId = "p2",
                actorName = "Rival Bot",
                actorColorHex = 0xFF1E88E5L,
                titleEn = "Played ${sampleCard.nameEn}",
                titleFa = "کارت ${sampleCard.nameFa} را بازی کرد",
                cardId = sampleCard.id,
                paidCostMc = sampleCard.cost,
                paymentSummary = "${sampleCard.cost} M€",
                deltasSummary = "VP Bio",
            ),
        )

        val state = MarsMatchState(
            matchId = "codec_test",
            generation = 2,
            players = listOf(
                MarsPlayerState(seatIndex = 0, id = "p1", name = "You", colorHex = 0xFFEF6C00L),
                MarsPlayerState(seatIndex = 1, id = "p2", name = "Rival Bot", colorHex = 0xFF1E88E5L),
            ),
            structuredLog = structured,
            turnLog = listOf("Gen 1 • Rival Bot chose Saturn Systems", "Gen 2 • Rival Bot played ${sampleCard.nameEn}"),
        )

        val encoded = MarsStateCodec.encodeState(state)
        val decoded = MarsStateCodec.decodeState(encoded)
        assertNotNull(decoded)
        assertEquals(2, decoded!!.structuredLog.size)
        assertEquals(sampleCard.id, decoded.structuredLog[1].cardId)
        assertEquals(sampleCard.cost, decoded.structuredLog[1].paidCostMc)

        val legacyState = state.copy(
            structuredLog = emptyList(),
            turnLog = listOf(
                "Gen 1 — Alice selected Tharsis Republic",
                "Gen 3: Rival Bot played ${sampleCard.nameEn} for ${sampleCard.cost} M€",
            ),
        )
        val fallbackEntries = MarsLogGroupingHelper.resolveEntries(legacyState)
        assertEquals(2, fallbackEntries.size)
        assertEquals(1, fallbackEntries[0].generation)
        assertEquals(3, fallbackEntries[1].generation)
        assertEquals(sampleCard.id, fallbackEntries[1].cardId)
    }

    @Test
    fun groupingAndFilteringOrdersNewestGenFirstAndFiltersRivalsAndCards() {
        val state = buildSampleLogState()

        val gens = MarsLogGroupingHelper.availableGenerations(state.structuredLog)
        assertEquals(listOf(2 to 2, 1 to 2), gens)

        val allNewest = MarsLogGroupingHelper.groupByGeneration(
            state = state,
            viewingPlayerId = "p1",
            filterMode = MarsLogFilterMode.ALL,
            selectedGeneration = null,
            newestFirstWithinGen = true,
        )
        assertEquals(listOf(2, 1), allNewest.map { it.generation })
        assertEquals(listOf(4, 3), allNewest[0].entries.map { it.id })
        assertEquals(listOf(2, 1), allNewest[1].entries.map { it.id })

        val allOldestWithin = MarsLogGroupingHelper.groupByGeneration(
            state = state,
            viewingPlayerId = "p1",
            filterMode = MarsLogFilterMode.ALL,
            selectedGeneration = null,
            newestFirstWithinGen = false,
        )
        assertEquals(listOf(3, 4), allOldestWithin[0].entries.map { it.id })

        val cardsOnly = MarsLogGroupingHelper.groupByGeneration(
            state = state,
            viewingPlayerId = "p1",
            filterMode = MarsLogFilterMode.CARDS_PLAYED,
        )
        assertTrue(cardsOnly.flatMap { it.entries }.all { it.category == MarsLogCategory.CARD_PLAYED })
        assertEquals(listOf(2, 1), cardsOnly.map { it.generation })

        val othersOnly = MarsLogGroupingHelper.groupByGeneration(
            state = state,
            viewingPlayerId = "p1",
            filterMode = MarsLogFilterMode.OTHER_PLAYERS,
        )
        assertTrue(othersOnly.flatMap { it.entries }.all { it.actorPlayerId == "p2" })
        assertEquals(listOf(3, 2), othersOnly.flatMap { it.entries }.map { it.id })

        val gen1Only = MarsLogGroupingHelper.groupByGeneration(
            state = state,
            viewingPlayerId = "p1",
            filterMode = MarsLogFilterMode.ALL,
            selectedGeneration = 1,
        )
        assertEquals(listOf(1), gen1Only.map { it.generation })
    }

    @Test
    fun telemetryLogDialogGroupsGenerationsRendersCompleteRivalCardAndOpensInspector() {
        val state = buildSampleLogState()
        val rivalCard = MarsCardCatalog.byId["c128_ecological_zone"] ?: MarsCardCatalog.allCards.first()
        var dismissed = false

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MarsTelemetryLogDialog(
                    state = state,
                    viewingPlayerId = "p1",
                    strings = MarsStringBundle(isPersian = false),
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_telemetry_log_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_log_gen_header_2").assertIsDisplayed()

        // Filter to Other Players and verify rival's complete card renders inline with title & payment
        composeTestRule.onNodeWithTag("mars_log_filter_others").performClick()
        composeTestRule.onNodeWithTag("mars_log_list")
            .performScrollToNode(hasTestTag("mars_log_played_card_${rivalCard.id}"))
        composeTestRule.onNodeWithTag("mars_log_played_card_${rivalCard.id}").assertIsDisplayed()
        composeTestRule.onNodeWithText(rivalCard.nameEn, substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText(rivalCard.summaryEn, substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("2 Steel + 4 M€", substring = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Rival Bot", substring = true)[0].assertIsDisplayed()

        // Tap inline played card to inspect full parchment card modal
        composeTestRule.onNodeWithTag("mars_log_played_card_${rivalCard.id}").performClick()
        composeTestRule.onNodeWithTag("mars_log_card_inspector_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_log_inspector_close_btn").performClick()
        assertEquals(0, composeTestRule.onAllNodesWithTag("mars_log_card_inspector_dialog").fetchSemanticsNodes().size)

        // Filter by Cards Only and toggle Generation 2 collapse/expand
        composeTestRule.onNodeWithTag("mars_log_filter_cards").performClick()
        composeTestRule.onNodeWithTag("mars_log_gen_header_2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_log_gen_header_2").performClick()
        assertEquals(0, composeTestRule.onAllNodesWithTag("mars_log_entry_3").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("mars_log_gen_header_2").performClick()
        composeTestRule.onNodeWithTag("mars_log_entry_3").assertIsDisplayed()

        // Dismiss dialog
        composeTestRule.onNodeWithTag("mars_log_close_btn").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun telemetryLogDialogSupportsPersianStringsCleanly() {
        val state = buildSampleLogState()
        val rivalCard = MarsCardCatalog.byId["c128_ecological_zone"] ?: MarsCardCatalog.allCards.first()

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                MarsTelemetryLogDialog(
                    state = state,
                    viewingPlayerId = "p1",
                    strings = MarsStringBundle(isPersian = true),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_telemetry_log_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_log_filter_others").performClick()
        composeTestRule.onNodeWithTag("mars_log_list")
            .performScrollToNode(hasTestTag("mars_log_played_card_${rivalCard.id}"))
        composeTestRule.onNodeWithTag("mars_log_played_card_${rivalCard.id}").assertIsDisplayed()
    }

    private fun buildSampleLogState(): MarsMatchState {
        val myCard = MarsCardCatalog.byId["c005_search_for_life"] ?: MarsCardCatalog.allCards.first()
        val rivalCard = MarsCardCatalog.byId["c128_ecological_zone"] ?: MarsCardCatalog.allCards.last()
        return MarsMatchState(
            matchId = "ui_log_test",
            generation = 2,
            players = listOf(
                MarsPlayerState(seatIndex = 0, id = "p1", name = "You", colorHex = 0xFFEF6C00L),
                MarsPlayerState(seatIndex = 1, id = "p2", name = "Rival Bot", colorHex = 0xFF1E88E5L),
            ),
            structuredLog = listOf(
                MarsLogEntry(
                    id = 1,
                    generation = 1,
                    category = MarsLogCategory.CARD_PLAYED,
                    actorPlayerId = "p1",
                    actorName = "You",
                    actorColorHex = 0xFFEF6C00L,
                    titleEn = "Played ${myCard.nameEn}",
                    titleFa = "کارت ${myCard.nameFa} را بازی کرد",
                    cardId = myCard.id,
                    paidCostMc = myCard.cost,
                    paymentSummary = "${myCard.cost} M€",
                    deltasSummary = "Cost -${myCard.cost} M€",
                ),
                MarsLogEntry(
                    id = 2,
                    generation = 1,
                    category = MarsLogCategory.GENERATION,
                    actorPlayerId = "p2",
                    actorName = "Rival Bot",
                    actorColorHex = 0xFF1E88E5L,
                    titleEn = "Production Phase — Gen 1 -> Gen 2",
                    titleFa = "فاز تولید — نسل ۱ ← نسل ۲",
                    detailEn = "Energy converted to Heat, Production collected",
                    detailFa = "انرژی به گرما تبدیل و تولید جمع‌آوری شد",
                    deltasSummary = "+21 M€, +2 Steel",
                ),
                MarsLogEntry(
                    id = 3,
                    generation = 2,
                    category = MarsLogCategory.CARD_PLAYED,
                    actorPlayerId = "p2",
                    actorName = "Rival Bot",
                    actorColorHex = 0xFF1E88E5L,
                    titleEn = "Played ${rivalCard.nameEn}",
                    titleFa = "کارت ${rivalCard.nameFa} را بازی کرد",
                    detailEn = "Passive greenery & bio synergy active",
                    detailFa = "هم‌افزایی گیاه و زیست فعال شد",
                    cardId = rivalCard.id,
                    paidCostMc = rivalCard.cost,
                    paymentSummary = "${rivalCard.cost} M€ (2 Steel + 4 M€)",
                    deltasSummary = "Animal Bio +1 • Passive",
                ),
                MarsLogEntry(
                    id = 4,
                    generation = 2,
                    category = MarsLogCategory.ATTACK,
                    actorPlayerId = "p1",
                    actorName = "You",
                    actorColorHex = 0xFFEF6C00L,
                    titleEn = "Asteroid Impact on Rival Bot",
                    titleFa = "برخورد شهاب‌سنگ به Rival Bot",
                    targetPlayerName = "Rival Bot",
                    deltasSummary = "-3 Plants",
                ),
            ),
        )
    }
}
