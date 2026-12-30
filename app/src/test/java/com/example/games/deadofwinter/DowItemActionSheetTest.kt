package com.example.games.deadofwinter

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowItemActionSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowItemActionSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun baseState(): com.example.games.deadofwinter.model.DowGameState {
        return DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 404L, crossroadsEnabled = false),
            sessionId = "dow_item_sheet_pass17",
        ).copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            activePlayerIndex = 0,
        )
    }

    @Test
    fun antidoteRequiresSelectingAfflictedSurvivorWithDespair() {
        val antidote = DowItems.catalog.first { it.playEffect == DowPlayEffect.REMOVE_DESPAIR }
        val base = baseState()
        val p1 = base.players.first()
        val firstSurv = p1.survivors[0].copy(despair = 0)
        val secondSurv = p1.survivors[1].copy(despair = 2)
        val stateWithOneDespair = base.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = listOf(firstSurv, secondSurv) + p.survivors.drop(2).map { it.copy(despair = 0) },
                        hand = listOf(antidote.id),
                    )
                } else {
                    p
                }
            },
        )
        val viewer = stateWithOneDespair.players.first()

        var chosenTarget: String? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowItemActionSheet(
                    item = antidote,
                    state = stateWithOneDespair,
                    viewer = viewer,
                    actingSurvivor = viewer.survivors.first(),
                    crisis = stateWithOneDespair.currentCrisis(),
                    isMyTurn = true,
                    selectedForCrisis = false,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                    onPlay = { targetId -> chosenTarget = targetId },
                    onMoveWithFuel = { _, _ -> },
                    onEquip = {},
                    onContributeToCrisis = {},
                    onToggleSelection = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_action_use").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        // Only the survivor with despair should appear as a selectable target; unaffected survivor is excluded.
        composeTestRule.onNodeWithTag("dow_item_target_${firstSurv.instanceId}").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_item_target_${secondSurv.instanceId}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(secondSurv.instanceId, chosenTarget)
    }

    @Test
    fun antidoteDisablesUseWhenNoLivingSurvivorHasDespair() {
        val antidote = DowItems.catalog.first { it.playEffect == DowPlayEffect.REMOVE_DESPAIR }
        val base = baseState()
        val p1 = base.players.first()
        val healthyState = base.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = p.survivors.map { it.copy(despair = 0) },
                        hand = listOf(antidote.id),
                    )
                } else {
                    p
                }
            },
        )
        val viewer = healthyState.players.first()

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowItemActionSheet(
                    item = antidote,
                    state = healthyState,
                    viewer = viewer,
                    actingSurvivor = viewer.survivors.first(),
                    crisis = healthyState.currentCrisis(),
                    isMyTurn = true,
                    selectedForCrisis = false,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                    onPlay = {},
                    onMoveWithFuel = { _, _ -> },
                    onEquip = {},
                    onContributeToCrisis = {},
                    onToggleSelection = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_action_use").assertIsNotEnabled()
        composeTestRule.onNodeWithText("None of your living survivors have despair.").assertIsDisplayed()
    }
}
