package com.example.games.mars

import android.app.Application
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.MarsTableauIntelHelper
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsLogCategory
import com.example.games.mars.model.MarsLogEntry
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsTag
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsCommandDeckPanel
import com.example.games.mars.ui.components.MarsConsoleDetent
import com.example.games.mars.ui.components.MarsResearchPhaseOverlay
import com.example.games.mars.ui.components.MarsRivalsDetailDialog
import com.example.games.mars.viewmodel.MarsSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MarsPlayedCardsAndTagsIntelTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleFixtures(): FixtureSet {
        val blueScience = MarsCardCatalog.allCards.first {
            it.category == MarsCardCategory.ACTIVE_BLUE && MarsTag.SCIENCE in it.tags && it.action != null
        }
        val greenBuilding = MarsCardCatalog.allCards.first {
            it.category == MarsCardCategory.AUTOMATED_GREEN && MarsTag.BUILDING in it.tags
        }
        val greenEarth = MarsCardCatalog.allCards.first {
            it.category == MarsCardCategory.AUTOMATED_GREEN &&
                MarsTag.EARTH in it.tags &&
                it.id != greenBuilding.id
        }
        val redEventWithNonEventTag = MarsCardCatalog.allCards.first {
            it.category == MarsCardCategory.EVENT_RED &&
                it.tags.any { tag -> tag != MarsTag.EVENT }
        }

        val p1 = MarsPlayerState(
            seatIndex = 0,
            id = "p1",
            name = "You",
            colorHex = 0xFFEF6C00L,
            corporationId = MarsCorpCatalog.SATURN_SYSTEMS,
            tr = 25,
            resources = MarsResourceBundle(mc = 26, steel = 3, titanium = 2, plants = 4, energy = 2, heat = 5),
            production = MarsResourceBundle(mc = 4, steel = 1, titanium = 2),
            handCardIds = listOf(greenEarth.id),
            draftPackIds = MarsCardCatalog.allCards.filter {
                it.id !in setOf(blueScience.id, greenBuilding.id, greenEarth.id, redEventWithNonEventTag.id)
            }.take(4).map { it.id },
            playedCardIds = listOf(blueScience.id, greenBuilding.id),
            playedEventIds = listOf(redEventWithNonEventTag.id),
            cardResources = mapOf(blueScience.id to 2),
        )
        val p2 = MarsPlayerState(
            seatIndex = 1,
            id = "p2",
            name = "Ares AI",
            colorHex = 0xFF1E88E5L,
            isBot = true,
            corporationId = MarsCorpCatalog.TERACTOR,
            tr = 28,
            resources = MarsResourceBundle(mc = 32, titanium = 4),
            production = MarsResourceBundle(mc = 5, titanium = 2),
            handCardIds = listOf(blueScience.id, greenBuilding.id),
            draftPackIds = p1.draftPackIds,
            playedCardIds = listOf(greenEarth.id),
            playedEventIds = emptyList(),
        )
        val p3 = MarsPlayerState(
            seatIndex = 2,
            id = "p3",
            name = "Helios AI",
            colorHex = 0xFF43A047L,
            isBot = true,
            corporationId = MarsCorpCatalog.HELION,
            tr = 23,
            resources = MarsResourceBundle(mc = 19, heat = 6),
            production = MarsResourceBundle(mc = 2, heat = 3),
            playedCardIds = emptyList(),
        )

        val logs = listOf(
            MarsLogEntry(
                id = 1,
                generation = 1,
                category = MarsLogCategory.CARD_PLAYED,
                actorPlayerId = p1.id,
                actorName = p1.name,
                cardId = greenBuilding.id,
                titleEn = "${p1.name} played ${greenBuilding.nameEn}",
            ),
            MarsLogEntry(
                id = 2,
                generation = 1,
                category = MarsLogCategory.CARD_PLAYED,
                actorPlayerId = p2.id,
                actorName = p2.name,
                cardId = greenEarth.id,
                titleEn = "${p2.name} played ${greenEarth.nameEn}",
            ),
            MarsLogEntry(
                id = 3,
                generation = 2,
                category = MarsLogCategory.CARD_PLAYED,
                actorPlayerId = p1.id,
                actorName = p1.name,
                cardId = blueScience.id,
                titleEn = "${p1.name} played ${blueScience.nameEn}",
            ),
            MarsLogEntry(
                id = 4,
                generation = 2,
                category = MarsLogCategory.CARD_PLAYED,
                actorPlayerId = p1.id,
                actorName = p1.name,
                cardId = redEventWithNonEventTag.id,
                titleEn = "${p1.name} played ${redEventWithNonEventTag.nameEn}",
            ),
        )

        val state = MarsMatchState(
            matchId = "played_cards_tags_intel_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            generation = 2,
            temperature = -20,
            oxygen = 4,
            oceansPlaced = 2,
            phase = MarsPhase.MARS_ACTION,
            hexes = TharsisAtlas.createInitialHexes(),
            players = listOf(p1, p2, p3),
            structuredLog = logs,
        )

        return FixtureSet(
            state = state,
            blueScienceId = blueScience.id,
            greenBuildingId = greenBuilding.id,
            greenEarthId = greenEarth.id,
            redEventId = redEventWithNonEventTag.id,
        )
    }

    private data class FixtureSet(
        val state: MarsMatchState,
        val blueScienceId: String,
        val greenBuildingId: String,
        val greenEarthId: String,
        val redEventId: String,
    )

    @Test
    fun tableauIntelHelperSeparatesActiveTagsFromRedEventsTracksGenHistoryAndTableTotals() {
        val fx = sampleFixtures()
        val p1 = fx.state.players[0]
        val snapshot = MarsTableauIntelHelper.buildPlayerSnapshot(fx.state, p1)

        // Saturn Systems contributes 1 Jovian tag automatically
        assertTrue(snapshot.corporationProvidesTag(MarsTag.JOVIAN))
        assertEquals(
            MarsRulesEngine.countPlayerTags(p1, MarsTag.JOVIAN, includeEvents = false),
            snapshot.countForTag(MarsTag.JOVIAN),
        )
        assertEquals(
            MarsRulesEngine.countPlayerTags(p1, MarsTag.SCIENCE, includeEvents = false),
            snapshot.countForTag(MarsTag.SCIENCE),
        )
        assertEquals(
            MarsRulesEngine.countPlayerTags(p1, MarsTag.BUILDING, includeEvents = false),
            snapshot.countForTag(MarsTag.BUILDING),
        )

        // Red event must be counted in eventCount / EVENT, while its secondary tags must NOT inflate activeTagCounts
        assertEquals(1, snapshot.eventCount)
        assertEquals(1, snapshot.countForTag(MarsTag.EVENT))
        val redSpec = MarsCardCatalog.get(fx.redEventId)!!
        redSpec.tags.filter { it != MarsTag.EVENT }.forEach { nonEventTag ->
            assertEquals(
                MarsRulesEngine.countPlayerTags(p1, nonEventTag, includeEvents = false),
                snapshot.countForTag(nonEventTag),
            )
        }

        // Chronological order respects structuredLog indices even when log order differs from playedCardIds order
        assertEquals(listOf(fx.greenBuildingId, fx.blueScienceId, fx.redEventId), snapshot.playedCardsHistory.map { it.cardId })
        assertEquals(listOf(1, 2, 2), snapshot.playedCardsHistory.map { it.generationPlayed })
        assertEquals(2, snapshot.playedCardsHistory.first { it.cardId == fx.blueScienceId }.storedResources)

        assertEquals(listOf(fx.blueScienceId), snapshot.cardsContributingTag(MarsTag.SCIENCE).map { it.cardId })
        assertEquals(listOf(fx.redEventId), snapshot.cardsContributingTag(MarsTag.EVENT).map { it.cardId })

        val tableTotals = MarsTableauIntelHelper.tableWideTagCounts(fx.state)
        assertEquals(
            MarsRulesEngine.countPlayerTags(p1, MarsTag.EARTH, includeEvents = false) +
                MarsRulesEngine.countPlayerTags(fx.state.players[1], MarsTag.EARTH, includeEvents = false) +
                MarsRulesEngine.countPlayerTags(fx.state.players[2], MarsTag.EARTH, includeEvents = false),
            tableTotals[MarsTag.EARTH],
        )
        assertEquals(1, tableTotals[MarsTag.EVENT])
    }

    @Test
    fun commandDeckPlayedTabDisplaysOwnTagBreakdownPlayedCardsAndTapToInspectModal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MarsSessionViewModel(app)
        val fx = sampleFixtures()
        val p1 = fx.state.players[0]
        val strings = MarsStringBundle(isPersian = false)

        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = true) {
                MarsCommandDeckPanel(
                    state = fx.state,
                    uiState = uiState,
                    player = p1,
                    isMyTurn = true,
                    strings = strings,
                    viewModel = viewModel,
                    consoleDetent = MarsConsoleDetent.EXPANDED,
                    isWide = false,
                    onChangeDetent = {},
                    onOpenResourceLegend = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(680.dp),
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_tab_tableau").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Own Corporation + active named tag counters
        composeTestRule.onNodeWithTag("mars_self_corp_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_self_tableau_tag_jovian").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_self_tableau_tag_science").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_self_tableau_tag_building").assertIsDisplayed()
        composeTestRule.onNodeWithText("Jovian ×", substring = true).assertIsDisplayed()

        // "All 11" toggle exposes 0-count tags too
        composeTestRule.onNodeWithTag("mars_self_tableau_show_all_tags").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_self_tableau_tag_animal").assertIsDisplayed()

        // Played Cards & History section + category filters + inspect dialog
        composeTestRule.onNodeWithTag("mars_self_tableau_list")
            .performScrollToNode(hasTestTag("mars_self_played_cards_section"))
        composeTestRule.onNodeWithTag("mars_self_played_cards_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_self_filter_events").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_self_tableau_list")
            .performScrollToNode(hasTestTag("mars_played_card_row_p1_${fx.redEventId}"))
        composeTestRule.onNodeWithTag("mars_played_card_row_p1_${fx.redEventId}").assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_self_tableau_list")
            .performScrollToNode(hasTestTag("mars_self_filter_all"))
        composeTestRule.onNodeWithTag("mars_self_filter_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_self_tableau_list")
            .performScrollToNode(hasTestTag("mars_played_card_row_p1_${fx.blueScienceId}"))
        composeTestRule.onNodeWithTag("mars_played_card_row_p1_${fx.blueScienceId}").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mars_card_inspect_dialog_${fx.blueScienceId}").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("${strings.genShort} 2", substring = true) and
                hasAnyAncestor(hasTestTag("mars_card_inspect_dialog_${fx.blueScienceId}")),
        ).assertIsDisplayed()
    }

    @Test
    fun rivalsAndAllPlayersDialogDisplaysOwnAndRivalsPlayedCardsTagsAndFilters() {
        val fx = sampleFixtures()
        val p1 = fx.state.players[0]
        val strings = MarsStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MarsRivalsDetailDialog(
                    state = fx.state,
                    viewingPlayerId = p1.id,
                    strings = strings,
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_rivals_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_rivals_table_tags_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_rivals_detail_list")
            .performScrollToNode(hasTestTag("mars_rival_detail_card_p1"))
        composeTestRule.onNodeWithTag("mars_rival_detail_card_p1").assertIsDisplayed()

        // Filter focus specifically onto p2
        composeTestRule.onNodeWithTag("mars_rivals_filter_p2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_rival_detail_card_p2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_rival_detail_card_p1").assertDoesNotExist()

        // Expand p2's played cards if collapsed and inspect played Green Earth card
        if (composeTestRule.onAllNodesWithTag("mars_played_card_row_p2_${fx.greenEarthId}").fetchSemanticsNodes().isEmpty()) {
            composeTestRule.onNodeWithTag("mars_player_played_toggle_p2").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("mars_played_card_row_p2_${fx.greenEarthId}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_card_inspect_dialog_${fx.greenEarthId}").assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_card_inspect_close_btn").performClick()
        composeTestRule.waitForIdle()

        // Focus onto own card via filter chip, then return to All filter
        composeTestRule.onNodeWithTag("mars_rivals_filter_p1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_rival_detail_card_p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_rivals_filter_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_rivals_detail_list")
            .performScrollToNode(hasTestTag("mars_rival_detail_card_p2"))
        composeTestRule.onNodeWithTag("mars_rival_detail_card_p2").assertIsDisplayed()
    }

    @Test
    fun researchDraftAndBuyOverlaysExposeOwnTagsPlayedShelfAndAllPlayersIntelIncludingSolo() {
        val fx = sampleFixtures()
        val p1 = fx.state.players[0]
        val strings = MarsStringBundle(isPersian = false)

        // Multiplayer Research Draft
        val draftState = fx.state.copy(phase = MarsPhase.MARS_RESEARCH_DRAFT)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MarsResearchPhaseOverlay(
                    state = draftState,
                    player = p1,
                    strings = strings,
                    onPickDraft = {},
                    onConfirmBuy = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_draft_self_tags_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_draft_cards_tags_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_draft_history_log_btn").assertIsDisplayed()

        // Switch bottom shelf from Hand to Played & Tags
        composeTestRule.onNodeWithTag("mars_draft_shelf_tab_played").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_draft_played_shelf_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_draft_played_tile_${fx.blueScienceId}").assertIsDisplayed()

        // Open Cards & Tags modal during Research Draft
        composeTestRule.onNodeWithTag("mars_draft_cards_tags_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_rivals_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_rivals_detail_list")
            .performScrollToNode(hasTestTag("mars_rival_detail_card_p1"))
        composeTestRule.onNodeWithTag("mars_rival_detail_card_p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_rivals_close_btn").performClick()
        composeTestRule.waitForIdle()

        // Open Match History Log modal during Research Draft
        composeTestRule.onNodeWithTag("mars_draft_history_log_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_telemetry_log_dialog").assertIsDisplayed()
    }

    @Test
    fun researchBuySoloExposesCardsAndTagsAndPersianLabelsRenderCorrectly() {
        val fx = sampleFixtures()
        val soloPlayer = fx.state.players[0].copy(
            offeredCardIds = fx.state.players[0].draftPackIds,
        )
        val soloBuyState = fx.state.copy(
            mode = MarsPlayMode.SOLO_14_GEN,
            phase = MarsPhase.MARS_RESEARCH_BUY,
            players = listOf(soloPlayer),
        )
        val faStrings = MarsStringBundle(isPersian = true)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                MarsResearchPhaseOverlay(
                    state = soloBuyState,
                    player = soloPlayer,
                    strings = faStrings,
                    onPickDraft = {},
                    onConfirmBuy = {},
                )
            }
        }

        // In Solo Research Buy, Cards & Tags + History buttons & own tag strip remain visible
        composeTestRule.onNodeWithTag("mars_draft_cards_tags_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_draft_history_log_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_draft_self_tags_strip").assertIsDisplayed()

        // Persian labels for button & tags are visible
        composeTestRule.onNodeWithText(faStrings.cardsAndTagsBtn, substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_draft_cards_tags_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_rivals_detail_dialog").assertIsDisplayed()
        val expectedJovian = MarsRulesEngine.countPlayerTags(soloPlayer, MarsTag.JOVIAN, includeEvents = false)
        val expectedBuilding = MarsRulesEngine.countPlayerTags(soloPlayer, MarsTag.BUILDING, includeEvents = false)
        composeTestRule.onNodeWithTag("mars_player_p1_tag_jovian").assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("mars_player_p1_tag_jovian") and
                hasText("${faStrings.tagLabel(MarsTag.JOVIAN)} ×$expectedJovian"),
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("mars_player_p1_tag_building") and
                hasText("${faStrings.tagLabel(MarsTag.BUILDING)} ×$expectedBuilding"),
        ).assertIsDisplayed()
    }
}
