package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.achievements.AchievementId
import com.example.core.achievements.LocalAchievementState
import com.example.core.profile.GuildCosmeticsStudioCard
import com.example.core.profile.GuildProfileCosmetics
import com.example.core.profile.GuildProfileFrame
import com.example.core.profile.GuildProfileTitle
import com.example.core.theme.GuildHallTheme
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.engine.CatanSeatSpec
import com.example.games.catan.model.CatanDevCardReveal
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanHarvestEvent
import com.example.games.catan.model.CatanResource
import com.example.games.catan.ui.components.CatanBotBanterEvent
import com.example.games.catan.ui.components.CatanDramaticBannerEvent
import com.example.games.catan.ui.components.CatanDramaticBannerKind
import com.example.games.catan.ui.components.CatanFloatingResourcePopup
import com.example.games.catan.ui.components.CatanIslandCanvas
import com.example.games.catan.ui.components.CatanTableEffectsDetector
import com.example.games.catan.ui.components.CatanTableEffectsOverlay
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.engine.MonopolySeatSpec
import com.example.games.monopoly.model.MonopolyPropertyState
import com.example.games.monopoly.ui.components.MonopolyBoardCanvas
import com.example.games.monopoly.ui.components.MonopolyBotBanterEvent
import com.example.games.monopoly.ui.components.MonopolyFloatingCashPopup
import com.example.games.monopoly.ui.components.MonopolyTableEffectsDetector
import com.example.games.monopoly.ui.components.MonopolyTableEffectsOverlay
import com.example.games.monopoly.ui.components.MonopolyWealthAnalytics
import com.example.games.monopoly.ui.components.MonopolyWealthChartDialog
import com.example.games.monopoly.viewmodel.MonopolyTradeDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit + Robolectric Compose UI tests covering:
 * - Unlockable Trophy Profile Frames & Titles (`GuildProfileCosmetics`, `GuildCosmeticsStudioCard`)
 * - Monopoly Board Zoom Controls, Rent Heatmap Overlay, Wealth Chart & Rent Threats Modal
 * - Monopoly Floating Cash Popups & Parlor Bot Banter
 * - Catan Robber Raid / Knight Charge Banners, Floating Resource Popups & Zoom Badge
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuildHallTabletopEnhancementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GuildProfileCosmetics gates trophy frames and titles behind unlocked achievements and renders studio`() {
        val fresh = LocalAchievementState()
        assertTrue(GuildProfileCosmetics.isFrameUnlocked(GuildProfileFrame.CLASSIC_BRASS, fresh))
        assertFalse(GuildProfileCosmetics.isFrameUnlocked(GuildProfileFrame.ATLANTIC_TYCOON, fresh))
        assertFalse(GuildProfileCosmetics.isTitleUnlocked(GuildProfileTitle.SOVEREIGN_OF_CATAN, fresh))

        val trophyState = LocalAchievementState(
            unlockedIds = setOf(
                AchievementId.MONOPOLY_FIRST_VICTORY.name,
                AchievementId.CATAN_FIRST_VICTORY.name,
            ),
            matchesCompleted = 3,
        )
        assertTrue(GuildProfileCosmetics.isFrameUnlocked(GuildProfileFrame.ATLANTIC_TYCOON, trophyState))
        assertTrue(GuildProfileCosmetics.isFrameUnlocked(GuildProfileFrame.CATAN_SOVEREIGN, trophyState))
        assertTrue(GuildProfileCosmetics.isTitleUnlocked(GuildProfileTitle.SOVEREIGN_OF_CATAN, trophyState))

        var selectedFrame = GuildProfileFrame.CLASSIC_BRASS.id
        var selectedTitle = GuildProfileTitle.GUILD_INITIATE.id

        composeRule.setContent {
            GuildHallTheme(darkTheme = true) {
                GuildCosmeticsStudioCard(
                    avatarId = 0,
                    achievements = trophyState,
                    selectedFrameId = selectedFrame,
                    selectedTitleId = selectedTitle,
                    isPersian = false,
                    onSelectFrame = { selectedFrame = it },
                    onSelectTitle = { selectedTitle = it },
                )
            }
        }

        composeRule.onNodeWithTag("profile_trophy_cosmetics_card").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_frame_option_${GuildProfileFrame.ATLANTIC_TYCOON.id}")
            .performScrollTo()
            .performClick()
        assertEquals(GuildProfileFrame.ATLANTIC_TYCOON.id, selectedFrame)
    }

    @Test
    fun `Monopoly board zoom controls, rent heatmap overlay, and wealth chart modal work end-to-end`() {
        val base = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria", isBot = false),
                MonopolySeatSpec("p2", "Baron Bot", isBot = true),
            ),
            matchId = "monopoly_heat_test",
            seed = 42L,
        )
        // Give Aria Boardwalk (39) + Park Place (37) with a Hotel on Boardwalk for lethal rent heat!
        val updatedProps = base.properties.toMutableMap().apply {
            put(37, MonopolyPropertyState(spaceIndex = 37, ownerId = "p1", buildingLevel = 4))
            put(39, MonopolyPropertyState(spaceIndex = 39, ownerId = "p1", buildingLevel = 5))
            put(5, MonopolyPropertyState(spaceIndex = 5, ownerId = "p2", buildingLevel = 0))
        }
        val state = base.copy(properties = updatedProps)

        val rows = MonopolyWealthAnalytics.buildWealthRows(state)
        assertEquals("p1", rows.first().player.id)
        val threats = MonopolyWealthAnalytics.topRentThreats(state, isPersian = false)
        assertEquals(39, threats.first().spaceIndex)
        assertTrue(threats.first().liveRent >= 1500)

        var heatmapOn by mutableStateOf(false)
        var wealthOpen by mutableStateOf(false)
        var inspectedSpace: Int? = null

        composeRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MonopolyBoardCanvas(
                    state = state,
                    tradeDraft = MonopolyTradeDraft(),
                    inspectedSpaceIndex = null,
                    isPersian = false,
                    onSpaceTapped = { inspectedSpace = it },
                    showRentHeatmap = heatmapOn,
                    onToggleRentHeatmap = { heatmapOn = !heatmapOn },
                    onOpenWealthChart = { wealthOpen = true },
                )
                if (wealthOpen) {
                    MonopolyWealthChartDialog(
                        state = state,
                        isPersian = false,
                        showRentHeatmap = heatmapOn,
                        onToggleRentHeatmap = { heatmapOn = !heatmapOn },
                        onInspectSpace = { inspectedSpace = it },
                        onDismiss = { wealthOpen = false },
                    )
                }
            }
        }

        // Test zoom controls
        composeRule.onNodeWithTag("monopoly_zoom_in_btn").performClick()
        composeRule.onNodeWithTag("monopoly_zoom_scale_label").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_zoom_reset_btn").performClick()

        // Test Rent Heatmap toggle + legend
        composeRule.onNodeWithTag("monopoly_heatmap_toggle_btn").performClick()
        assertTrue(heatmapOn)
        composeRule.onNodeWithTag("monopoly_heatmap_legend").assertIsDisplayed()

        // Test Wealth & Rent Ledger dialog
        composeRule.onNodeWithTag("monopoly_wealth_chart_btn").performClick()
        composeRule.onNodeWithTag("monopoly_wealth_chart_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_wealth_chart_bars").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_rent_threats_section").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_rent_threat_39").performClick()
        assertEquals(39, inspectedSpace)
    }

    @Test
    fun `Monopoly floating cash popups and parlor bot banter detect deltas and render cleanly`() {
        val prev = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria", isBot = false),
                MonopolySeatSpec("b1", "Sterling Bot", isBot = true),
            ),
            matchId = "monopoly_fx",
            seed = 7L,
        )
        val next = prev.copy(
            revision = prev.revision + 1,
            activePlayerIndex = 1,
            lastRollSeq = prev.lastRollSeq + 1,
            lastDie1 = 4,
            lastDie2 = 4,
            players = prev.players.map {
                if (it.id == "b1") it.copy(cash = it.cash + 200) else it
            },
        )

        val deltas = MonopolyTableEffectsDetector.detectCashDeltas(prev, next, seqBase = 1L)
        assertEquals(1, deltas.size)
        assertEquals(200, deltas.first().delta)

        val banter = MonopolyTableEffectsDetector.detectBotBanter(prev, next, isPersian = false, seqBase = 2L)
        assertNotNull(banter)
        assertEquals("Sterling Bot", banter!!.speakerName)

        composeRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MonopolyTableEffectsOverlay(
                    state = next,
                    isPersian = false,
                    previewPopups = listOf(
                        MonopolyFloatingCashPopup(id = 101L, playerName = "Sterling Bot", seatIndex = 1, delta = 200),
                    ),
                    previewBanter = MonopolyBotBanterEvent(
                        id = 202L,
                        speakerName = "Sterling Bot",
                        personaTitle = "Commodore Sterling",
                        seatIndex = 1,
                        quote = "Doubles! Fortune smiles upon the parlor tonight.",
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("monopoly_cash_popup_layer").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_cash_popup_101").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_bot_banter_bubble").assertIsDisplayed()
    }

    @Test
    fun `Catan robber raid, knight charge banners, resource popups, and zoom controls work end-to-end`() {
        val prev = CatanEngine.createMatch(
            seats = listOf(
                CatanSeatSpec("c1", "Dara", 0, 0, false),
                CatanSeatSpec("c2", "Captain Bot", 1, 1, true),
                CatanSeatSpec("c3", "Navigator Bot", 2, 2, true),
            ),
            matchId = "catan_fx_test",
            seed = 19L,
        )

        val sevenState = prev.copy(
            revision = prev.revision + 1,
            lastHarvest = CatanHarvestEvent(seq = 1, diceTotal = 7),
        )
        val raidBanner = CatanTableEffectsDetector.detectDramaticBanner(prev, sevenState, isPersian = false, seqBase = 1L)
        assertNotNull(raidBanner)
        assertEquals(CatanDramaticBannerKind.ROBBER_RAID, raidBanner!!.kind)

        val knightState = sevenState.copy(
            revision = sevenState.revision + 1,
            players = sevenState.players.map { p ->
                if (p.id == "c2") {
                    p.copy(
                        knightsPlayed = 1,
                        resources = p.resources + (CatanResource.LUMBER to 2),
                    )
                } else {
                    p
                }
            },
            lastDevCardReveal = CatanDevCardReveal(
                seq = 2,
                playerId = "c2",
                cardType = CatanDevCardType.KNIGHT,
                isPurchase = false,
            ),
        )
        val knightBanner = CatanTableEffectsDetector.detectDramaticBanner(sevenState, knightState, isPersian = false, seqBase = 2L)
        assertNotNull(knightBanner)
        assertEquals(CatanDramaticBannerKind.KNIGHT_CHARGE, knightBanner!!.kind)

        val popups = CatanTableEffectsDetector.detectResourcePopups(sevenState, knightState, seqBase = 3L)
        assertEquals(1, popups.size)
        assertEquals(CatanResource.LUMBER, popups.first().resource)
        assertEquals(2, popups.first().delta)

        composeRule.setContent {
            GuildHallTheme(darkTheme = true) {
                CatanIslandCanvas(
                    state = knightState,
                    legalVertices = emptySet(),
                    legalEdges = emptySet(),
                    legalRobberHexes = emptySet(),
                    onVertexTapped = {},
                    onEdgeTapped = {},
                    onHexTapped = {},
                    isPersian = false,
                )
                CatanTableEffectsOverlay(
                    state = knightState,
                    isPersian = false,
                    previewPopups = listOf(
                        CatanFloatingResourcePopup(
                            id = 501L,
                            playerName = "Captain Bot",
                            colorIndex = 1,
                            resource = CatanResource.LUMBER,
                            delta = 2,
                        ),
                    ),
                    previewBanner = CatanDramaticBannerEvent(
                        id = 601L,
                        kind = CatanDramaticBannerKind.KNIGHT_CHARGE,
                        title = "KNIGHT CHARGE!",
                        subtitle = "Captain Bot leads Knight #1 into battle!",
                        accentColorIndex = 1,
                    ),
                    previewBanter = CatanBotBanterEvent(
                        id = 701L,
                        speakerName = "Captain Bot",
                        personaTitle = "Magistrate Vale",
                        colorIndex = 1,
                        quote = "Knights forward!",
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("catan_zoom_in_btn").performClick()
        composeRule.onNodeWithTag("catan_zoom_scale_label").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_recenter_map_btn").performClick()

        composeRule.onNodeWithTag("catan_resource_popup_layer").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_resource_popup_501").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_knight_charge_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_bot_banter_bubble").assertIsDisplayed()
    }
}
