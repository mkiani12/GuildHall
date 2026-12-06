package com.example.games.mars

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import com.example.core.theme.GuildHallTheme
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsEndgameCeremonyOverlay
import com.example.games.mars.ui.components.MarsResearchPhaseOverlay
import com.example.games.mars.ui.components.MarsRivalsDetailDialog
import com.example.games.mars.ui.components.MarsTelemetryHud
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MarsVpAndResearchMapTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun richScoredMatch(phase: MarsPhase = MarsPhase.MARS_GAME_OVER): MarsMatchState {
        val baseHexes = TharsisAtlas.createInitialHexes()
        val hexMap = baseHexes.associateBy { it.id }.toMutableMap()
        val p1CityHex = baseHexes.first {
            !it.isOffBoard && !it.isOceanReserved &&
                TharsisAtlas.neighborsOf(it, baseHexes).count { n -> !n.isOffBoard && !n.isOceanReserved } >= 2
        }
        val p1AdjHexes = TharsisAtlas.neighborsOf(p1CityHex, baseHexes)
            .filter { !it.isOffBoard && !it.isOceanReserved }
            .take(2)
        val p1Greenery1 = p1AdjHexes[0].id
        val p1Greenery2 = p1AdjHexes[1].id

        val usedIds = setOf(p1CityHex.id, p1Greenery1, p1Greenery2)
        val p2LandHexes = baseHexes.filter { !it.isOffBoard && !it.isOceanReserved && it.id !in usedIds }.take(2)
        val p3LandHex = baseHexes.first { !it.isOffBoard && !it.isOceanReserved && it.id !in usedIds && it.id !in p2LandHexes.map { h -> h.id } }

        hexMap[p1CityHex.id] = p1CityHex.copy(tileType = MarsTileType.CITY, ownerId = "p1")
        hexMap[p1Greenery1] = hexMap[p1Greenery1]!!.copy(tileType = MarsTileType.GREENERY, ownerId = "p1")
        hexMap[p1Greenery2] = hexMap[p1Greenery2]!!.copy(tileType = MarsTileType.GREENERY, ownerId = "p1")
        hexMap[p2LandHexes[0].id] = p2LandHexes[0].copy(tileType = MarsTileType.GREENERY, ownerId = "p2")
        hexMap[p2LandHexes[1].id] = p2LandHexes[1].copy(tileType = MarsTileType.GREENERY, ownerId = "p2")
        hexMap[p3LandHex.id] = p3LandHex.copy(tileType = MarsTileType.GREENERY, ownerId = "p3")

        val samplePackIds = MarsCardCatalog.allCards.take(3).map { it.id }

        val p1 = MarsPlayerState(
            seatIndex = 0,
            id = "p1",
            name = "Aria",
            colorHex = 0xFFE08E45L,
            corporationId = MarsCorpCatalog.ECOLINE,
            tr = 28,
            resources = MarsResourceBundle(mc = 32, plants = 6),
            playedCardIds = listOf("c072_birds", "c082_callisto_penal_mines", "c092_io_mining_industries", "c097_nuclear_zone"),
            cardResources = mapOf("c072_birds" to 2),
            draftPackIds = samplePackIds.take(2),
            offeredCardIds = samplePackIds,
            setupConfirmed = true,
        )
        val p2 = MarsPlayerState(
            seatIndex = 1,
            id = "p2",
            name = "Kian",
            colorHex = 0xFF3FA9F5L,
            corporationId = MarsCorpCatalog.CREDICOR,
            tr = 24,
            resources = MarsResourceBundle(mc = 18),
            isBot = true,
            setupConfirmed = true,
        )
        val p3 = MarsPlayerState(
            seatIndex = 2,
            id = "p3",
            name = "Sara",
            colorHex = 0xFF4CC97EL,
            corporationId = MarsCorpCatalog.HELION,
            tr = 22,
            resources = MarsResourceBundle(mc = 12),
            isBot = true,
            setupConfirmed = true,
        )

        val rawState = MarsMatchState(
            matchId = "mars_vp_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            generation = 7,
            temperature = -6,
            oxygen = 9,
            oceansPlaced = 5,
            phase = phase,
            hexes = baseHexes.map { hexMap[it.id] ?: it },
            players = listOf(p1, p2, p3),
            claimedMilestones = mapOf(
                MarsMilestone.MAYOR to "p1",
                MarsMilestone.GARDENER to "p2",
            ),
            fundedAwards = listOf(MarsAward.LANDLORD),
        )
        val standings = MarsRulesEngine.calculateVpStandings(rawState)
        return rawState.copy(finalStandings = if (phase == MarsPhase.MARS_GAME_OVER) standings else emptyList())
    }

    @Test
    fun `detailed vp breakdown matches summary standings and captures all scoring sources including awards and negative cards`() {
        val state = richScoredMatch(MarsPhase.MARS_ACTION)
        val summary = MarsRulesEngine.calculateVpStandings(state)
        val detailed = MarsRulesEngine.calculateDetailedVpStandings(state)

        assertEquals(summary, detailed.map { it.summary })

        val aria = detailed.first { it.summary.playerId == "p1" }
        assertEquals(1, aria.summary.rank)
        assertEquals(28, aria.summary.trVp)
        assertEquals(5, aria.summary.milestoneVp)
        assertEquals(listOf(MarsMilestone.MAYOR), aria.claimedMilestones)
        // Landlord: Aria has 3 tiles (1st -> 5 VP), Kian has 2 tiles (2nd -> 2 VP)
        assertEquals(5, aria.summary.awardVp)
        assertEquals(1, aria.awardItems.size)
        assertEquals(MarsAward.LANDLORD, aria.awardItems.first().award)
        assertEquals(1, aria.awardItems.first().placement)
        assertEquals(3, aria.awardItems.first().metricValue)
        assertEquals(2, aria.summary.greeneryVp)
        assertEquals(1, aria.ownedCityCount)
        assertEquals(2, aria.summary.cityVp) // 1 city adjacent to 2 greeneries
        // Cards: Birds (+2), Callisto (+2, +1 Jovian), Io Mining (+2 for 2 Jovian tags), Nuclear Zone (-2) = +4 VP
        assertEquals(4, aria.summary.cardVp)
        assertEquals(28 + 5 + 5 + 2 + 2 + 4, aria.summary.totalVp)
        assertTrue(aria.cardVpItems.any { it.cardId == "c097_nuclear_zone" && it.vp == -2 })
        assertTrue(aria.cardVpItems.any { it.cardId == "c092_io_mining_industries" && it.vp == 2 })
        assertTrue(aria.cardVpItems.any { it.cardId == "c072_birds" && it.vp == 2 })

        val kian = detailed.first { it.summary.playerId == "p2" }
        assertEquals(2, kian.summary.rank)
        assertEquals(5, kian.summary.milestoneVp)
        assertEquals(2, kian.summary.awardVp)
        assertEquals(2, kian.awardItems.first().placement)
    }

    @Test
    fun `endgame overlay renders full category names without 2-letter abbreviations and toggles exact sources`() {
        val state = richScoredMatch(MarsPhase.MARS_GAME_OVER)
        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                MarsEndgameCeremonyOverlay(
                    state = state,
                    strings = MarsStringBundle(isPersian = false),
                    onPlayAgain = {},
                    onExitHub = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_endgame_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_endgame_vp_breakdown_p1").assertIsDisplayed()

        // Full category names present inside breakdown
        val p1Breakdown = hasAnyAncestor(hasTestTag("mars_endgame_vp_breakdown_p1"))
        composeTestRule.onAllNodes(p1Breakdown and hasText("Terraforming Rating (TR)")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("Milestones")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("Awards")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("Greeneries")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("Cities")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("Project Cards")).onFirst().assertIsDisplayed()

        // Legacy cryptic 2-letter labels must NOT exist anywhere
        listOf("MS", "AW", "GR", "CT", "CD").forEach { code ->
            composeTestRule.onNodeWithText(code).assertDoesNotExist()
        }

        // Exact sources are expanded for #1 ranked player by default
        composeTestRule.onAllNodes(p1Breakdown and hasText("Io Mining Industries")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("Nuclear Zone")).onFirst().assertIsDisplayed()

        // Collapse and re-expand toggle works cleanly
        composeTestRule.onNodeWithTag("mars_vp_sources_toggle_p1").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Io Mining Industries").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mars_vp_sources_toggle_p1").performScrollTo().performClick()
        composeTestRule.onAllNodes(p1Breakdown and hasText("Io Mining Industries")).onFirst().assertIsDisplayed()
    }

    @Test
    fun `endgame overlay renders Persian Light VP category labels without cryptic abbreviations`() {
        val state = richScoredMatch(MarsPhase.MARS_GAME_OVER)
        composeTestRule.setContent {
            GuildHallTheme(isPersian = true, darkTheme = false) {
                MarsEndgameCeremonyOverlay(
                    state = state,
                    strings = MarsStringBundle(isPersian = true),
                    onPlayAgain = {},
                    onExitHub = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_endgame_overlay").assertIsDisplayed()
        val p1Breakdown = hasAnyAncestor(hasTestTag("mars_endgame_vp_breakdown_p1"))
        composeTestRule.onAllNodes(p1Breakdown and hasText("امتیاز زمینی‌سازی (TR)")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("دستاوردها")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("جوایز")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("فضای سبز")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("شهرها")).onFirst().assertIsDisplayed()
        composeTestRule.onAllNodes(p1Breakdown and hasText("کارت‌های پروژه")).onFirst().assertIsDisplayed()
    }

    @Test
    fun `hud and rivals detail dialog show live VP totals and category breakdown for every player`() {
        val state = richScoredMatch(MarsPhase.MARS_ACTION)
        val p1 = state.players.first()
        var showDialog by mutableStateOf(true)

        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MarsTelemetryHud(
                        state = state,
                        viewingPlayer = p1,
                        strings = MarsStringBundle(isPersian = false),
                        onBack = {},
                        onOpenOpponents = { showDialog = true },
                        onOpenLog = {},
                        onOpenRules = {},
                    )
                    if (showDialog) {
                        MarsRivalsDetailDialog(
                            state = state,
                            viewingPlayerId = "p1",
                            strings = MarsStringBundle(isPersian = false),
                            initialFocusPlayerId = "p1",
                            onDismiss = { showDialog = false },
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("mars_hud_live_vp_badge")
            .assertIsDisplayed()
            .assertTextContains("46 VP", substring = true)

        composeTestRule.onNodeWithTag("mars_player_vp_total_p1")
            .assertIsDisplayed()
            .assertTextContains("#1 · 46 VP", substring = true)
        composeTestRule.onNodeWithTag("mars_player_vp_breakdown_p1")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_vp_cat_milestones_p1")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_vp_cat_cards_p1")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `research draft and buy expose View Map toggle and preserve card selections when returning`() {
        val stateBase = richScoredMatch(MarsPhase.MARS_RESEARCH_DRAFT)
        val p1 = stateBase.players.first()
        val firstCard = p1.draftPackIds.first()
        val buyCards = p1.offeredCardIds.take(2)
        val strings = MarsStringBundle(isPersian = false)

        var currentPhase by mutableStateOf(MarsPhase.MARS_RESEARCH_DRAFT)
        var isPeekingMap by mutableStateOf(false)
        var pickedDraftCardId by mutableStateOf<String?>(null)
        var buySelection by mutableStateOf(setOf<String>())

        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                val activeState = stateBase.copy(phase = currentPhase)
                Box(modifier = Modifier.fillMaxSize()) {
                    if (isPeekingMap) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .testTag("mars_research_map_peek_bar"),
                        ) {
                            BeveledLacquerCtaButton(
                                onClick = { isPeekingMap = false },
                                modifier = Modifier.testTag("mars_research_return_from_map_btn"),
                            ) {
                                Text(
                                    text = if (currentPhase == MarsPhase.MARS_RESEARCH_DRAFT) {
                                        strings.returnToResearchDraftBtn
                                    } else {
                                        strings.returnToResearchBuyBtn(buySelection.size)
                                    },
                                )
                            }
                        }
                    } else {
                        MarsResearchPhaseOverlay(
                            state = activeState,
                            player = p1,
                            strings = strings,
                            onPickDraft = {},
                            onConfirmBuy = {},
                            onViewMap = { isPeekingMap = true },
                            selectedDraftCardId = pickedDraftCardId,
                            onSelectedDraftCardIdChange = { pickedDraftCardId = it },
                            selectedBuyCardIds = buySelection,
                            onSelectedBuyCardIdsChange = { buySelection = it },
                        )
                    }
                }
            }
        }

        // Self & Rival live VP shown in Research header + strip
        composeTestRule.onNodeWithTag("mars_draft_self_vp_badge").assertTextContains("46 VP", substring = true)
        composeTestRule.onNodeWithTag("mars_draft_rival_vp_p2").assertTextContains("33 VP", substring = true)

        // Draft mode: select 1 card -> tap View Map -> return -> card selection preserved!
        composeTestRule.onNodeWithTag("mars_research_cards_list").performScrollToKey(firstCard)
        composeTestRule.onNodeWithTag("mars_card_$firstCard").performClick()
        composeTestRule.onNodeWithTag("mars_research_confirm_btn").assertIsEnabled()

        composeTestRule.onNodeWithTag("mars_research_view_map_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("mars_research_overlay").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mars_research_map_peek_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_research_return_from_map_btn")
            .assertIsDisplayed()
            .assertTextContains(strings.returnToResearchDraftBtn, substring = true)
            .performClick()

        composeTestRule.onNodeWithTag("mars_research_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_research_confirm_btn").assertIsEnabled()

        // Research Buy mode: select 2 cards -> tap View Map -> return -> 2 cards & 6 M€ preserved!
        composeTestRule.runOnIdle { currentPhase = MarsPhase.MARS_RESEARCH_BUY }
        buyCards.forEach { cid ->
            composeTestRule.onNodeWithTag("mars_research_cards_list").performScrollToKey(cid)
            composeTestRule.onNodeWithTag("mars_card_$cid").performClick()
        }
        composeTestRule.onNodeWithTag("mars_research_confirm_btn").assertTextContains("(2 · 6 M€)", substring = true)

        composeTestRule.onNodeWithTag("mars_research_view_map_btn").performClick()
        composeTestRule.onNodeWithTag("mars_research_return_from_map_btn")
            .assertTextContains("Return to Research Buy (2)", substring = true)
            .performClick()

        composeTestRule.onNodeWithTag("mars_research_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_research_confirm_btn").assertTextContains("(2 · 6 M€)", substring = true)
    }
}
