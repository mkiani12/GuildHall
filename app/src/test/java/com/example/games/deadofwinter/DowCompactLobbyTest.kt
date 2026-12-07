package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowPassAndPlayLobbyScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Reproduces the first-open state on a narrow portrait phone, before the device player/seat
 * preferences have loaded. This is the state that crashed after entering Pass & Play.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowCompactLobbyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val application: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun narrowPortraitLobbyRendersWithEmptySeatsAndDefaults() {
        val vm = DowSessionViewModel(application)
        val state = vm.uiState.value.copy(passAndPlaySeats = emptyList())
        composeRule.setContent {
            GuildHallTheme {
                DowPassAndPlayLobbyScreen(
                    uiState = state,
                    strings = DowStrings(false),
                    viewModel = vm,
                    onBack = {},
                    onStartMatch = {},
                    onOpenArchive = {},
                )
            }
        }
        composeRule.onNodeWithText("Start the Story").fetchSemanticsNode()
        composeRule.onAllNodesWithText("STORY")[0].fetchSemanticsNode()
    }

    @Test
    fun narrowPortraitLobbyRendersWithTwoSeats() {
        val vm = DowSessionViewModel(application)
        val state = vm.uiState.value.copy(
            passAndPlaySeats = listOf(
                com.example.games.chinatown.model.LobbySeat("me", "Reza", 0, host = true),
                com.example.games.chinatown.model.LobbySeat("bot", "Winter Bot", 1, isBot = true),
            ),
        )
        composeRule.setContent {
            GuildHallTheme {
                DowPassAndPlayLobbyScreen(
                    uiState = state,
                    strings = DowStrings(false),
                    viewModel = vm,
                    onBack = {},
                    onStartMatch = {},
                    onOpenArchive = {},
                )
            }
        }
        composeRule.onNodeWithText("Reza").assertIsDisplayed()
        composeRule.onNodeWithText("Start the Story").assertIsDisplayed()
    }

    @Test
    fun tappingStartCreatesAMatchWithoutCrashing() {
        val vm = DowSessionViewModel(application)
        var navigated = false
        composeRule.setContent {
            GuildHallTheme {
                DowPassAndPlayLobbyScreen(
                    uiState = vm.uiState.value,
                    strings = DowStrings(false),
                    viewModel = vm,
                    onBack = {},
                    onStartMatch = { navigated = true },
                    onOpenArchive = {},
                )
            }
        }
        composeRule.onNodeWithText("Start the Story").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) { vm.uiState.value.gameState != null }
        assertNotNull(vm.uiState.value.gameState)
        assertTrue(navigated)
    }
}
