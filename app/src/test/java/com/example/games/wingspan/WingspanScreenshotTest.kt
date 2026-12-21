package com.example.games.wingspan

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.wingspan.debug.WingspanDebug
import com.example.games.wingspan.debug.WingspanDebugScenarios
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.components.WingspanCenterBoard
import com.example.games.wingspan.ui.components.WingspanDrawCardsDialog
import com.example.games.wingspan.ui.components.WingspanGainFoodDialog
import com.example.games.wingspan.ui.components.WingspanLayEggsDialog
import com.example.games.wingspan.ui.components.WingspanPlayerMat
import com.example.games.wingspan.ui.screens.WingspanMatchScreen
import com.example.games.wingspan.ui.screens.WingspanSetupScreen
import com.example.games.wingspan.ui.theme.WingspanTokens
import com.example.games.wingspan.viewmodel.WingspanSessionViewModel
import java.io.File
import java.io.FileOutputStream
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders Wingspan screens at the 480x800 emulator resolution with Robolectric NATIVE graphics
 * for visual UI/UX review (screens are written to app/build/screenshots/wingspan_*.png).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h533dp-hdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WingspanScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        WingspanDebug.resetForTests()
        WingspanDebugScenarios.resetCacheForTests()
    }

    private fun capture(name: String): Bitmap {
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val file = File(dir, "$name.png")
        FileOutputStream(file).use { it.write(bitmap.compressToBytes()) }
        println("WINGSPAN_SCREENSHOT[$name]=${file.absolutePath} ${view.width}x${view.height}")
        return bitmap
    }

    private fun Bitmap.compressToBytes(): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    @Test
    fun setupScreenLightAndDark() {
        val viewModel = WingspanSessionViewModel(ApplicationProvider.getApplicationContext())
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(isPersian = false, darkTheme = false) {
                WingspanSetupScreen(
                    uiState = state,
                    onToggleExpansion = viewModel::toggleExpansion,
                    onSelectAllExpansions = viewModel::selectAllExpansions,
                    onClearExpansions = { viewModel.setExpansions(emptySet()) },
                    onSetPlayerCount = viewModel::setPlayerCount,
                    onUpdateSeatName = viewModel::updateSeatName,
                    onToggleSeatBot = viewModel::toggleSeatBot,
                    onCycleBotDifficulty = viewModel::cycleSeatBotDifficulty,
                    onStartMatch = {},
                    onOpenTutorial = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        capture("wingspan_setup_light")
        composeTestRule.onNodeWithTag("wingspan_lobby_settings_summary").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guild_match_settings_done_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_start_btn").assertIsDisplayed()
        capture("wingspan_setup_light_bottom")
    }

    @Test
    fun matchScreenAllExpansionsTopAndScrolled() {
        val viewModel = WingspanSessionViewModel(ApplicationProvider.getApplicationContext())
        viewModel.loadDebugScenario("full_game_all_4p")
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(isPersian = false, darkTheme = false) {
                WingspanMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        capture("wingspan_match_all_top")
        composeTestRule.onNodeWithTag("wingspan_player_header").performScrollTo()
        composeTestRule.waitForIdle()
        capture("wingspan_match_all_header")
        composeTestRule.onNodeWithTag("wingspan_gain_food_action").performScrollTo()
        composeTestRule.waitForIdle()
        capture("wingspan_match_all_actions")
        composeTestRule.onNodeWithTag("wingspan_hand_card_0").performScrollTo()
        composeTestRule.waitForIdle()
        capture("wingspan_match_all_hand")
    }

    @Test
    fun matchScreenDevelopedBaseDark() {
        val viewModel = WingspanSessionViewModel(ApplicationProvider.getApplicationContext())
        viewModel.loadDebugScenario("round2_developed_base")
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(isPersian = false, darkTheme = true) {
                WingspanMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        capture("wingspan_match_dev_dark_top")
        composeTestRule.onNodeWithTag("wingspan_player_mat").performScrollTo()
        composeTestRule.waitForIdle()
        capture("wingspan_match_dev_dark_mat")
        composeTestRule.onNodeWithTag("wingspan_hand_card_0").performScrollTo()
        composeTestRule.waitForIdle()
        capture("wingspan_match_dev_dark_hand")
    }

    @Test
    fun centerBoardAndMatComponents() {
        val state = WingspanDebugScenarios.build("round4_final_showdown")!!.state
        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                ) {
                    WingspanCenterBoard(
                        state = state,
                        strings = WingspanStrings(false),
                    )
                    WingspanPlayerMat(
                        player = state.players[0],
                        state = state,
                        strings = WingspanStrings(false),
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        capture("wingspan_components_r4")
    }
}
