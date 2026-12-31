package com.example.games.risk

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskLogEntry
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskObjectiveTier
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskRewardType
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskVictoryMode
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.dp
import com.example.games.risk.model.RiskPendingOccupy
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskBattleRoundRoll
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskBattleAnimationEvent
import com.example.games.risk.ui.components.RiskBattleAnimationOverlay
import com.example.games.risk.ui.components.RiskBottomCommandDock
import com.example.games.risk.ui.components.RiskCollapsibleHistoryLog
import com.example.games.risk.ui.components.RiskCommandersRosterSheet
import com.example.games.risk.ui.components.RiskDiceRollerPanel
import com.example.games.risk.ui.components.RiskObjectivesBoardSheet
import com.example.games.risk.ui.components.matchesFilter
import com.example.games.risk.ui.components.RiskHistoryFilter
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
    fun diceRollerPlacesAttackAboveOptionsRemovesManualInputAndResolvesBlitz() {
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

        // 1. Manual dice input toggle & manual pip picker are completely removed
        composeTestRule.onNodeWithTag("risk_dice_mode_manual").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risk_manual_def_die_0").assertDoesNotExist()

        // 2. Primary Attack CTA is positioned ABOVE the dice count & blitz options
        val attackBounds = composeTestRule.onNodeWithTag("risk_roll_volley_btn").getBoundsInRoot()
        val diceOptBounds = composeTestRule.onNodeWithTag("risk_dice_chip_3").getBoundsInRoot()
        assertTrue(
            "Expected Roll Volley button (${attackBounds.top}) above dice options (${diceOptBounds.top})",
            attackBounds.top < diceOptBounds.top,
        )

        // 3. Roll a digital volley with default max forces (3 dice)
        composeTestRule.onNodeWithTag("risk_roll_volley_btn").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(gameState.lastBattleReport)
        assertEquals(3, gameState.lastBattleReport?.attackerDice?.size)

        // 4. Choose Keep 2 garrison floor and tap Quick-Blitz auto-roll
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

    @Test
    fun occupySliderPresetButtonsHighlightActiveSelection() {
        val base = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Commander", 0, ready = true, host = true, avatarId = 0, isBot = false),
                LobbySeat("p2", "Rival", 1, ready = true, host = false, avatarId = 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(77),
        )
        val occupyState = base.copy(
            phase = RiskPhase.OCCUPY.name,
            pendingOccupy = RiskPendingOccupy(
                fromTerritoryId = "alaska",
                toTerritoryId = "kamchatka",
                minArmies = 3,
                maxArmies = 9,
            ),
        )
        val strings = RiskStringBundle(isPersian = false)
        var confirmedCount = -1

        composeTestRule.setContent {
            GuildHallTheme {
                RiskBottomCommandDock(
                    uiState = RiskUiState(gameState = occupyState),
                    state = occupyState,
                    strings = strings,
                    canLocalAct = true,
                    onSetDeployBatch = {},
                    onUndoLastReinforce = {},
                    onUndoAllReinforce = {},
                    onConfirmReinforce = {},
                    onOpenCards = {},
                    onSelectAttackDice = {},
                    onRollAttack = {},
                    onAutoBlitz = {},
                    onConfirmOccupy = { confirmedCount = it },
                    onEndAttack = {},
                    onConfirmFortify = {},
                    onSkipFortify = {},
                    onClearSelection = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        // Defaults to Max (9) -> Max preset is active/selected
        composeTestRule.onNodeWithTag("risk_occupy_preset_max").assertIsSelected()
        composeTestRule.onNodeWithTag("risk_occupy_preset_min").assertIsNotSelected()
        composeTestRule.onNodeWithTag("risk_occupy_preset_half").assertIsNotSelected()

        // Tap Min -> Min becomes highlighted/selected
        composeTestRule.onNodeWithTag("risk_occupy_preset_min").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_occupy_preset_min").assertIsSelected()
        composeTestRule.onNodeWithTag("risk_occupy_preset_max").assertIsNotSelected()

        // Tap Half -> Half becomes highlighted/selected, then confirm sends half (6)
        composeTestRule.onNodeWithTag("risk_occupy_preset_half").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_occupy_preset_half").assertIsSelected()
        composeTestRule.onNodeWithTag("risk_confirm_occupy_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(6, confirmedCount)
    }

    @Test
    fun revisedDiceRollerSupportsCustomRollCountPresetsAndUntilDominateMode() {
        val strings = RiskStringBundle(isPersian = false)
        var capturedKeep = -1
        var capturedMaxRounds: Int? = -999

        composeTestRule.setContent {
            GuildHallTheme {
                RiskDiceRollerPanel(
                    originArmies = 15,
                    targetArmies = 8,
                    selectedAttackDice = 3,
                    lastBattleReport = null,
                    strings = strings,
                    onSelectAttackDice = {},
                    onRollDigital = {},
                    onQuickBlitz = { keep -> capturedKeep = keep },
                    isRevisedMode = true,
                    onQuickBlitzWithRounds = { keep, maxRounds ->
                        capturedKeep = keep
                        capturedMaxRounds = maxRounds
                    },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_revised_quick_roll_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_blitz_mode_until_end").assertIsSelected()

        // Default mode is Until Dominate / Out (maxRounds = null)
        composeTestRule.onNodeWithTag("risk_auto_blitz_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, capturedKeep)
        assertEquals(null, capturedMaxRounds)

        // Pick 5x preset and trigger Quick Roll
        composeTestRule.onNodeWithTag("risk_blitz_rounds_5").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_blitz_rounds_5").assertIsSelected()
        composeTestRule.onNodeWithTag("risk_blitz_mode_until_end").assertIsNotSelected()
        composeTestRule.onNodeWithTag("risk_auto_blitz_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(5, capturedMaxRounds)

        // Dial custom roll count up to 7x then down to 6x via stepper
        composeTestRule.onNodeWithTag("risk_blitz_rounds_inc").performClick()
        composeTestRule.onNodeWithTag("risk_blitz_rounds_inc").performClick()
        composeTestRule.onNodeWithTag("risk_blitz_rounds_dec").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_auto_blitz_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(6, capturedMaxRounds)

        // Switch back to Until Dominate / Out
        composeTestRule.onNodeWithTag("risk_blitz_mode_until_end").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_blitz_mode_until_end").assertIsSelected()
        composeTestRule.onNodeWithTag("risk_auto_blitz_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, capturedMaxRounds)
    }

    @Test
    fun battleAnimationOverlaySimulatesMultiVolleyQuickRollAndAllowsSkipOrDismiss() {
        val strings = RiskStringBundle(isPersian = false)
        var dismissCount = 0
        val multiEvent = RiskBattleAnimationEvent(
            eventId = "blitz_multi_1",
            report = RiskBattleReport(
                attackerId = "p1",
                defenderId = "p2",
                fromTerritoryId = "alaska",
                toTerritoryId = "kamchatka",
                attackerDice = listOf(6, 5, 3),
                defenderDice = listOf(4, 2),
                attackerLosses = 1,
                defenderLosses = 3,
                conquered = false,
                wasBlitz = true,
                roundsFought = 2,
                requestedMaxRounds = 2,
                roundRolls = listOf(
                    RiskBattleRoundRoll(
                        round = 1,
                        attackerDice = listOf(5, 4, 2),
                        defenderDice = listOf(5, 1),
                        attackerLosses = 1,
                        defenderLosses = 1,
                        attackerArmiesAfter = 9,
                        defenderArmiesAfter = 6,
                    ),
                    RiskBattleRoundRoll(
                        round = 2,
                        attackerDice = listOf(6, 5, 3),
                        defenderDice = listOf(4, 2),
                        attackerLosses = 0,
                        defenderLosses = 2,
                        attackerArmiesAfter = 9,
                        defenderArmiesAfter = 4,
                    ),
                ),
            ),
            attackerName = "Commander A",
            attackerColorIndex = 0,
            defenderName = "Commander B",
            defenderColorIndex = 1,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 380.dp)) {
                    RiskBattleAnimationOverlay(
                        event = multiEvent,
                        strings = strings,
                        autoDismissEnabled = false,
                        onDismiss = { dismissCount++ },
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_battle_animation_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_battle_overlay_mode_badge")
            .assertIsDisplayed()
            .assertTextContains("QUICK-BLITZ", substring = true)
        composeTestRule.onNodeWithTag("risk_battle_overlay_outcome").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_battle_overlay_dismiss").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, dismissCount)
    }

    @Test
    fun commandersRosterRendersCleanlyWithoutManualDiplomacyUiControls() {
        val strings = RiskStringBundle(isPersian = false)
        val base = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Human", 0, ready = true, host = true, avatarId = 0, isBot = false),
                LobbySeat("p2", "General Vance", 1, ready = true, host = false, avatarId = 1, isBot = true),
                LobbySeat("p3", "Marshal Aria", 2, ready = true, host = false, avatarId = 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(91),
        )
        val customTerritories = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "alaska" -> def.id to RiskTerritoryState(def.id, "p1", 6)
                "kamchatka" -> def.id to RiskTerritoryState(def.id, "p2", 2)
                else -> def.id to RiskTerritoryState(def.id, "p3", 2)
            }
        }
        val matchState = base.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            territories = customTerritories,
            players = base.players.map { it.copy(reinforcementsRemaining = 0) },
        )

        composeTestRule.setContent {
            GuildHallTheme {
                RiskBottomCommandDock(
                    uiState = RiskUiState(
                        gameState = matchState,
                        selectedOriginId = "alaska",
                        selectedTargetId = "kamchatka",
                    ),
                    state = matchState,
                    strings = strings,
                    canLocalAct = true,
                    onSetDeployBatch = {},
                    onUndoLastReinforce = {},
                    onUndoAllReinforce = {},
                    onConfirmReinforce = {},
                    onOpenCards = {},
                    onSelectAttackDice = {},
                    onRollAttack = {},
                    onAutoBlitz = {},
                    onConfirmOccupy = {},
                    onEndAttack = {},
                    onConfirmFortify = {},
                    onSkipFortify = {},
                    onClearSelection = {},
                )
                RiskCommandersRosterSheet(
                    state = matchState,
                    strings = strings,
                    localPlayerId = "p1",
                    hostPlayerId = "p1",
                    canHostKick = false,
                    onKickPlayerToBot = {},
                    onReclaimLocalSeat = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_commanders_roster_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_diplomacy_proposal_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risk_ally_betrayal_warning").assertDoesNotExist()
        composeTestRule.onNodeWithText("Propose Pact", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("End Pact", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Accept Pact", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1400dp")
    fun objectivesBoardDisplaysOtherPlayersSummaryAndPlacesClosestObjectivesAtTop() {
        val strings = RiskStringBundle(isPersian = false)
        val base = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Human", 0, ready = true, host = true, avatarId = 0, isBot = false),
                LobbySeat("p2", "General Vance", 1, ready = true, host = false, avatarId = 1, isBot = true),
                LobbySeat("p3", "Marshal Aria", 2, ready = true, host = false, avatarId = 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            random = Random(707),
        )
        // Ensure p1 holds 14 territories & p2's capital, p2 has 2 claimed objectives, p3 has 1 claimed objective
        val p1Ids = RiskWorldAtlas.territories.map { it.id }.take(13).toSet() + "brazil"
        val customTerrs = RiskWorldAtlas.territories.associate { def ->
            when {
                def.id in p1Ids -> def.id to RiskTerritoryState(def.id, "p1", 2)
                def.id == "japan" -> def.id to RiskTerritoryState(def.id, "p3", 2)
                else -> def.id to RiskTerritoryState(def.id, "p2", 2)
            }
        }
        val objectives = listOf(
            RiskObjectiveCard("obj_low", RiskObjectiveTier.MAJOR.name, RiskObjectiveType.CONQUER_10_TERRITORIES_IN_TURN.name, RiskRewardType.BONUS_ATTACK_DIE.name),
            RiskObjectiveCard("obj_claimed_p2_a", RiskObjectiveTier.MINOR.name, RiskObjectiveType.CONTROL_NORTH_AMERICA.name, RiskRewardType.MINOR_AIRFIELD.name, claimedByPlayerId = "p2", claimedTurn = 1),
            RiskObjectiveCard("obj_high", RiskObjectiveTier.MAJOR.name, RiskObjectiveType.CONTROL_18_TERRITORIES.name, RiskRewardType.EXTRA_TWO_TROOPS.name),
            RiskObjectiveCard("obj_ready", RiskObjectiveTier.MINOR.name, RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL.name, RiskRewardType.STARTING_MANEUVER.name),
            RiskObjectiveCard("obj_claimed_p2_b", RiskObjectiveTier.MINOR.name, RiskObjectiveType.CONTROL_EUROPE.name, RiskRewardType.GUARANTEED_CARD.name, claimedByPlayerId = "p2", claimedTurn = 2),
            RiskObjectiveCard("obj_claimed_p3", RiskObjectiveTier.MINOR.name, RiskObjectiveType.CONTROL_8_CITIES.name, RiskRewardType.ADDITIONAL_MANEUVER.name, claimedByPlayerId = "p3", claimedTurn = 2),
        )
        val state = base.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            capitals = mapOf("p1" to "alaska", "p2" to "brazil", "p3" to "japan"),
            territories = customTerrs,
            objectives = objectives,
            players = listOf(
                base.players[0].copy(reinforcementsRemaining = 0),
                base.players[1].copy(reinforcementsRemaining = 0, claimedObjectiveIds = listOf("obj_claimed_p2_a", "obj_claimed_p2_b")),
                base.players[2].copy(reinforcementsRemaining = 0, claimedObjectiveIds = listOf("obj_claimed_p3")),
            ),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                RiskObjectivesBoardSheet(
                    state = state,
                    viewingPlayer = state.players[0],
                    canLocalAct = true,
                    strings = strings,
                    onClaimObjective = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        // 1. Rivals summary shows at top with p2 (2/3) and p3 (1/3)
        composeTestRule.onNodeWithTag("risk_objectives_players_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_objectives_summary_player_p2")
            .assertIsDisplayed()
            .assertTextContains("2/3", substring = true)
        composeTestRule.onNodeWithTag("risk_objectives_summary_player_p3")
            .assertIsDisplayed()
            .assertTextContains("1/3", substring = true)

        // 2. Vertical ordering: ready objective (1/1) < high progress (14/18) < low progress (0/10) < claimed (at bottom)
        val summaryBounds = composeTestRule.onNodeWithTag("risk_objectives_players_summary").getBoundsInRoot()
        val readyBounds = composeTestRule.onNodeWithTag("risk_objective_card_obj_ready").getBoundsInRoot()
        val highBounds = composeTestRule.onNodeWithTag("risk_objective_card_obj_high").getBoundsInRoot()
        val lowBounds = composeTestRule.onNodeWithTag("risk_objective_card_obj_low").getBoundsInRoot()
        val claimedBounds = composeTestRule.onNodeWithTag("risk_objective_card_obj_claimed_p2_b").getBoundsInRoot()

        assertTrue("Summary must appear above objective cards", summaryBounds.bottom < readyBounds.top)
        assertTrue("Ready objective must appear above 14/18", readyBounds.top < highBounds.top)
        assertTrue("14/18 objective must appear above 0/10", highBounds.top < lowBounds.top)
        assertTrue("Unclaimed 0/10 objective must appear above claimed objectives", lowBounds.top < claimedBounds.top)
    }

    @Test
    fun battleAnimationOverlayShowsAllEightRollingDiceAndBonusBadgesWithoutClipping() {
        val strings = RiskStringBundle(isPersian = false)
        val fullEvent = RiskBattleAnimationEvent(
            eventId = "full_4v4_1",
            report = RiskBattleReport(
                attackerId = "p1",
                defenderId = "p2",
                fromTerritoryId = "alaska",
                toTerritoryId = "kamchatka",
                attackerDice = listOf(7, 5, 3),
                defenderDice = listOf(7, 4),
                attackerLosses = 1,
                defenderLosses = 1,
                conquered = false,
                wasBlitz = false,
                roundsFought = 1,
                attackerModifiers = listOf("BONUS_ATK_DIE", "CMD_AIRFIELD_PLUS_1"),
                defenderModifiers = listOf("CAPITAL_3D", "BONUS_DEF_DIE", "AIRFIELD_PLUS_1"),
                attackerRolledDice = listOf(6, 5, 3, 1),
                defenderRolledDice = listOf(6, 4, 3, 2),
                attackerKeptCount = 3,
                defenderKeptCount = 2,
                attackerBonusApplied = 1,
                defenderBonusApplied = 1,
            ),
            attackerName = "Commander A",
            attackerColorIndex = 0,
            defenderName = "Commander B",
            defenderColorIndex = 1,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 360.dp, height = 380.dp)) {
                    RiskBattleAnimationOverlay(
                        event = fullEvent,
                        strings = strings,
                        autoDismissEnabled = false,
                        onDismiss = {},
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        val overlay = composeTestRule.onNodeWithTag("risk_battle_animation_overlay")
        overlay.assertIsDisplayed()
        val overlayBounds = overlay.getBoundsInRoot()

        val atkBounds = (0..3).map { i ->
            val node = composeTestRule.onNodeWithTag("risk_3d_atk_die_$i", useUnmergedTree = true)
            node.assertIsDisplayed()
            node.getBoundsInRoot()
        }
        val defBounds = (0..3).map { i ->
            val node = composeTestRule.onNodeWithTag("risk_3d_def_die_$i", useUnmergedTree = true)
            node.assertIsDisplayed()
            node.getBoundsInRoot()
        }

        atkBounds.forEach { b ->
            assertTrue("Attacker die clipped left: $b vs $overlayBounds", b.left >= overlayBounds.left)
            assertTrue("Attacker die clipped right: $b vs $overlayBounds", b.right <= overlayBounds.right)
        }
        defBounds.forEach { b ->
            assertTrue("Defender die clipped left: $b vs $overlayBounds", b.left >= overlayBounds.left)
            assertTrue("Defender die clipped right: $b vs $overlayBounds", b.right <= overlayBounds.right)
        }
        for (i in 0 until 3) {
            assertTrue("Attacker dice overlapped between $i and ${i + 1}", atkBounds[i].right <= atkBounds[i + 1].left)
            assertTrue("Defender dice overlapped between $i and ${i + 1}", defBounds[i].right <= defBounds[i + 1].left)
        }
        assertTrue("Attacker & Defender dice overlapped across VS divider", atkBounds.last().right < defBounds.first().left)

        composeTestRule.onNodeWithTag("risk_3d_atk_plus_one", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_3d_def_plus_one", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_3d_atk_keep_summary", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextContains("4", substring = true)
        composeTestRule.onNodeWithTag("risk_3d_def_keep_summary", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextContains("4", substring = true)
    }

    @Test
    fun diceRollerPreviewDisplaysBonusAttackCapitalDefenseAndAirfieldModifiersCleanly() {
        val strings = RiskStringBundle(isPersian = false)
        val report4v4 = RiskBattleReport(
            attackerId = "p1",
            defenderId = "p2",
            fromTerritoryId = "alaska",
            toTerritoryId = "kamchatka",
            attackerDice = listOf(7, 5, 3),
            defenderDice = listOf(7, 4),
            attackerLosses = 1,
            defenderLosses = 1,
            conquered = false,
            attackerRolledDice = listOf(6, 5, 3, 1),
            defenderRolledDice = listOf(6, 4, 3, 2),
            attackerKeptCount = 3,
            defenderKeptCount = 2,
            attackerBonusApplied = 1,
            defenderBonusApplied = 1,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 280.dp, height = 560.dp)) {
                    RiskDiceRollerPanel(
                        originArmies = 12,
                        targetArmies = 6,
                        selectedAttackDice = 3,
                        lastBattleReport = report4v4,
                        strings = strings,
                        onSelectAttackDice = {},
                        onRollDigital = {},
                        onQuickBlitz = {},
                        isRevisedMode = true,
                        attackerBonusDie = true,
                        attackerAirfieldPlusOne = true,
                        defenderCapitalExtraDie = true,
                        defenderBonusDie = true,
                        defenderAirfieldPlusOne = true,
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        val panel = composeTestRule.onNodeWithTag("risk_dice_roller_panel")
        panel.assertIsDisplayed()
        val panelBounds = panel.getBoundsInRoot()

        composeTestRule.onNodeWithTag("risk_roll_volley_btn")
            .assertIsDisplayed()
            .assertTextContains("3+1", substring = true)

        val preview = composeTestRule.onNodeWithTag("risk_combat_dice_preview")
        preview.assertIsDisplayed()
        val previewBounds = preview.getBoundsInRoot()
        assertTrue("Preview strip clipped horizontally: $previewBounds vs $panelBounds", previewBounds.left >= panelBounds.left && previewBounds.right <= panelBounds.right)

        listOf(
            "risk_preview_atk_die_0",
            "risk_preview_atk_die_1",
            "risk_preview_atk_die_2",
            "risk_preview_atk_bonus_die",
            "risk_preview_atk_plus_one",
            "risk_preview_def_die_0",
            "risk_preview_def_die_1",
            "risk_preview_def_capital_die",
            "risk_preview_def_bonus_die",
            "risk_preview_def_plus_one",
            "risk_last_battle_banner",
        ).forEach { tag ->
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val b = node.getBoundsInRoot()
            assertTrue("Tag $tag overflowed panel bounds: $b vs $panelBounds", b.left >= panelBounds.left && b.right <= panelBounds.right)
        }
    }
}


