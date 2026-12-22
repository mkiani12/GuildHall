package com.example.games.powergrid

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.powergrid.engine.PowerGridBotAi
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.engine.PowerGridSmartBotEngine
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridSeatConfig
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.components.PowerGridGermanyBoardCanvas
import com.example.games.powergrid.ui.screens.PowerGridMatchScreen
import com.example.games.powergrid.ui.screens.PowerGridSettingsSheetContent
import com.example.games.powergrid.ui.screens.PowerGridSetupScreen
import com.example.games.powergrid.ui.screens.PowerGridTutorialScreen
import com.example.games.powergrid.ui.theme.PowerGridTokens
import com.example.games.powergrid.viewmodel.PowerGridSessionViewModel
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders Power Grid screens at the shared emulator resolution with Robolectric NATIVE graphics
 * for visual review (screens are written to app/build/screenshots/powergrid_*.png).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h533dp-hdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PowerGridScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun saveBitmap(bitmap: Bitmap, name: String) {
        val dir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val file = File(dir, "$name.png")
        FileOutputStream(file).use { it.write(bitmap.compressToBytes()) }
        println("POWERGRID_SCREENSHOT[$name]=${file.absolutePath} ${bitmap.width}x${bitmap.height}")
        bitmap.recycle()
    }

    private fun captureActivity(name: String) {
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        saveBitmap(bitmap, name)
    }

    private fun Bitmap.compressToBytes(): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun botState(
        map: PowerGridMap = PowerGridMap.GERMANY,
        modules: Set<PowerGridModule> = PowerGridModule.entries.toSet(),
        targetPhase: PowerGridPhase = PowerGridPhase.AUCTION,
        minRound: Int = 1,
    ): PowerGridMatchState {
        val seats = listOf(
            PowerGridSeatConfig("pg_0", "Ada", 0, isBot = true),
            PowerGridSeatConfig("pg_1", "Bram", 1, isBot = true),
            PowerGridSeatConfig("pg_2", "Cora", 2, isBot = true),
        )
        var state = PowerGridEngine.createMatch(
            matchId = "screenshot_${map.id}_${targetPhase.name}",
            seed = 4242L,
            map = map,
            modules = modules,
            seats = seats,
            fabledCardId = "copper_boom",
        )
        var steps = 0
        while (steps < 1500 && state.phase != PowerGridPhase.GAME_OVER) {
            if (state.phase == targetPhase && state.round >= minRound) break
            val action = PowerGridSmartBotEngine.chooseAction(state) ?: break
            val result = PowerGridEngine.applyAction(state, action)
            if (!result.ok) break
            state = result.state
            steps++
        }
        return state.copy(players = state.players.map { it.copy(isBot = false) })
    }

    @Test
    fun lobbySettingsAndTutorialScreens() {
        val viewModel = PowerGridSessionViewModel(ApplicationProvider.getApplicationContext())
        var dark by mutableStateOf(false)
        var screen by mutableStateOf(0)
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = dark) {
                when (screen) {
                    0 -> PowerGridSetupScreen(
                        uiState = state,
                        onSelectMapPack = viewModel::selectMapPack,
                        onSelectMap = viewModel::selectMap,
                        onToggleModule = viewModel::toggleModule,
                        onSelectAllModules = viewModel::selectAllModules,
                        onClearModules = viewModel::clearModules,
                        onSetFabledCardId = viewModel::setFabledCardId,
                        onSetPlayerCount = viewModel::setPlayerCount,
                        onUpdateSeatName = viewModel::updateSeatName,
                        onToggleSeatBot = viewModel::toggleSeatBot,
                        onCycleSeatBotDifficulty = viewModel::cycleSeatBotDifficulty,
                        onSetSeatBotLevel = viewModel::setSeatBotLevel,
                        onStartMatch = {},
                        onOpenTutorial = {},
                        onBack = {},
                    )
                    1 -> PowerGridTutorialScreen(onBack = {}, onStartSetup = {})
                    else -> Surface(modifier = Modifier.fillMaxSize(), color = PowerGridTokens.uiBackground) {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        ) {
                            PowerGridSettingsSheetContent(
                                uiState = state,
                                strings = PowerGridStrings(false),
                                isNearby = true,
                                onSelectMapPack = viewModel::selectMapPack,
                                onSelectMap = viewModel::selectMap,
                                onToggleModule = viewModel::toggleModule,
                                onSelectAllModules = viewModel::selectAllModules,
                                onClearModules = viewModel::clearModules,
                                onSetFabledCardId = viewModel::setFabledCardId,
                                onSetSeatBotLevel = viewModel::setSeatBotLevel,
                                onSetVoiceEnabled = viewModel::setNearbyVoiceChatEnabled,
                            )
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        captureActivity("powergrid_setup_light")
        composeTestRule.runOnIdle { dark = false; screen = 1 }
        composeTestRule.waitForIdle()
        captureActivity("powergrid_tutorial")
        composeTestRule.runOnIdle { dark = true; screen = 2 }
        composeTestRule.waitForIdle()
        captureActivity("powergrid_settings_content_dark")
    }

    @Test
    fun matchAuctionFuelAndWholeMap() {
        val viewModel = PowerGridSessionViewModel(ApplicationProvider.getApplicationContext())
        val auctionState = botState(targetPhase = PowerGridPhase.AUCTION, minRound = 1)
        val fuelState = botState(targetPhase = PowerGridPhase.BUY_RESOURCES, minRound = 2)
        viewModel.debugLoadState(auctionState)
        var dark by mutableStateOf(false)
        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = dark) {
                PowerGridMatchScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()
        captureActivity("powergrid_match_auction_light")
        composeTestRule.runOnIdle { dark = true }
        viewModel.debugLoadState(fuelState)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_open_fuel_btn").performScrollTo()
        composeTestRule.waitForIdle()
        captureActivity("powergrid_match_fuel_dark_controls")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w480dp-h640dp-mdpi")
    fun wholeMapGermany() {
        val state = botState(targetPhase = PowerGridPhase.BUILD_NETWORK, minRound = 2)
        val viewModel = PowerGridSessionViewModel(ApplicationProvider.getApplicationContext())
        viewModel.debugLoadState(state)
        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = PowerGridTokens.uiBackground) {
                    PowerGridGermanyBoardCanvas(
                        state = uiState.matchState!!,
                        strings = PowerGridStrings(false),
                        viewerPlayerId = uiState.localPlayerId,
                        animationsEnabled = false,
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        captureActivity("powergrid_whole_map_germany")
        composeTestRule.onNodeWithTag("powergrid_board_zoom_in").performClick()
        composeTestRule.waitForIdle()
        captureActivity("powergrid_whole_map_germany_zoomed")
        composeTestRule.onNodeWithTag("powergrid_board_zoom_in").performClick()
        composeTestRule.waitForIdle()
        captureActivity("powergrid_whole_map_germany_zoomed_detail")
    }

    @Test
    fun matchBuildAndBureaucracy() {
        val viewModel = PowerGridSessionViewModel(ApplicationProvider.getApplicationContext())
        val buildState = botState(targetPhase = PowerGridPhase.BUILD_NETWORK, minRound = 2)
        val activeId = PowerGridBotAi.currentActorId(buildState)!!
        val activePlayer = buildState.playerById(activeId)!!
        val option = PowerGridNetwork.legalBuildOptions(buildState, activePlayer).minByOrNull { it.cost }!!
        val showcaseBuildState = if (activePlayer.money < option.cost) {
            buildState.copy(players = buildState.players.map { if (it.id == activeId) it.copy(money = option.cost + 40) else it })
        } else {
            buildState
        }
        val bureaucracyState = botState(targetPhase = PowerGridPhase.BUREAUCRACY, minRound = 2)
        viewModel.debugLoadState(showcaseBuildState)
        var dark by mutableStateOf(false)
        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = dark) {
                PowerGridMatchScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_city_option_${option.cityId}")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_build_city_btn").performScrollTo()
        composeTestRule.waitForIdle()
        captureActivity("powergrid_match_build_inspector_light")
        composeTestRule.onNodeWithTag("powergrid_board_canvas").performScrollTo()
        composeTestRule.waitForIdle()
        captureActivity("powergrid_match_build_preview_light")
        composeTestRule.runOnIdle { dark = true }
        viewModel.debugLoadState(bureaucracyState)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_collect_payout_btn").performScrollTo()
        composeTestRule.waitForIdle()
        captureActivity("powergrid_match_bureaucracy_dark_controls")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h400dp-land-hdpi")
    fun matchLandscapeBuild() {
        val buildState = botState(targetPhase = PowerGridPhase.BUILD_NETWORK, minRound = 2)
        val viewModel = PowerGridSessionViewModel(ApplicationProvider.getApplicationContext())
        viewModel.debugLoadState(buildState)
        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = true) {
                PowerGridMatchScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()
        captureActivity("powergrid_match_landscape_build")
    }
}
