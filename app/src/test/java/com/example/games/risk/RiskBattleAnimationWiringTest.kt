package com.example.games.risk

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.viewmodel.RoomChatUiState
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.ui.components.RiskBattleAnimationEvent
import com.example.games.risk.ui.components.RiskBattleFxDetector
import com.example.games.risk.ui.screens.RiskMatchWorkspaceScreen
import com.example.games.risk.viewmodel.RiskUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/**
 * Regression guard for the two-stage Risk combat choreography: an active battle event must render
 * the center 3D tumbling-dice overlay on top of the match workspace, and dismissing it must clear
 * the state-driven event without tearing down the whole match screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w880dp-h440dp-land-xxhdpi")
class RiskBattleAnimationWiringTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun matchState() = RiskEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p1", "Commander A", 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "Commander B", 1, ready = true, host = false, avatarId = 1, isBot = true),
        ),
        mode = GameMode.PASS_AND_PLAY,
        random = Random(41),
    )

    private fun battleEvent() = RiskBattleAnimationEvent(
        eventId = "wire_anim_1",
        report = RiskBattleReport(
            attackerId = "p1",
            defenderId = "p2",
            fromTerritoryId = "alaska",
            toTerritoryId = "kamchatka",
            attackerDice = listOf(6, 5),
            defenderDice = listOf(3, 2),
            attackerLosses = 0,
            defenderLosses = 2,
            conquered = false,
            wasBlitz = false,
            roundsFought = 1,
        ),
        attackerName = "Commander A",
        attackerColorIndex = 0,
        defenderName = "Commander B",
        defenderColorIndex = 1,
        isManualDice = false,
    )

    @Test
    fun activeBattleEventRendersTumblingDiceOverlayAndDismissesWithoutLosingWorkspace() {
        val base = matchState()
        val uiState = mutableStateOf(
            RiskUiState(
                gameState = base.copy(
                    phase = RiskPhase.ATTACK.name,
                    activePlayerIndex = 0,
                ),
                activeBattleAnimation = battleEvent(),
                showOtherPlayersDiceRolls = true,
            )
        )
        var dismissals = 0

        // Freeze the frame clock before composition so the dice tumble/auto-handoff cannot race
        // the assertions (setContent otherwise idles through the whole ~2s roll sequence).
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                RiskMatchWorkspaceScreen(
                    uiState = uiState.value,
                    soundEnabled = true,
                    roomChatState = RoomChatUiState(),
                    onToggleSound = {},
                    onTerritoryTapped = {},
                    onSetDeployBatch = {},
                    onUndoLastReinforce = {},
                    onUndoAllReinforce = {},
                    onConfirmReinforce = {},
                    onDismissBattleAnimation = {
                        dismissals++
                        uiState.value = uiState.value.copy(activeBattleAnimation = null)
                    },
                    onSelectAttackDice = {},
                    onRollAttack = {},
                    onAutoBlitz = {},
                    onConfirmOccupy = {},
                    onEndAttack = {},
                    onConfirmFortify = {},
                    onSkipFortify = {},
                    onToggleCardSelection = {},
                    onAutoPickCardSet = {},
                    onConfirmTradeCards = {},
                    onSetCardsSheetOpen = {},
                    onSetMissionDialogOpen = {},
                    onSetRulesDialogOpen = {},
                    onToggleBattleLog = {},
                    onRevealPrivacyCurtain = {},
                    onClearSelection = {},
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onRematchPassAndPlay = {},
                    onExitToHub = {},
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(400)

        // The match workspace exists and the dice overlay is composed above the map.
        composeTestRule.onNodeWithTag("risk_match_workspace").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_battle_animation_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_3d_dice_stage", useUnmergedTree = true).assertIsDisplayed()

        // Tap-to-resolve must dismiss the overlay but keep the board alive.
        composeTestRule.onNodeWithTag("risk_battle_overlay_dismiss").performClick()
        composeTestRule.mainClock.advanceTimeBy(400)

        assertEquals(1, dismissals)
        composeTestRule.onNodeWithTag("risk_battle_animation_overlay").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risk_match_workspace").assertIsDisplayed()
    }

    @Test
    fun diceOverlayKeepsTumblingWhenStateEventIsClearedMidRollThenHandsOffToMap() {
        val base = matchState()
        val uiState = mutableStateOf(
            RiskUiState(
                gameState = base.copy(phase = RiskPhase.ATTACK.name, activePlayerIndex = 0),
                activeBattleAnimation = battleEvent(),
                showOtherPlayersDiceRolls = true,
            )
        )
        var dismissals = 0

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                RiskMatchWorkspaceScreen(
                    uiState = uiState.value,
                    soundEnabled = true,
                    roomChatState = RoomChatUiState(),
                    onToggleSound = {},
                    onTerritoryTapped = {},
                    onSetDeployBatch = {},
                    onUndoLastReinforce = {},
                    onUndoAllReinforce = {},
                    onConfirmReinforce = {},
                    onDismissBattleAnimation = {
                        dismissals++
                        uiState.value = uiState.value.copy(activeBattleAnimation = null)
                    },
                    onSelectAttackDice = {},
                    onRollAttack = {},
                    onAutoBlitz = {},
                    onConfirmOccupy = {},
                    onEndAttack = {},
                    onConfirmFortify = {},
                    onSkipFortify = {},
                    onToggleCardSelection = {},
                    onAutoPickCardSet = {},
                    onConfirmTradeCards = {},
                    onSetCardsSheetOpen = {},
                    onSetMissionDialogOpen = {},
                    onSetRulesDialogOpen = {},
                    onToggleBattleLog = {},
                    onRevealPrivacyCurtain = {},
                    onClearSelection = {},
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onRematchPassAndPlay = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.onNodeWithTag("risk_battle_animation_overlay").assertIsDisplayed()

        // Simulate the ViewModel/turn-flow clearing activeBattleAnimation mid-roll (bot pacing,
        // turn handoff, ON_RESUME): the latched overlay must keep tumbling instead of vanishing.
        uiState.value = uiState.value.copy(activeBattleAnimation = null)
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("risk_battle_animation_overlay").assertIsDisplayed()

        // The roll still completes its own stage-1 choreography, resolves the map handoff, and
        // dismisses normally.
        composeTestRule.mainClock.advanceTimeBy(4_000)
        composeTestRule.onNodeWithTag("risk_battle_animation_overlay").assertDoesNotExist()
        assertEquals(1, dismissals)
    }

    @Test
    fun onMapBattleFxStaysRenderableAfterStateEventIsClearedMidFlight() {
        val event = battleEvent()

        // Mid-choreography: the salvo must keep rendering even though the ViewModel already
        // cleared activeBattleAnimation right after the dice handoff.
        assertTrue(RiskBattleFxDetector.isBattleFxRenderable(renderedEvent = event, progress = 0f))
        assertTrue(RiskBattleFxDetector.isBattleFxRenderable(renderedEvent = event, progress = 0.5f))
        assertTrue(RiskBattleFxDetector.isBattleFxRenderable(renderedEvent = event, progress = 0.994f))

        // Completed or missing snapshot: nothing left to draw.
        assertFalse(RiskBattleFxDetector.isBattleFxRenderable(renderedEvent = event, progress = 0.995f))
        assertFalse(RiskBattleFxDetector.isBattleFxRenderable(renderedEvent = event, progress = 1f))
        assertFalse(RiskBattleFxDetector.isBattleFxRenderable(renderedEvent = null, progress = 0.5f))
    }
}
