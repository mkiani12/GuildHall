package com.example.games.deadofwinter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowColonyWalkthrough
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DowColonyWalkthroughTest {
    @get:Rule val compose = createComposeRule()

    @Test fun eachStepNeedsAcknowledgementAndSkipExits() {
        var dismissed = false
        compose.setContent {
            var step by remember { mutableIntStateOf(0) }
            GuildHallTheme(darkTheme = true) {
                DowColonyWalkthrough(DowColonyReport(foodPaid = 3), DowStrings(false), step, { step = it }, { dismissed = true })
            }
        }
        compose.onNodeWithText("Food").assertExists()
        compose.mainClock.advanceTimeBy(10_000)
        compose.onNodeWithText("Food").assertExists()
        compose.onNodeWithTag("dow_colony_next_step").performClick()
        compose.onNodeWithText("Waste").assertExists()
        assertFalse(dismissed)
        compose.onNodeWithTag("dow_colony_skip").performClick()
        assertTrue(dismissed)
    }

    @Test fun collapseEndsAtLastResolvedStep() {
        var dismissed = false
        compose.setContent {
            GuildHallTheme(darkTheme = true) {
                DowColonyWalkthrough(DowColonyReport(completedSteps = 1, starved = true), DowStrings(false), 0, {}, { dismissed = true })
            }
        }
        compose.onNodeWithText("Continue").assertExists()
        compose.onNodeWithTag("dow_colony_next_step").performClick()
        assertTrue(dismissed)
    }
}
