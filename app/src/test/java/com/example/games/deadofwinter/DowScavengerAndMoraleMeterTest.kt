package com.example.games.deadofwinter

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowCrisisContribution
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowScavengerCacheCard
import com.example.games.deadofwinter.ui.components.DowScavengerDrawModal
import com.example.games.deadofwinter.ui.components.DowTopMoraleMeter
import com.example.games.deadofwinter.ui.components.evaluateColonyMoraleMeter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowScavengerAndMoraleMeterTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createActiveTurnState(seed: Long = 101L): DowGameState {
        val state = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Elena", 0, host = true),
                LobbySeat("p2", "Marcus", 1),
                LobbySeat("p3", "Sora", 2),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = seed),
            sessionId = "dow_scavenger_test_$seed",
        )
        return state.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activePlayerIndex = 0,
            players = state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(unusedDice = listOf(2, 4, 6), dice = emptyList()) else p
            },
        )
    }

    @Test
    fun `scavenger deck spends 3 plus action die, draws 2 specialized cards, keeps or equips 1 and returns unkept to bottom`() {
        val initial = createActiveTurnState(seed = 77L)
        val initialDeckSize = initial.scavengerDeck.size
        assertEquals(DowItems.scavengerDeck(kotlin.random.Random(0L)).size, initialDeckSize)
        val p1 = initial.players.first()
        val surv = p1.livingSurvivors().first()

        // Rejects action die < 3 (index 0 has value 2, autoPick = false)
        val lowDieOutcome = DowEngine.applyAction(
            initial,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.DRAW_SCAVENGER_GEAR,
                survivorId = surv.instanceId,
                dieIndex = 0,
                autoPick = false,
            ),
        )
        assertFalse("Die value < 3 must be rejected", lowDieOutcome.accepted)

        // Spends die index 1 (value 4) and draws top 2 specialized gear cards
        val drawnOutcome = DowEngine.applyAction(
            initial,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.DRAW_SCAVENGER_GEAR,
                survivorId = surv.instanceId,
                dieIndex = 1,
                autoPick = false,
            ),
        )
        assertTrue(drawnOutcome.errorMessage ?: "Draw must succeed", drawnOutcome.accepted)
        val drawnState = drawnOutcome.state

        val pending = drawnState.pendingScavenge
        assertNotNull(pending)
        assertEquals(2, pending!!.drawnItemIds.size)
        assertEquals(4, pending.dieValueSpent)
        assertEquals(initialDeckSize - 2, drawnState.scavengerDeck.size)
        assertEquals(listOf(2, 6), drawnState.playerById(p1.id)!!.unusedDice)

        // Resolve by keeping card 0 in hand
        val keptId = pending.drawnItemIds[0]
        val returnedId = pending.drawnItemIds[1]
        val afterKeepOutcome = DowEngine.applyAction(
            drawnState,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.RESOLVE_SCAVENGER_GEAR,
                keepIndex = 0,
                equipImmediately = false,
            ),
        )
        assertTrue(afterKeepOutcome.accepted)
        val afterKeep = afterKeepOutcome.state

        assertNull(afterKeep.pendingScavenge)
        assertTrue(keptId in afterKeep.playerById(p1.id)!!.hand)
        assertEquals(initialDeckSize - 1, afterKeep.scavengerDeck.size)
        assertEquals(returnedId, afterKeep.scavengerDeck.last())

        // Draw again using remaining die 6 (autoPick = true) and equip an equippable specialized item directly
        val drawnAgainOutcome = DowEngine.applyAction(
            afterKeep,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.DRAW_SCAVENGER_GEAR,
                survivorId = surv.instanceId,
                autoPick = true,
            ),
        )
        assertTrue(drawnAgainOutcome.accepted)
        val drawnAgain = drawnAgainOutcome.state
        val secondPending = drawnAgain.pendingScavenge!!
        val equipIdx = secondPending.drawnItemIds.indexOfFirst { DowContent.itemById(it)?.equippable == true }
            .coerceAtLeast(0)
        val equipItemId = secondPending.drawnItemIds[equipIdx]
        val isEquippable = DowContent.itemById(equipItemId)?.equippable == true

        val afterEquipOutcome = DowEngine.applyAction(
            drawnAgain,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.RESOLVE_SCAVENGER_GEAR,
                keepIndex = equipIdx,
                equipImmediately = isEquippable,
            ),
        )
        assertTrue(afterEquipOutcome.accepted)
        val afterEquip = afterEquipOutcome.state

        assertNull(afterEquip.pendingScavenge)
        val updatedSurv = afterEquip.playerById(p1.id)!!.survivorById(surv.instanceId)!!
        if (isEquippable) {
            assertTrue(equipItemId in updatedSurv.equippedItemIds)
        } else {
            assertTrue(equipItemId in afterEquip.playerById(p1.id)!!.hand)
        }
    }

    @Test
    fun `evaluateColonyMoraleMeter tracks survivor wounds frostbite critical risk and crisis delta`() {
        val base = createActiveTurnState(seed = 19L)
        val crisis = base.currentCrisis()!!
        val needed = DowEngine.crisisNeeded(base)
        val matchingSymbol = crisis.preventSymbols.first()
        val matchingItem = DowContent.items.first { matchingSymbol in it.symbols }

        // 1. Healthy colony with unfulfilled crisis -> negative crisis delta
        val healthySnapshot = evaluateColonyMoraleMeter(base)
        assertTrue(healthySnapshot.allHealthy)
        assertEquals(0, healthySnapshot.criticalSurvivors)
        assertEquals(-crisis.failureMorale, healthySnapshot.projectedCrisisDelta)

        // 2. Injured + frostbitten + critical survivor + crisis held (score == needed)
        val p1 = base.players.first()
        val woundedSurv = p1.survivors.first().copy(wounds = 1, frostbite = 1) // total 2 = critical!
        val heldState = base.copy(
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(survivors = listOf(woundedSurv) + p.survivors.drop(1)) else p
            },
            crisisContributions = listOf(
                DowCrisisContribution(playerId = p1.id, itemIds = List(needed) { matchingItem.id }),
            ),
        )
        val heldSnapshot = evaluateColonyMoraleMeter(heldState)
        assertEquals(1, heldSnapshot.totalWounds)
        assertEquals(1, heldSnapshot.totalFrostbite)
        assertEquals(1, heldSnapshot.criticalSurvivors)
        assertEquals(0, heldSnapshot.projectedCrisisDelta)

        // 3. Over-contributed crisis (score >= needed + 2) -> positive bonus morale delta
        val bonusState = heldState.copy(
            crisisContributions = listOf(
                DowCrisisContribution(playerId = p1.id, itemIds = List(needed + 2) { matchingItem.id }),
            ),
        )
        val bonusSnapshot = evaluateColonyMoraleMeter(bonusState)
        assertEquals(crisis.bonusMorale, bonusSnapshot.projectedCrisisDelta)
        assertEquals(
            (bonusState.colony.morale + crisis.bonusMorale).coerceAtMost(10),
            bonusSnapshot.projectedEffectiveMorale,
        )
    }

    @Test
    fun `scavenger card modal and top morale meter render and respond interactively`() {
        val initial = createActiveTurnState(seed = 88L)
        val strings = DowStrings(isPersian = false)

        composeTestRule.setContent {
            var state by remember { mutableStateOf(initial) }
            val viewer = state.players.first()
            val selectedSurv = viewer.livingSurvivors().first()

            GuildHallTheme(isPersian = false, darkTheme = true) {
                DowTopMoraleMeter(
                    state = state,
                    strings = strings,
                    onTapCrisis = {},
                )
                DowScavengerCacheCard(
                    state = state,
                    viewer = viewer,
                    selectedSurvivor = selectedSurv,
                    isMyTurn = true,
                    selectedDieValue = 4,
                    strings = strings,
                    onDrawScavengerGear = { survId ->
                        state = DowEngine.applyAction(
                            state,
                            DowAction(
                                senderId = viewer.id,
                                actionType = DowActionTypes.DRAW_SCAVENGER_GEAR,
                                survivorId = survId,
                                autoPick = true,
                            ),
                        ).state
                    },
                )
                state.pendingScavenge?.let { pending ->
                    DowScavengerDrawModal(
                        pendingScavenge = pending,
                        state = state,
                        strings = strings,
                        onResolve = { idx, equip ->
                            state = DowEngine.applyAction(
                                state,
                                DowAction(
                                    senderId = viewer.id,
                                    actionType = DowActionTypes.RESOLVE_SCAVENGER_GEAR,
                                    keepIndex = idx,
                                    equipImmediately = equip,
                                ),
                            ).state
                        },
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("dow_hud_morale_meter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_morale_value").assertTextContains("${initial.colony.morale}/10")
        composeTestRule.onNodeWithTag("dow_hud_morale_health_cue").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_morale_crisis_cue").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_colony_scavenger_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hub_scavenge_draw_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_scavenger_draw_modal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_scavenge_keep_0").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_scavenger_draw_modal").assertDoesNotExist()
    }

    @Test
    fun `GuildInGameMenuSheet exposes standard table controls game tools and leave action`() {
        var soundToggled = false
        var rulesOpened = false
        var customToolOpened = false
        var leftTable = false

        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                GuildInGameMenuSheet(
                    gameTitle = "Dead of Winter",
                    statusLabel = "Round 2 · Morale 6",
                    modeLabel = "Pass & Play",
                    soundEnabled = true,
                    onToggleSound = { soundToggled = true },
                    onOpenRules = { rulesOpened = true },
                    onLeaveTable = { leftTable = true },
                    onDismiss = {},
                    gameActions = listOf(
                        GuildMenuActionItem(
                            id = "scavenger_tool",
                            title = "Scavenger Gear",
                            subtitle = "Specialized survival cache",
                            icon = Icons.Default.Backpack,
                            onClick = { customToolOpened = true },
                        ),
                    ),
                )
            }
        }

        composeTestRule.onNodeWithTag("guild_in_game_menu_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guild_menu_sound_btn").performClick()
        composeTestRule.onNodeWithTag("guild_menu_rules_btn").performClick()
        composeTestRule.onNodeWithTag("guild_menu_action_scavenger_tool").performClick()
        composeTestRule.onNodeWithTag("guild_menu_leave_btn").performClick()

        assertTrue(soundToggled)
        assertTrue(rulesOpened)
        assertTrue(customToolOpened)
        assertTrue(leftTable)
    }
}
