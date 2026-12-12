package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.preparation.PreparationPhase
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowCrisisContribution
import com.example.games.deadofwinter.model.DowCrisisOutcomeTypes
import com.example.games.deadofwinter.model.DowCrisisResolutionRecord
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowMoraleEventRecord
import com.example.games.deadofwinter.model.DowMoraleSourceTypes
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowCrisisResolutionLogSheet
import com.example.games.deadofwinter.ui.components.DowTopMoraleMeter
import com.example.games.deadofwinter.ui.components.DowTopTelemetryHud
import com.example.games.deadofwinter.ui.screens.DowColonyHubScreen
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowCrisisLogAndWorkspaceUxTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createBaseState(seed: Long = 301L): DowGameState {
        return DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Elena", 0, host = true),
                LobbySeat("p2", "Marcus", 1),
                LobbySeat("p3", "Sora", 2),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = seed, crossroadsEnabled = false),
            sessionId = "dow_crisis_ux_$seed",
        ).copy(activeCrossroads = null)
    }

    @Test
    fun `resolveColonyPhase records crisis outcomes and morale deltas for failed prevented and bonus crises`() {
        val base = createBaseState(seed = 404L)
        val crisis = base.currentCrisis()!!
        val needed = DowEngine.crisisNeeded(base)
        val matchingSymbol = crisis.preventSymbols.first()
        val matchingItem = DowContent.items.first { matchingSymbol in it.symbols }

        // 1. Failed crisis + Starvation + Waste overflow
        val failSetup = base.copy(
            phase = DowPhase.COLONY_PHASE.name,
            colony = base.colony.copy(
                food = 0,
                morale = 7,
                waste = List(10) { "w_$it" },
                improvements = emptyList(),
            ),
            crisisContributions = emptyList(),
        )
        val failOutcome = DowEngine.applyAction(
            failSetup,
            DowAction(senderId = "p1", actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
        )
        assertTrue(failOutcome.accepted)
        val afterFail = failOutcome.state
        assertEquals(1, afterFail.crisisHistory.size)
        val failedRecord = afterFail.crisisHistory.first()
        assertEquals(DowCrisisOutcomeTypes.FAILED, failedRecord.outcome)
        assertEquals(0, failedRecord.score)
        assertEquals(needed, failedRecord.needed)
        assertEquals(-crisis.failureMorale, failedRecord.moraleDelta)
        assertTrue(afterFail.moraleHistory.any { it.source == DowMoraleSourceTypes.STARVATION && it.delta < 0 })
        assertTrue(afterFail.moraleHistory.any { it.source == DowMoraleSourceTypes.WASTE && it.delta < 0 })
        assertTrue(afterFail.moraleHistory.any { it.source == DowMoraleSourceTypes.CRISIS && it.delta < 0 })

        // 2. Prevented crisis (score == needed)
        val preventedSetup = base.copy(
            phase = DowPhase.COLONY_PHASE.name,
            colony = base.colony.copy(food = 10, morale = 6, waste = emptyList()),
            crisisContributions = listOf(
                DowCrisisContribution(playerId = "p1", itemIds = List(needed) { matchingItem.id }),
            ),
        )
        val preventedOutcome = DowEngine.applyAction(
            preventedSetup,
            DowAction(senderId = "p1", actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
        )
        assertTrue(preventedOutcome.accepted)
        val preventedRecord = preventedOutcome.state.crisisHistory.first()
        assertEquals(DowCrisisOutcomeTypes.PREVENTED, preventedRecord.outcome)
        assertEquals(0, preventedRecord.moraleDelta)

        // 3. Bonus crisis (score >= needed + 2)
        val bonusSetup = base.copy(
            phase = DowPhase.COLONY_PHASE.name,
            colony = base.colony.copy(food = 10, morale = 5, waste = emptyList()),
            crisisContributions = listOf(
                DowCrisisContribution(playerId = "p1", itemIds = List(needed + 2) { matchingItem.id }),
            ),
        )
        val bonusOutcome = DowEngine.applyAction(
            bonusSetup,
            DowAction(senderId = "p1", actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
        )
        assertTrue(bonusOutcome.accepted)
        val bonusRecord = bonusOutcome.state.crisisHistory.first()
        assertEquals(DowCrisisOutcomeTypes.BONUS, bonusRecord.outcome)
        assertEquals(crisis.bonusMorale, bonusRecord.moraleDelta)
        assertTrue(bonusOutcome.state.moraleHistory.any { it.source == DowMoraleSourceTypes.CRISIS && it.delta > 0 })
    }

    @Test
    fun `crisis resolution log sheet opens from morale meter and hud button and filters entries`() {
        val base = createBaseState(seed = 505L)
        val populated = base.copy(
            crisisHistory = listOf(
                DowCrisisResolutionRecord(
                    id = "cr_1",
                    round = 1,
                    crisisId = base.currentCrisisId ?: "c_1",
                    titleEn = "Fuel Shortage",
                    titleFa = "کمبود سوخت",
                    score = 1,
                    needed = 3,
                    outcome = DowCrisisOutcomeTypes.FAILED,
                    moraleDelta = -2,
                    moraleAfter = 4,
                    zombiesAdded = 1,
                    wasteAdded = 0,
                ),
            ),
            moraleHistory = listOf(
                DowMoraleEventRecord(
                    id = "mr_1",
                    round = 1,
                    delta = -1,
                    moraleBefore = 6,
                    moraleAfter = 5,
                    source = DowMoraleSourceTypes.STARVATION,
                    reasonEn = "Starvation token added",
                    reasonFa = "توکن گرسنگی اضافه شد",
                ),
            ),
        )
        val strings = DowStrings(isPersian = false)

        composeTestRule.setContent {
            var state by remember { mutableStateOf(base) }
            var sheetOpen by remember { mutableStateOf(false) }

            GuildHallTheme(darkTheme = true) {
                DowTopTelemetryHud(
                    state = state,
                    strings = strings,
                    soundEnabled = true,
                    showChatButton = false,
                    unreadChatCount = 0,
                    onBackPressed = {},
                    onToggleSound = {},
                    onOpenChat = {},
                    onOpenArchive = {},
                    onOpenMatchMenu = {},
                    onTapCrisis = {},
                    onOpenCrisisLog = { sheetOpen = true },
                )
                if (sheetOpen) {
                    DowCrisisResolutionLogSheet(
                        state = state,
                        strings = strings,
                        onDismiss = {
                            sheetOpen = false
                            state = populated
                        },
                    )
                }
            }
        }

        // Open by tapping the top HUD Colony Morale Meter -> verify empty state
        composeTestRule.onNodeWithTag("dow_hud_morale_meter").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_crisis_resolution_log_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crisis_log_empty").assertIsDisplayed()

        // Close sheet (switches test state to populated)
        composeTestRule.onNodeWithTag("dow_crisis_log_close_btn").performClick()
        composeTestRule.waitForIdle()

        // Re-open via dedicated HUD Crisis Log button -> verify both entries & filters
        composeTestRule.onNodeWithTag("dow_hud_crisis_log_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_crisis_log_item_cr_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_morale_log_item_mr_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_crisis_log_filter_crises").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_crisis_log_item_cr_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_morale_log_item_mr_1").assertDoesNotExist()

        composeTestRule.onNodeWithTag("dow_crisis_log_filter_morale").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_morale_log_item_mr_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crisis_log_item_cr_1").assertDoesNotExist()

        composeTestRule.onNodeWithTag("dow_crisis_log_filter_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_crisis_log_item_cr_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_morale_log_item_mr_1").assertIsDisplayed()
    }

    @Test
    fun `top morale meter displays animated floating delta badge when morale changes`() {
        val base = createBaseState(seed = 606L).let { s ->
            s.copy(colony = s.colony.copy(morale = 6))
        }
        val stateHolder = mutableStateOf(base)
        val strings = DowStrings(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowTopMoraleMeter(
                    state = stateHolder.value,
                    strings = strings,
                    onTapCrisis = {},
                    onTapMoraleLog = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_hud_morale_value").assertTextContains("6/10")

        // Pause auto-advance so we assert the transient 1400ms floating delta badge mid-flight
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread {
            stateHolder.value = base.copy(colony = base.colony.copy(morale = 4))
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.onNodeWithTag("dow_hud_morale_value").assertTextContains("4/10")
        composeTestRule.onNodeWithTag("dow_hud_morale_delta_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_morale_delta_badge").assertTextContains("-2")
        composeTestRule.mainClock.autoAdvance = true
    }

    @Test
    fun `focused turn workspace renders turn guidance strip collapsible hub drawers and collapsible command deck`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val match = createBaseState(seed = 707L).let { s ->
            val cleanDoors = List(6) { 0 }
            val healthyPlayers = s.players.map { p ->
                p.copy(
                    survivors = p.survivors.map { it.copy(wounds = 0, frostbite = 0, locationId = DowBoard.COLONY_ID) },
                )
            }
            s.copy(
                colony = s.colony.copy(food = 8, entranceZombies = cleanDoors, starvation = 0),
                players = healthyPlayers,
            )
        }

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = match,
                        selectedSurvivorId = match.players.first().survivors.first().instanceId,
                    ),
                    nearbyState = NearbyConnectionUiState(),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    activeOnlineHostUid = null,
                    currentOnlineUid = null,
                    soundEnabled = true,
                    onToggleSound = {},
                    roomChatState = RoomChatUiState(),
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onExitToHub = {},
                    onTerminateMatchAsHost = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_turn_guidance_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_crisis_log_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_command_deck_toggle_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Scroll inside compact Colony Hub and verify collapsible drawer headers + Focus Mode toggle
        composeTestRule.onNodeWithTag("dow_colony_hub_screen").performScrollToKey("colony_entrances")
        composeTestRule.onNodeWithTag("dow_hub_focus_mode_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_drawer_defenses_header").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_colony_door_0").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_colony_hub_screen").performScrollToKey("colony_activity_log")
        composeTestRule.onNodeWithTag("dow_drawer_activity_log_header").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_colony_activity_log").assertIsDisplayed()
    }

    @Test
    fun `preparation color picker overlay renders inside edge-to-edge dialog with accessible color buttons and bottom bar`() {
        val seats = listOf(
            LobbySeat("p1", "Elena", 0, host = true),
            LobbySeat("p2", "Marcus", 1),
            LobbySeat("p3", "Sora", 2),
        )
        val initialPrep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        val colorDraftPrep = initialPrep.copy(
            phase = PreparationPhase.COLOR_DRAFT.name,
            activePickerSeatId = "p1",
            seats = initialPrep.seats.mapIndexed { idx, seat ->
                seat.copy(resolvedPickRank = idx + 1)
            },
        )
        var pickedColor: Int? = null

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                GamePreparationOverlay(
                    state = colorDraftPrep,
                    localSeatId = "p1",
                    isPassAndPlay = true,
                    isHostOrLocal = true,
                    isPersian = false,
                    onRollDie = {},
                    onPickColor = { _, colorIdx -> pickedColor = colorIdx },
                    onLaunchMatch = {},
                    onCancel = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prep_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_bottom_bar").assertIsDisplayed()
        val firstColorIdx = colorDraftPrep.colorPalette.first().colorIndex
        composeTestRule.onNodeWithTag("prep_color_option_$firstColorIdx").assertIsDisplayed().performClick()
        assertEquals(firstColorIdx, pickedColor)
    }
}
