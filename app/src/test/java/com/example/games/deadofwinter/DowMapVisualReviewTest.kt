package com.example.games.deadofwinter

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowSnowboundTownMap
import com.example.games.deadofwinter.ui.components.dowCanInspectArmedWatchCard
import com.example.games.deadofwinter.ui.components.DowSnowboundMapAtlas
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h412dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DowMapVisualReviewTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun showcaseMapState() = run {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
                LobbySeat("p3", "Cora", 2),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                randomSeed = 42L,
                crossroadsEnabled = true,
                includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name),
                modules = listOf(DowModule.RAXXON.name, DowModule.BANDITS.name),
            ),
            sessionId = "dow_map_visual_review",
        )
        val fuelId = DowContent.items.first { it.playEffect == DowPlayEffect.FUEL_MOVE }.id
        val assignments = mapOf(
            0 to listOf(DowBoard.COLONY_ID, DowBoard.POLICE),
            1 to listOf(DowBoard.GROCERY, DowBoard.HOSPITAL),
            2 to listOf(DowBoard.SCHOOL, DowBoard.LIBRARY),
        )
        val players = base.players.mapIndexed { pIdx, player ->
            player.copy(
                hand = if (pIdx == 0) player.hand + fuelId + fuelId else player.hand,
                survivors = player.survivors.mapIndexed { sIdx, survivor ->
                    val loc = assignments[pIdx]?.getOrNull(sIdx) ?: survivor.locationId
                    survivor.copy(locationId = loc)
                },
            )
        }
        val locations = base.locations.mapValues { (id, loc) ->
            when (id) {
                DowBoard.POLICE -> loc.copy(zombies = 2, barricades = 1, noise = 1)
                DowBoard.HOSPITAL -> loc.copy(zombies = 3, barricades = 0, noise = 0)
                DowBoard.GROCERY -> loc.copy(zombies = 1, barricades = 1, noise = 2)
                DowBoard.SCHOOL -> loc.copy(zombies = 0, barricades = 0, noise = 0)
                DowBoard.RAXXON -> loc.copy(zombies = 1, specialZombies = 1, noise = 1)
                DowBoard.BANDIT_HIDEOUT -> loc.copy(bandits = 1, zombies = 1)
                else -> loc
            }
        }
        base.copy(
            activePlayerIndex = 0,
            players = players,
            locations = locations,
        )
    }

    @Test
    fun captureShowcaseMap() {
        val state = showcaseMapState()
        val viewer = state.players.first()
        val selected = viewer.livingSurvivors().first { it.locationId == DowBoard.COLONY_ID }
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowSnowboundTownMap(
                    state = state,
                    viewer = viewer,
                    selectedSurvivor = selected,
                    selectedDieValue = 5,
                    isMyTurn = true,
                    animationsEnabled = false,
                    actionFocus = null,
                    colonyPhaseSequence = null,
                    highlightedLocationIds = emptySet(),
                    focusedLocationId = null,
                    focusedGateIndex = null,
                    boardFxEvent = null,
                    strings = DowStrings(isPersian = false),
                    onTapLocation = {},
                    onTapColonyGate = {},
                    onDismissFocus = {},
                    onSelectSurvivor = {},
                    onMoveHere = { _, _ -> },
                    onSearchHere = {},
                    onAttackZombie = {},
                    onBarricade = {},
                    onCleanWaste = {},
                    onContainRaxxon = {},
                    onInspectLocation = {},
                    onBoardFxFinished = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(350)
        composeTestRule.waitForIdle()
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "dow_map_circle_review.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("DOW_MAP_REVIEW screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
    }

    @Test
    fun armedCrossroadsCriteriaBelongToWaitingPlayersOnly() {
        val state = showcaseMapState()
        val active = state.activePlayer()!!
        val waiting = state.players.first { it.id != active.id }
        val bot = waiting.copy(isBot = true)

        assertFalse(
            "Active player must not inspect the armed trigger criteria",
            dowCanInspectArmedWatchCard(active, active.id),
        )
        assertTrue(
            "Waitlisted human player can inspect while it is not their turn",
            dowCanInspectArmedWatchCard(waiting, active.id),
        )
        assertFalse(
            "Bots never get the watch-card readout",
            dowCanInspectArmedWatchCard(bot, active.id),
        )
    }

    private fun mountMap(
        state: com.example.games.deadofwinter.model.DowGameState,
        viewer: com.example.games.deadofwinter.model.DowPlayerState,
        selected: com.example.games.deadofwinter.model.DowSurvivorState,
        strings: DowStrings = DowStrings(isPersian = false),
        focusedLocationId: String? = null,
    ) {
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowSnowboundTownMap(
                    state = state,
                    viewer = viewer,
                    selectedSurvivor = selected,
                    selectedDieValue = 5,
                    isMyTurn = true,
                    animationsEnabled = false,
                    actionFocus = null,
                    colonyPhaseSequence = null,
                    highlightedLocationIds = emptySet(),
                    focusedLocationId = focusedLocationId,
                    focusedGateIndex = null,
                    boardFxEvent = null,
                    strings = strings,
                    onTapLocation = {},
                    onTapColonyGate = {},
                    onDismissFocus = {},
                    onSelectSurvivor = {},
                    onMoveHere = { _, _ -> },
                    onSearchHere = {},
                    onAttackZombie = {},
                    onBarricade = {},
                    onCleanWaste = {},
                    onContainRaxxon = {},
                    onInspectLocation = {},
                    onBoardFxFinished = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(350)
        composeTestRule.waitForIdle()
    }

    private fun capture(name: String) {
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("DOW_REVIEW[$name] screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
    }

    @Test
    fun capturePersianMapAndFocusedQuickActions() {
        val state = showcaseMapState()
        val viewer = state.players.first()
        val selected = viewer.livingSurvivors().first { it.locationId == DowBoard.COLONY_ID }
        mountMap(
            state = state,
            viewer = viewer,
            selected = selected,
            strings = DowStrings(isPersian = true),
            focusedLocationId = DowBoard.POLICE,
        )
        capture("dow_map_persian_quick_actions_review")
    }

    @Test
    fun captureFullWorkspaceMap() {
        val state = showcaseMapState()
        val viewer = state.players.first()
        val selected = viewer.livingSurvivors().first { it.locationId == DowBoard.COLONY_ID }
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = DowSessionViewModel(app)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = viewer.id,
                        viewingPlayerId = viewer.id,
                        gameState = state,
                        selectedSurvivorId = selected.instanceId,
                    ),
                    nearbyState = NearbyConnectionUiState(),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    activeOnlineHostUid = null,
                    currentOnlineUid = null,
                    soundEnabled = true,
                    onToggleSound = {},
                    roomChatState = RoomChatUiState(),
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onExitToHub = {},
                    onTerminateMatchAsHost = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(350)
        composeTestRule.waitForIdle()
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "dow_workspace_map_review.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("DOW_WORKSPACE_REVIEW screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
    }

    @Test
    fun quickActionFuelSafeShowsRemainingFuelCardsAndFullLocationName() {
        val state = showcaseMapState()
        val viewer = state.players.first()
        val selected = viewer.livingSurvivors().first { it.locationId == DowBoard.COLONY_ID }
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowSnowboundTownMap(
                    state = state,
                    viewer = viewer,
                    selectedSurvivor = selected,
                    selectedDieValue = 5,
                    isMyTurn = true,
                    animationsEnabled = false,
                    actionFocus = null,
                    colonyPhaseSequence = null,
                    highlightedLocationIds = emptySet(),
                    focusedLocationId = DowBoard.POLICE,
                    focusedGateIndex = null,
                    boardFxEvent = null,
                    strings = DowStrings(isPersian = false),
                    onTapLocation = {},
                    onTapColonyGate = {},
                    onDismissFocus = {},
                    onSelectSurvivor = {},
                    onMoveHere = { _, _ -> },
                    onSearchHere = {},
                    onAttackZombie = {},
                    onBarricade = {},
                    onCleanWaste = {},
                    onContainRaxxon = {},
                    onInspectLocation = {},
                    onBoardFxFinished = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_map_quick_fuel_move_btn")
            .assertIsDisplayed()
            .assertTextContains("Fuel Safe (2)")
        composeTestRule.onNodeWithTag("dow_map_node_title_${DowBoard.BANDIT_HIDEOUT}", useUnmergedTree = true)
            .assertExists()
            .assertTextContains("Bandits' Hideout")
    }

    @Test
    fun fuelSafeMoveCountReflectsCardsInViewerHand() {
        val state = showcaseMapState()
        val viewer = state.players.first()
        val selected = viewer.livingSurvivors().first { it.locationId == DowBoard.COLONY_ID }
        val vision = DowSnowboundMapAtlas.evaluateVision(
            state = state,
            viewer = viewer,
            selectedSurvivor = selected,
            isMyTurn = true,
        )
        assertEquals(2, vision.fuelSafeMoveCount)
        assertTrue(vision.locationVisions.getValue(DowBoard.POLICE).hasFuelSafeMove)
    }
}
