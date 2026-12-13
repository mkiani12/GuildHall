package com.example.games.deadofwinter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowAbilityDicePickerDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The UI half of James Meyers: the picker must allow selecting several dice, show how many
 * are selected, and refuse to confirm an empty selection.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowAbilityDicePickerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun severalDiceCanBeSelectedAndConfirmedTogether() {
        var selected by mutableStateOf(listOf(0))
        var confirmed = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowAbilityDicePickerDialog(
                    survivorName = "James Meyers",
                    dice = listOf(1, 2, 6),
                    selectedIndices = selected,
                    strings = DowStrings(isPersian = false),
                    onToggleDie = { index ->
                        selected = if (index in selected) selected - index else selected + index
                    },
                    onConfirm = { confirmed = true },
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_ability_dice_picker").assertIsDisplayed()
        (0..2).forEach { index ->
            composeTestRule.onNodeWithTag("dow_ability_die_$index").assertExists()
        }
        composeTestRule.onNodeWithText("1 of 3 dice selected").assertExists()

        // Add a second and a third die; selection is not limited to one.
        composeTestRule.onNodeWithTag("dow_ability_die_1").performClick()
        composeTestRule.onNodeWithTag("dow_ability_die_2").performClick()
        composeTestRule.onNodeWithText("3 of 3 dice selected").assertExists()
        composeTestRule.onNodeWithTag("dow_ability_dice_confirm")
            .assertIsEnabled()
            .performClick()
        assertTrue(confirmed)
    }

    @Test
    fun togglingBackToZeroDisablesConfirmAndCancelDismisses() {
        var selected by mutableStateOf(emptyList<Int>())
        var dismissed = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowAbilityDicePickerDialog(
                    survivorName = "James Meyers",
                    dice = listOf(1, 2),
                    selectedIndices = selected,
                    strings = DowStrings(isPersian = false),
                    onToggleDie = { index -> selected = selected + index },
                    onConfirm = {},
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_ability_dice_confirm").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("dow_ability_die_0").performClick()
        composeTestRule.onNodeWithTag("dow_ability_dice_confirm").assertIsEnabled()
        assertEquals(listOf(0), selected)

        composeTestRule.onNodeWithTag("dow_ability_dice_cancel").performClick()
        assertTrue(dismissed)
    }
}
