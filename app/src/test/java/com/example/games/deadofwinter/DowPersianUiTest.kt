package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.ui.screens.DowPassAndPlayLobbyScreen
import com.example.games.deadofwinter.ui.screens.DowTutorialScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowPersianUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val application: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun persianLobbyUsesPersianCopyAndRtl() {
        val vm = DowSessionViewModel(application)
        val state = vm.uiState.value.copy(
            passAndPlaySeats = listOf(
                LobbySeat("me", "رضا", 0, host = true),
                LobbySeat("bot", "ربات زمستان", 1, isBot = true),
            ),
            settings = DowGameSettings(scenarioId = "home_sweet_home"),
        )
        composeRule.setContent {
            GuildHallTheme(isPersian = true) {
                DowPassAndPlayLobbyScreen(
                    uiState = state,
                    strings = DowStrings(true),
                    viewModel = vm,
                    onBack = {},
                    onStartMatch = {},
                    onOpenArchive = {},
                )
            }
        }
        composeRule.onAllNodesWithText("خانه شیرین خانه")[0].assertIsDisplayed()
        composeRule.onNodeWithText("شروع داستان").assertIsDisplayed()
        composeRule.onNodeWithText("سناریو").assertIsDisplayed()
    }

    @Test
    fun persianTutorialRenders() {
        composeRule.setContent {
            GuildHallTheme(isPersian = true) {
                DowTutorialScreen(
                    strings = DowStrings(true),
                    onFinishTutorial = {},
                    onBack = {},
                )
            }
        }
        composeRule.onAllNodesWithText("کلنی")[0].assertIsDisplayed()
        composeRule.onNodeWithText("پیش از هر چیز از روحیه محافظت کن.").performClick()
        composeRule.onNodeWithText("بعدی").assertIsDisplayed()
    }

    @Test
    fun persianMatchHudAndActionsRender() {
        val vm = DowSessionViewModel(application)
        val state = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p0", "رضا", 0, isBot = false),
                LobbySeat("p1", "ربات", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name),
                modules = listOf(DowModule.RAXXON.name),
                variants = listOf(DowVariant.BETRAYAL.name),
                scenarioId = "home_sweet_home",
            ),
            random = Random(3),
        )
        val uiState = DowUiState(
            localPlayerId = "p0",
            localDisplayName = "رضا",
            gameState = state,
            viewingPlayerId = "p0",
        )
        composeRule.setContent {
            GuildHallTheme(isPersian = true) {
                DowMatchWorkspaceScreen(
                    uiState = uiState,
                    nearbyState = com.example.core.multiplayer.nearby.NearbyConnectionUiState(),
                    strings = DowStrings(true),
                    viewModel = vm,
                    soundEnabled = true,
                    onToggleSound = {},
                    onExitToHub = {},
                )
            }
        }
        composeRule.onNodeWithText("پایان نوبت").fetchSemanticsNode()
        composeRule.onNodeWithText("حرکت").fetchSemanticsNode()
        composeRule.onAllNodesWithText("کلنی")[0].assertIsDisplayed()
    }
}
