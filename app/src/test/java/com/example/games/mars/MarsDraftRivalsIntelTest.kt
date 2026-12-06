package com.example.games.mars

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsResearchPhaseOverlay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MarsDraftRivalsIntelTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun draftPassTargetAndOrderingMatchEvenClockwiseAndOddCounterClockwiseRules() {
        val baseState = sampleDraftMatch(generation = 2)

        // Generation 2 (even) -> Clockwise (+1): p1 -> p2 -> p3
        assertEquals("p2", MarsRulesEngine.draftPassTargetPlayer(baseState, "p1")?.id)
        assertEquals(
            listOf("p2", "p3"),
            MarsRulesEngine.orderedRivalsForDraft(baseState, "p1").map { it.id },
        )

        // Generation 3 (odd) -> Counter-clockwise (-1): p1 -> p3 -> p2
        val gen3State = baseState.copy(generation = 3)
        assertEquals("p3", MarsRulesEngine.draftPassTargetPlayer(gen3State, "p1")?.id)
        assertEquals(
            listOf("p3", "p2"),
            MarsRulesEngine.orderedRivalsForDraft(gen3State, "p1").map { it.id },
        )

        // Solo game -> no rivals, no pass target
        val soloState = baseState.copy(
            mode = MarsPlayMode.SOLO_14_GEN,
            players = listOf(baseState.players.first()),
        )
        assertNull(MarsRulesEngine.draftPassTargetPlayer(soloState, "p1"))
        assertTrue(MarsRulesEngine.orderedRivalsForDraft(soloState, "p1").isEmpty())
    }

    @Test
    fun researchDraftOverlayDisplaysRivalsStateResourcesAndPassTargetByDefault() {
        val state = sampleDraftMatch(generation = 2)
        val p1 = state.players.first()

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MarsResearchPhaseOverlay(
                    state = state,
                    player = p1,
                    strings = MarsStringBundle(isPersian = false),
                    onPickDraft = {},
                    onConfirmBuy = {},
                )
            }
        }

        // Rival intel strip & pass-target card appear immediately during Research Draft
        composeTestRule.onNodeWithTag("mars_draft_rivals_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_draft_rival_card_p2").assertIsDisplayed()
        composeTestRule.onNodeWithText("PASS TO →", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("TR 27", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("31(+6)", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tiles 2", substring = true).assertIsDisplayed()

        // Toggle collapses and re-expands cleanly
        composeTestRule.onNodeWithTag("mars_draft_rivals_toggle_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_draft_rivals_strip").assertDoesNotExist()

        composeTestRule.onNodeWithTag("mars_draft_rivals_toggle_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_draft_rivals_strip").assertIsDisplayed()
    }

    @Test
    fun tappingRivalCardDuringDraftOpensFullRivalTelemetryDialogWithResourcesTagsAndState() {
        val state = sampleDraftMatch(generation = 2)
        val p1 = state.players.first()
        var pickedCardId: String? = null

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MarsResearchPhaseOverlay(
                    state = state,
                    player = p1,
                    strings = MarsStringBundle(isPersian = false),
                    onPickDraft = { pickedCardId = it },
                    onConfirmBuy = {},
                )
            }
        }

        // Open full rival detail modal directly from the draft strip
        composeTestRule.onNodeWithTag("mars_draft_rival_card_p2").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mars_rivals_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_rival_detail_card_p2").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Hand: 3", substring = true) and hasAnyAncestor(hasTestTag("mars_rival_detail_card_p2")),
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("×1", substring = true) and hasAnyAncestor(hasTestTag("mars_rival_detail_card_p2")),
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("TR 27", substring = true) and hasAnyAncestor(hasTestTag("mars_rival_detail_card_p2")),
        ).assertIsDisplayed()
        composeTestRule.onAllNodes(
            hasText("31", substring = true) and hasAnyAncestor(hasTestTag("mars_rival_detail_card_p2")),
        ).onFirst().assertIsDisplayed()

        // Close rival intel modal and verify drafting a card still works seamlessly
        composeTestRule.onNodeWithTag("mars_rivals_close_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_rivals_detail_dialog").assertDoesNotExist()

        val firstPackCard = MarsCardCatalog.get(p1.draftPackIds.first())!!
        composeTestRule.onNodeWithTag("mars_card_${firstPackCard.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_research_confirm_btn").assertIsEnabled()
        composeTestRule.onNodeWithTag("mars_research_confirm_btn").performClick()
        assertEquals(firstPackCard.id, pickedCardId)
    }

    @Test
    fun researchDraftRivalsIntelRendersCleanlyInPersian() {
        val state = sampleDraftMatch(generation = 2)
        val p1 = state.players.first()

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                MarsResearchPhaseOverlay(
                    state = state,
                    player = p1,
                    strings = MarsStringBundle(isPersian = true),
                    onPickDraft = {},
                    onConfirmBuy = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_draft_rivals_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_draft_rival_card_p2").assertIsDisplayed()
        composeTestRule.onNodeWithText("پاس به ←", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_draft_rival_card_p2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_rivals_detail_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_rivals_footer_close_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_rivals_detail_dialog").assertDoesNotExist()
    }

    private fun sampleDraftMatch(generation: Int): MarsMatchState {
        val allCardIds = MarsCardCatalog.allCards.take(16).map { it.id }
        val baseHexes = TharsisAtlas.createInitialHexes().toMutableList()
        // Give p2 two owned land tiles so Tiles count renders non-zero
        var placedForP2 = 0
        for (i in baseHexes.indices) {
            val h = baseHexes[i]
            if (!h.isOffBoard && !h.isOceanReserved && h.tileType == null && placedForP2 < 2) {
                baseHexes[i] = h.copy(
                    tileType = if (placedForP2 == 0) MarsTileType.CITY else MarsTileType.GREENERY,
                    ownerId = "p2",
                )
                placedForP2++
            }
        }

        val p1 = MarsPlayerState(
            seatIndex = 0,
            id = "p1",
            name = "You",
            colorHex = 0xFFEF6C00L,
            corporationId = MarsCorpCatalog.HELION,
            tr = 22,
            resources = MarsResourceBundle(mc = 18, heat = 4),
            production = MarsResourceBundle(mc = 3, heat = 2),
            handCardIds = allCardIds.subList(0, 2),
            draftPackIds = allCardIds.subList(4, 8),
        )
        val p2 = MarsPlayerState(
            seatIndex = 1,
            id = "p2",
            name = "Ares AI",
            colorHex = 0xFF1E88E5L,
            isBot = true,
            corporationId = MarsCorpCatalog.CREDICOR,
            tr = 27,
            resources = MarsResourceBundle(mc = 31, steel = 4, titanium = 2, plants = 6, energy = 3, heat = 5),
            production = MarsResourceBundle(mc = 6, steel = 2, titanium = 1, plants = 2, energy = 1, heat = 3),
            handCardIds = allCardIds.subList(8, 11),
            playedCardIds = listOf("c005_search_for_life"),
            draftPackIds = allCardIds.subList(11, 15),
        )
        val p3 = MarsPlayerState(
            seatIndex = 2,
            id = "p3",
            name = "Helios AI",
            colorHex = 0xFF43A047L,
            isBot = true,
            corporationId = MarsCorpCatalog.SATURN_SYSTEMS,
            tr = 24,
            resources = MarsResourceBundle(mc = 19, titanium = 3),
            production = MarsResourceBundle(mc = 4, titanium = 2),
            handCardIds = listOf(allCardIds[15]),
            draftPackIds = allCardIds.subList(0, 4),
        )

        return MarsMatchState(
            matchId = "draft_rivals_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            generation = generation,
            temperature = -22,
            oxygen = 4,
            oceansPlaced = 2,
            phase = MarsPhase.MARS_RESEARCH_DRAFT,
            hexes = baseHexes,
            players = listOf(p1, p2, p3),
        )
    }
}
