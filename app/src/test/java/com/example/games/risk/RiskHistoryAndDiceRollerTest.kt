package com.example.games.risk

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskLogEntry
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskTerritoryState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.unit.dp
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskBattleAnimationEvent
import com.example.games.risk.ui.components.RiskBattleAnimationOverlay
import com.example.games.risk.ui.components.RiskBottomCommandDock
import com.example.games.risk.ui.components.RiskCollapsibleHistoryLog
import com.example.games.risk.ui.components.RiskDiceRollerPanel
import com.example.games.risk.viewmodel.RiskUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RiskHistoryAndDiceRollerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun collapsibleHistoryLogExpandsFiltersAndCollapsesRecordedEvents() {
        val entries = listOf(
            RiskLogEntry("e1", 1, "Commander deployed +4 to Alaska (6 total).", "REINFORCE"),
            RiskLogEntry("e2", 1, "Commander attacked Kamchatka [6,5,2] vs [4,3]: -0 atk, -2 def.", "BATTLE"),
            RiskLogEntry("e3", 1, "Commander fortified Northwest Territory from Alaska (+2 armies).", "MOVE"),
        )
        var expanded by mutableStateOf(false)
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                RiskCollapsibleHistoryLog(
                    entries = entries,
                    expanded = expanded,
                    strings = strings,
                    onToggleExpanded = { expanded = !expanded },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_history_toggle_bar").assertIsDisplayed()

        // Expand collapsible chronicle
        composeTestRule.onNodeWithTag("risk_history_toggle_bar").performClick()
        composeTestRule.waitForIdle()
        assertTrue(expanded)
        composeTestRule.onNodeWithTag("risk_history_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_history_item_e1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_history_item_e2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_history_item_e3").assertIsDisplayed()

        // Filter to Battles only
        composeTestRule.onNodeWithTag("risk_history_filter_BATTLES").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_history_item_e2").assertIsDisplayed()

        // Filter to Reinforcements only
        composeTestRule.onNodeWithTag("risk_history_filter_REINFORCE").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_history_item_e1").assertIsDisplayed()

        // Collapse again
        composeTestRule.onNodeWithTag("risk_history_toggle_bar").performClick()
        composeTestRule.waitForIdle()
        assertTrue(!expanded)
    }

    @Test
    fun customDiceRollerResolvesManualInputAndQuickBlitzThroughRiskEngine() {
        val base = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Commander", 0, ready = true, host = true, avatarId = 0, isBot = false),
                LobbySeat("p2", "Rival", 1, ready = true, host = false, avatarId = 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(88),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]
        val customTerritories = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "alaska" -> def.id to RiskTerritoryState(def.id, p1.id, 10)
                "kamchatka" -> def.id to RiskTerritoryState(def.id, p2.id, 3)
                else -> def.id to RiskTerritoryState(def.id, p2.id, 2)
            }
        }
        var gameState by mutableStateOf(
            base.copy(
                phase = RiskPhase.ATTACK.name,
                territories = customTerritories,
                players = base.players.map { it.copy(reinforcementsRemaining = 0) },
            )
        )
        var selectedDice by mutableIntStateOf(3)
        var lastBlitzStopAt = -1
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                RiskDiceRollerPanel(
                    originArmies = gameState.territories["alaska"]!!.armies,
                    targetArmies = gameState.territories["kamchatka"]!!.armies,
                    selectedAttackDice = selectedDice,
                    lastBattleReport = gameState.lastBattleReport,
                    allowManualDiceInput = true,
                    strings = strings,
                    onSelectAttackDice = { selectedDice = it },
                    onRollDigital = {
                        val out = RiskEngine.applyAction(
                            gameState,
                            RiskAction(
                                senderId = p1.id,
                                actionType = RiskActionTypes.ATTACK,
                                fromId = "alaska",
                                toId = "kamchatka",
                                attackDice = selectedDice,
                            ),
                            random = Random(12),
                        )
                        if (out.accepted) gameState = out.state
                    },
                    onRollManualDice = { atk, def ->
                        val out = RiskEngine.applyAction(
                            gameState,
                            RiskAction(
                                senderId = p1.id,
                                actionType = RiskActionTypes.ATTACK,
                                fromId = "alaska",
                                toId = "kamchatka",
                                attackDice = atk.size,
                                manualAttackerDice = atk,
                                manualDefenderDice = def,
                            ),
                        )
                        if (out.accepted) gameState = out.state
                    },
                    onQuickBlitz = { keep ->
                        lastBlitzStopAt = keep
                        val out = RiskEngine.applyAction(
                            gameState,
                            RiskAction(
                                senderId = p1.id,
                                actionType = RiskActionTypes.BLITZ,
                                fromId = "alaska",
                                toId = "kamchatka",
                                attackDice = 3,
                                stopAtArmies = keep,
                            ),
                            random = Random(99),
                        )
                        if (out.accepted) gameState = out.state
                    },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_dice_roller_panel").assertIsDisplayed()

        // 1. Switch to Manual Input mode, adjust Defender die 0 to 1, and resolve manual dice
        composeTestRule.onNodeWithTag("risk_dice_mode_manual").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_manual_def_die_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_manual_def_die_0").performClick()
        composeTestRule.onNodeWithTag("risk_manual_pip_1").performClick()
        composeTestRule.waitForIdle()

        // Default manual atk dice are [6, 5, 4] vs def [1, 3] -> sorted [6, 5, 4] vs [3, 1] -> -2 defender!
        composeTestRule.onNodeWithTag("risk_roll_volley_btn").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(gameState.lastBattleReport)
        assertEquals(0, gameState.lastBattleReport?.attackerLosses)
        assertEquals(2, gameState.lastBattleReport?.defenderLosses)
        assertEquals(1, gameState.territories["kamchatka"]?.armies)

        // 2. Choose Keep 2 garrison floor and tap Quick-Blitz auto-roll
        composeTestRule.onNodeWithTag("risk_blitz_keep_2").performClick()
        composeTestRule.onNodeWithTag("risk_auto_blitz_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, lastBlitzStopAt)
        assertTrue(gameState.lastBattleReport?.wasBlitz == true)
    }

    @Test
    fun battleAnimationOverlayDisplaysManualAndQuickBlitzDiceAndDismissesOnTap() {
        val strings = RiskStringBundle(isPersian = false)
        var currentEvent by mutableStateOf<RiskBattleAnimationEvent?>(
            RiskBattleAnimationEvent(
                eventId = "manual_1",
                report = RiskBattleReport(
                    attackerId = "p1",
                    defenderId = "p2",
                    fromTerritoryId = "alaska",
                    toTerritoryId = "kamchatka",
                    attackerDice = listOf(6, 5, 2),
                    defenderDice = listOf(4, 3),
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
                isManualDice = true,
            )
        )
        var dismissCount = 0

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 360.dp)) {
                    RiskBattleAnimationOverlay(
                        event = currentEvent,
                        strings = strings,
                        autoDismissEnabled = false,
                        onDismiss = {
                            dismissCount++
                            currentEvent = null
                        },
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_battle_animation_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_battle_overlay_mode_badge")
            .assertIsDisplayed()
            .assertTextContains("MANUAL DICE", substring = true)

        // Tap dismisses the overlay immediately
        composeTestRule.onNodeWithTag("risk_battle_overlay_dismiss").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, dismissCount)

        // Trigger a Quick-Blitz conquest event and verify badge & conquest banner
        composeTestRule.runOnUiThread {
            currentEvent = RiskBattleAnimationEvent(
                eventId = "blitz_2",
                report = RiskBattleReport(
                    attackerId = "p1",
                    defenderId = "p2",
                    fromTerritoryId = "alaska",
                    toTerritoryId = "kamchatka",
                    attackerDice = listOf(6, 6, 4),
                    defenderDice = listOf(2, 1),
                    attackerLosses = 1,
                    defenderLosses = 4,
                    conquered = true,
                    wasBlitz = true,
                    roundsFought = 3,
                ),
                attackerName = "Commander A",
                attackerColorIndex = 0,
                defenderName = "Commander B",
                defenderColorIndex = 1,
                isManualDice = false,
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_battle_animation_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_battle_overlay_mode_badge")
            .assertIsDisplayed()
            .assertTextContains("QUICK-BLITZ", substring = true)
        composeTestRule.onNodeWithTag("risk_battle_overlay_outcome").assertIsDisplayed()
    }

    @Test
    fun reinforceCommandDockUndoResetAndConfirmButtonsIntegrateWithRiskEngine() {
        val base = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Commander", 0, ready = true, host = true, avatarId = 0, isBot = false),
                LobbySeat("p2", "Rival", 1, ready = true, host = false, avatarId = 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(45),
        )
        val p1 = base.players[0]
        val ownedId = base.territories.values.first { it.ownerId == p1.id }.territoryId
        val startArmies = base.territories[ownedId]!!.armies
        val step1 = RiskEngine.applyAction(
            base.copy(
                phase = RiskPhase.REINFORCE.name,
                players = base.players.map {
                    if (it.id == p1.id) it.copy(reinforcementsRemaining = 3) else it
                },
            ),
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = ownedId,
                count = 1,
                autoFinalize = false,
            ),
        ).state
        val placedState = RiskEngine.applyAction(
            step1,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = ownedId,
                count = 2,
                autoFinalize = false,
            ),
        ).state

        var gameState by mutableStateOf(placedState)
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                RiskBottomCommandDock(
                    uiState = RiskUiState(gameState = gameState),
                    state = gameState,
                    strings = strings,
                    canLocalAct = true,
                    allowManualDiceInput = true,
                    onSetDeployBatch = {},
                    onUndoLastReinforce = {
                        val out = RiskEngine.applyAction(
                            gameState,
                            RiskAction(senderId = p1.id, actionType = RiskActionTypes.UNDO_REINFORCE, count = 1),
                        )
                        if (out.accepted) gameState = out.state
                    },
                    onUndoAllReinforce = {
                        val out = RiskEngine.applyAction(
                            gameState,
                            RiskAction(senderId = p1.id, actionType = RiskActionTypes.UNDO_REINFORCE, count = -1),
                        )
                        if (out.accepted) gameState = out.state
                    },
                    onConfirmReinforce = {
                        val out = RiskEngine.applyAction(
                            gameState,
                            RiskAction(senderId = p1.id, actionType = RiskActionTypes.CONFIRM_REINFORCE),
                        )
                        if (out.accepted) gameState = out.state
                    },
                    onOpenCards = {},
                    onSelectAttackDice = {},
                    onRollAttack = {},
                    onRollManualDice = { _, _ -> },
                    onAutoBlitz = {},
                    onConfirmOccupy = {},
                    onEndAttack = {},
                    onConfirmFortify = {},
                    onSkipFortify = {},
                    onClearSelection = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        // With 2 staged placements and 0 remaining, Undo, Reset, and Confirm & Attack are all displayed
        composeTestRule.onNodeWithTag("risk_undo_reinforce_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_undo_all_reinforce_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_confirm_reinforce_btn").assertIsDisplayed()

        // Tap Reset All -> reverts both staged placements and restores all 3 armies to pool
        composeTestRule.onNodeWithTag("risk_undo_all_reinforce_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, gameState.activePlayer()!!.reinforcementsRemaining)
        assertEquals(startArmies, gameState.territories[ownedId]!!.armies)
        assertFalse(gameState.turnReinforcements.isNotEmpty())

        // Re-stage 1 army, undo it via single Undo, then stage all 3 and Confirm & Attack
        gameState = RiskEngine.applyAction(
            gameState,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = ownedId,
                count = 1,
                autoFinalize = false,
            ),
        ).state
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_undo_reinforce_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, gameState.activePlayer()!!.reinforcementsRemaining)

        gameState = RiskEngine.applyAction(
            gameState,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = ownedId,
                count = 3,
                autoFinalize = false,
            ),
        ).state
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_confirm_reinforce_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(RiskPhase.ATTACK, gameState.phaseEnum())
    }
}


