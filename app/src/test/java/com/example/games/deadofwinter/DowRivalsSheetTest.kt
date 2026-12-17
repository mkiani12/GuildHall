package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowRivalsSheet
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowRivalsSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createTwoPlayerState(seed: Long = 811L): DowGameState {
        return DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Elena", 0, host = true),
                LobbySeat("p2", "Marcus", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = seed, crossroadsEnabled = false),
            sessionId = "dow_rivals_sheet_$seed",
        )
    }

    @Test
    fun `rivals sheet shows turn strip rival card and survivor row`() {
        val state = createTwoPlayerState()
        val strings = DowStrings(isPersian = false)
        val firstSurvivorId = state.playerById("p1")!!.survivors.first().instanceId

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowRivalsSheet(
                    state = state,
                    viewingPlayerId = "p1",
                    strings = strings,
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_rivals_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_rivals_turn_strip").assertIsDisplayed()
        composeTestRule.onNodeWithText("Turn 1 of 2").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_rival_card_p1").assertExists()
        composeTestRule.onNodeWithTag("dow_rival_survivor_$firstSurvivorId").assertExists()

        // The other seat is rendered too, even if its card starts below the first viewport.
        composeTestRule.onNodeWithTag("dow_rivals_list")
            .performScrollToNode(hasTestTag("dow_rival_card_p2"))
        composeTestRule.onNodeWithTag("dow_rival_card_p2").assertExists()
    }

    @Test
    fun `rivals sheet keeps hands and secret objectives private before any exile`() {
        val state = createTwoPlayerState(seed = 812L)
        val strings = DowStrings(isPersian = false)
        val rival = state.playerById("p2")!!
        val equippedNamesAnywhere = state.players
            .flatMap { player -> player.survivors.flatMap { it.equippedItemIds } }
            .mapNotNull { itemId -> DowContent.itemById(itemId)?.name }
            .toSet()
        val hiddenHandItem = rival.hand
            .mapNotNull { itemId -> DowContent.itemById(itemId) }
            .firstOrNull { it.name !in equippedNamesAnywhere }
        val secretObjective = DowContent.secretObjectiveById(rival.secretObjectiveId)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowRivalsSheet(
                    state = state,
                    viewingPlayerId = "p1",
                    strings = strings,
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        // Public label is present and the hand is exposed as a count only.
        composeTestRule.onNodeWithText("Public information only", substring = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("${strings.digit(rival.hand.size)} in hand")
            .onFirst()
            .assertExists()

        hiddenHandItem?.let { item ->
            composeTestRule.onNodeWithText(item.name).assertDoesNotExist()
        }
        secretObjective?.let { objective ->
            // The sheet never resolves the objective: neither its id nor its narrative text.
            composeTestRule.onNodeWithText(objective.id).assertDoesNotExist()
            objective.narrativeEn.takeIf { it.isNotBlank() }?.let { narrative ->
                composeTestRule.onNodeWithText(narrative).assertDoesNotExist()
            }
        }
        composeTestRule.onNodeWithText("Betrayer").assertDoesNotExist()
        composeTestRule.onNodeWithText("خیانتکار").assertDoesNotExist()
    }

    @Test
    fun `rivals sheet renders persian title and public notice`() {
        val state = createTwoPlayerState(seed = 813L)
        val strings = DowStrings(isPersian = true)

        composeTestRule.setContent {
            GuildHallTheme(isPersian = true, darkTheme = true) {
                DowRivalsSheet(
                    state = state,
                    viewingPlayerId = "p1",
                    strings = strings,
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("بازیکنان").assertIsDisplayed()
        composeTestRule.onNodeWithText("فقط اطلاعات عمومی", substring = true).assertIsDisplayed()
    }

    @Test
    fun `exiled players carry an exile badge and the public betrayal verdict`() {
        val base = createTwoPlayerState(seed = 815L)
        val state = base.copy(
            players = base.players.map { player ->
                when (player.id) {
                    "p1" -> player.copy(isExiled = true, isBetrayer = true)
                    else -> player.copy(isExiled = true, isBetrayer = false)
                }
            },
        )
        val strings = DowStrings(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowRivalsSheet(
                    state = state,
                    viewingPlayerId = "p1",
                    strings = strings,
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_rival_exile_badge_p1").assertExists()
        composeTestRule.onNodeWithTag("dow_rival_traitor_badge_p1").assertExists()
        composeTestRule.onNodeWithText(strings.rivalsBetrayer).assertExists()

        composeTestRule.onNodeWithTag("dow_rivals_list")
            .performScrollToNode(hasTestTag("dow_rival_card_p2"))
        composeTestRule.onNodeWithTag("dow_rival_exile_badge_p2").assertExists()
        composeTestRule.onNodeWithTag("dow_rival_traitor_badge_p2").assertExists()
        composeTestRule.onNodeWithText(strings.rivalsNotBetrayer).assertExists()
    }

    @Test
    fun `tapping a rival survivor row opens ability inspection for that survivor`() {
        val state = createTwoPlayerState(seed = 816L)
        val strings = DowStrings(isPersian = false)
        val rivalSurvivorId = state.playerById("p2")!!.survivors.first().instanceId
        var inspectedId: String? = null

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowRivalsSheet(
                    state = state,
                    viewingPlayerId = "p1",
                    strings = strings,
                    onDismiss = {},
                    onInspectSurvivor = { inspectedId = it },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_rivals_list")
            .performScrollToNode(hasTestTag("dow_rival_survivor_$rivalSurvivorId"))
        composeTestRule.onNodeWithTag("dow_rival_survivor_$rivalSurvivorId")
            .performClick()
        assertEquals(rivalSurvivorId, inspectedId)
    }

    @Test
    fun `rivals button in match workspace opens the rivals sheet`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = DowSessionViewModel(app)
        val match = createTwoPlayerState(seed = 814L)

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
                    viewModel = viewModel,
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
        composeTestRule.onNodeWithTag("dow_rivals_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_rivals_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_rivals_turn_strip").assertIsDisplayed()
    }
}
