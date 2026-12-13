package com.example.games.deadofwinter

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.example.games.deadofwinter.ui.components.DowCardRequestDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowCardRequestDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun state(): DowGameState = DowEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p1", "Aria", 0, host = true),
            LobbySeat("p2", "Bram", 1),
        ),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(randomSeed = 6161L, crossroadsEnabled = false),
        sessionId = "dow_card_request_dialog",
    )

    private fun itemId(name: String) = DowContent.items.first { it.name == name }.id

    @Test
    fun `target chooses one card from hand or gear and gives it`() {
        val base = state()
        val target = base.players[1]
        val handCard = itemId("Painkillers")
        val gearCard = itemId("Flashlight")
        val prepared = target.copy(
            hand = listOf(handCard),
            survivors = target.survivors.mapIndexed { index, survivor ->
                if (index == 0) survivor.copy(equippedItemIds = listOf(gearCard)) else survivor
            },
        )
        var givenItemId: String? = null
        var givenFromSurvivorId: String? = "UNSET"
        var declined = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowCardRequestDialog(
                    requesterName = "Aria",
                    locationName = "Grocery Store",
                    targetPlayer = prepared,
                    strings = DowStrings(isPersian = false),
                    onGive = { id, survivorId ->
                        givenItemId = id
                        givenFromSurvivorId = survivorId
                    },
                    onDecline = { declined = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_card_request_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_request_give_$handCard").assertExists().performClick()
        composeTestRule.onNodeWithTag("dow_request_give_confirm").assertIsEnabled().performClick()
        assertEquals(handCard, givenItemId)
        assertEquals(null, givenFromSurvivorId)

        // Equipped gear is listed too; tapping it passes the owning survivor's id.
        val survivorId = prepared.survivors.first().instanceId
        composeTestRule.onNodeWithTag("dow_request_give_equipped_${survivorId}_$gearCard").assertExists().performClick()
        composeTestRule.onNodeWithText("Equipped by", substring = true).assertExists()
        composeTestRule.onNodeWithTag("dow_request_give_confirm").assertIsEnabled().performClick()
        assertEquals(gearCard, givenItemId)
        assertEquals(survivorId, givenFromSurvivorId)
        assertTrue(!declined)
    }

    @Test
    fun `same item in hand and equipped passes distinct survivor source`() {
        val base = state()
        val target = base.players[1]
        val flashlight = itemId("Flashlight")
        val survivorId = target.survivors.first().instanceId
        val prepared = target.copy(
            hand = listOf(flashlight),
            survivors = target.survivors.mapIndexed { index, survivor ->
                if (index == 0) survivor.copy(equippedItemIds = listOf(flashlight)) else survivor
            },
        )
        val picks = mutableListOf<Pair<String, String?>>()
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowCardRequestDialog(
                    requesterName = "Aria",
                    locationName = "Colony",
                    targetPlayer = prepared,
                    strings = DowStrings(isPersian = false),
                    onGive = { id, fromSurvivor -> picks += id to fromSurvivor },
                    onDecline = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_request_give_equipped_${survivorId}_$flashlight").performClick()
        composeTestRule.onNodeWithTag("dow_request_give_confirm").performClick()
        composeTestRule.onNodeWithTag("dow_request_give_$flashlight").performClick()
        composeTestRule.onNodeWithTag("dow_request_give_confirm").performClick()

        assertEquals(listOf(flashlight to survivorId, flashlight to null), picks)
    }

    @Test
    fun `nothing is selected until a card is tapped and decline stays available`() {
        val target = state().players[1].copy(hand = listOf(itemId("Canned Food")))
        var declined = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowCardRequestDialog(
                    requesterName = "Aria",
                    locationName = "Colony",
                    targetPlayer = target,
                    strings = DowStrings(isPersian = false),
                    onGive = { _, _ -> },
                    onDecline = { declined = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_request_give_confirm").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("dow_request_decline").assertIsDisplayed().performClick()
        assertTrue(declined)
    }
}
