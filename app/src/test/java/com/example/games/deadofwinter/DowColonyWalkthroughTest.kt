package com.example.games.deadofwinter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.engine.DowColonyPhaseSequence
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowColonyPhaseSequenceOverlay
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

    @Test
    fun storyboardStepsAdvanceAndSkipExits() {
        compose.mainClock.autoAdvance = false
        var dismissed = false
        compose.setContent {
            var sequence by remember {
                mutableStateOf<DowColonyPhaseSequence?>(
                    DowColonyPhaseSequence(id = 1L, report = DowColonyReport(foodPaid = 3)),
                )
            }
            GuildHallTheme(darkTheme = true) {
                val active = sequence
                if (active != null) {
                    DowColonyPhaseSequenceOverlay(
                        sequence = active,
                        strings = DowStrings(false),
                        onNextStep = {
                            val next = active.advanceOrNull()
                            sequence = next
                            if (next == null) dismissed = true
                        },
                        onSkipAll = {
                            sequence = null
                            dismissed = true
                        },
                        onSwitchToCompactSummary = {
                            sequence = null
                            dismissed = true
                        },
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(100L)
        compose.onNodeWithText("1. Pay Food").assertExists()
        compose.onNodeWithTag("dow_colony_step_next_button").performClick()
        compose.mainClock.advanceTimeBy(300L)
        compose.onNodeWithText("2. Check Waste Pile").assertExists()
        assertFalse(dismissed)
        compose.onNodeWithTag("dow_colony_step_skip_button").performClick()
        compose.mainClock.advanceTimeBy(100L)
        assertTrue(dismissed)
    }

    @Test
    fun collapseEndsAtLastResolvedStep() {
        compose.mainClock.autoAdvance = false
        var dismissed = false
        compose.setContent {
            var sequence by remember {
                mutableStateOf<DowColonyPhaseSequence?>(
                    DowColonyPhaseSequence(
                        id = 2L,
                        report = DowColonyReport(completedSteps = 1, starved = true),
                    ),
                )
            }
            GuildHallTheme(darkTheme = true) {
                val active = sequence
                if (active != null) {
                    DowColonyPhaseSequenceOverlay(
                        sequence = active,
                        strings = DowStrings(false),
                        onNextStep = {
                            val next = active.advanceOrNull()
                            sequence = next
                            if (next == null) dismissed = true
                        },
                        onSkipAll = {
                            sequence = null
                            dismissed = true
                        },
                        onSwitchToCompactSummary = {},
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(100L)
        compose.onNodeWithText("1 / 1").assertExists()
        compose.onNodeWithText("Continue").assertExists()
        compose.onNodeWithTag("dow_colony_step_next_button").performClick()
        compose.mainClock.advanceTimeBy(100L)
        assertTrue(dismissed)
    }
}
