package com.example.games.deadofwinter

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowItemInfoDialog
import com.example.games.deadofwinter.ui.components.DowSurvivorDetailSheet
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Equipped gear leaves the hand, so its printed function must stay readable from the survivor.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowEquippedGearInfoTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun stateWithGear(): Pair<DowGameState, String> {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 7171L, crossroadsEnabled = false),
            sessionId = "dow_equipped_gear_info",
        )
        val p1 = base.players.first()
        val knife = DowContent.items.first { it.name == "Hunting Knife" }.id
        val survivor = p1.survivors.first().copy(equippedItemIds = listOf(knife))
        val state = base.copy(
            players = listOf(p1.copy(survivors = listOf(survivor) + p1.survivors.drop(1))) + base.players.drop(1),
        )
        return state to survivor.instanceId
    }

    @Test
    fun `tapping an equipped chip in the survivor dossier expands its function`() {
        val (state, survivorId) = stateWithGear()
        val knife = DowContent.items.first { it.name == "Hunting Knife" }
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowSurvivorDetailSheet(
                    state = state,
                    survivorId = survivorId,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(
            "dow_equipped_item_${survivorId}_${knife.id}",
            useUnmergedTree = true,
        ).assertExists().performClick()
        composeTestRule.onNodeWithTag(
            "dow_equipped_item_info_$survivorId",
            useUnmergedTree = true,
        ).assertExists()
        composeTestRule.onNodeWithText(knife.text, substring = true).assertExists()
    }

    @Test
    fun `read-only item dossier prints effect symbols and bonuses`() {
        val knife = DowContent.items.first { it.name == "Hunting Knife" }
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowItemInfoDialog(
                    item = knife,
                    strings = DowStrings(isPersian = false),
                    holderName = "Aria",
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_item_info_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText(knife.name, substring = true).assertExists()
        composeTestRule.onNodeWithText(knife.text, substring = true).assertExists()
        composeTestRule.onNodeWithTag("dow_item_info_bonuses", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("equipped by Aria", substring = true).assertExists()
    }
}
