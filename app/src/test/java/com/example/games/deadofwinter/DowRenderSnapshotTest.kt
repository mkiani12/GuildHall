package com.example.games.deadofwinter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowBoardCanvas
import com.example.games.deadofwinter.ui.components.DowItemCardFace
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.ui.screens.DowPassAndPlayLobbyScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w1600dp-h1000dp-mdpi")
class DowRenderSnapshotTest {

    private val application = ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun state() = DowEngine.createNewMatch(
        seats = (0 until 3).map { index ->
            LobbySeat("snap_p$index", if (index == 0) "Reza" else "Bot $index", index, isBot = index > 0)
        },
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(
            includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
            modules = listOf(DowModule.RAXXON.name, DowModule.BANDITS.name, DowModule.IMPROVEMENTS.name),
            variants = listOf(DowVariant.BETRAYAL.name),
            scenarioId = "home_sweet_home",
        ),
        random = Random(8),
    )

    private fun render(
        name: String,
        width: Int,
        height: Int,
        persianTheme: Boolean = false,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { GuildHallTheme(isPersian = persianTheme) { content() } }
        shadowOf(Looper.getMainLooper()).idle()
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        // The snapshot is still written for inspection, but a blank or single-color frame now
        // fails instead of silently becoming a useless artifact.
        val sampled = mutableSetOf<Int>()
        var x = 0
        while (x < width) {
            var y = 0
            while (y < height) {
                sampled.add(bitmap.getPixel(x, y))
                y += 16
            }
            x += 16
        }
        org.junit.Assert.assertTrue(
            "$name rendered only ${sampled.size} sampled colors",
            sampled.size > 8,
        )
        val dir = File("/tmp/dow_shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        controller.pause().stop().destroy()
    }

    @Test
    fun boardSnapshot() {
        val state = state()
        render("board_new", 1600, 1000) {
            DowBoardCanvas(
                state = state,
                strings = DowStrings(false),
                selectedSurvivorId = null,
                selectedLocationId = null,
                onLocationTap = {},
                onSurvivorTap = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }


    @Test
    fun matchSnapshot() {
        val state = state().copy(activePlayerIndex = 0)
        val vm = DowSessionViewModel(application)
        val firstSurvivor = state.players.firstOrNull()?.livingSurvivors()?.firstOrNull()
        val uiState = vm.uiState.value.copy(
            gameState = state,
            localPlayerId = state.players.first().id,
            viewingPlayerId = state.players.first().id,
            selectedSurvivorId = firstSurvivor?.instanceId,
            selectedLocationId = firstSurvivor?.locationId,
        )
        render("match_new", 430, 932) {
            DowMatchWorkspaceScreen(
                uiState = uiState,
                nearbyState = NearbyConnectionUiState(),
                strings = DowStrings(false),
                viewModel = vm,
                soundEnabled = true,
                onToggleSound = {},
                onExitToHub = {},
            )
        }
    }


    @Test
    fun matchLandscapeSnapshot() {
        val state = state().copy(activePlayerIndex = 0)
        val vm = DowSessionViewModel(application)
        val firstSurvivor = state.players.firstOrNull()?.livingSurvivors()?.firstOrNull()
        val uiState = vm.uiState.value.copy(
            gameState = state,
            localPlayerId = state.players.first().id,
            viewingPlayerId = state.players.first().id,
            selectedSurvivorId = firstSurvivor?.instanceId,
            selectedLocationId = firstSurvivor?.locationId,
        )
        render("match_landscape", 1280, 800) {
            DowMatchWorkspaceScreen(
                uiState = uiState,
                nearbyState = NearbyConnectionUiState(),
                strings = DowStrings(false),
                viewModel = vm,
                soundEnabled = true,
                onToggleSound = {},
                onExitToHub = {},
            )
        }
    }


    @Test
    fun matchCompactLandscapeSnapshot() {
        val state = state().copy(activePlayerIndex = 0)
        val vm = DowSessionViewModel(application)
        val firstSurvivor = state.players.firstOrNull()?.livingSurvivors()?.firstOrNull()
        val uiState = vm.uiState.value.copy(
            gameState = state,
            localPlayerId = state.players.first().id,
            viewingPlayerId = state.players.first().id,
            selectedSurvivorId = firstSurvivor?.instanceId,
            selectedLocationId = firstSurvivor?.locationId,
        )
        render("match_compact_landscape", 932, 430) {
            DowMatchWorkspaceScreen(
                uiState = uiState,
                nearbyState = NearbyConnectionUiState(),
                strings = DowStrings(false),
                viewModel = vm,
                soundEnabled = true,
                onToggleSound = {},
                onExitToHub = {},
            )
        }
    }


    @Test
    fun itemCardsSnapshot() {
        val items = DowContent.items.distinctBy { it.kind }.take(4)
        render("items_new", 430, 932) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.fillMaxSize()
                    .background(com.example.games.deadofwinter.ui.DowTokens.Table)
                    .padding(14.dp),
            ) {
                items.chunked(2).forEach { row ->
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.padding(bottom = 10.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { item ->
                            DowItemCardFace(
                                item = item,
                                strings = DowStrings(false),
                                modifier = Modifier.weight(1f).height(290.dp),
                            )
                        }
                    }
                }
            }
        }
    }


    @Test
    fun matchPersianSnapshot() {
        val state = state().copy(activePlayerIndex = 0)
        val vm = DowSessionViewModel(application)
        val firstSurvivor = state.players.firstOrNull()?.livingSurvivors()?.firstOrNull()
        val uiState = vm.uiState.value.copy(
            gameState = state,
            localPlayerId = state.players.first().id,
            viewingPlayerId = state.players.first().id,
            selectedSurvivorId = firstSurvivor?.instanceId,
            selectedLocationId = firstSurvivor?.locationId,
        )
        render("match_persian", 430, 932, persianTheme = true) {
            DowMatchWorkspaceScreen(
                uiState = uiState,
                nearbyState = NearbyConnectionUiState(),
                strings = DowStrings(true),
                viewModel = vm,
                soundEnabled = true,
                onToggleSound = {},
                onExitToHub = {},
            )
        }
    }

    @Test
    fun lobbyPersianSnapshot() {
        val vm = DowSessionViewModel(application)
        val uiState = vm.uiState.value.copy(
            passAndPlaySeats = listOf(
                LobbySeat("me", "رضا", 0, host = true),
                LobbySeat("b1", "ربات زمستان", 1, isBot = true),
                LobbySeat("b2", "ربات ساکت", 2, isBot = true),
            ),
            settings = DowGameSettings(
                includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name),
                modules = listOf(DowModule.RAXXON.name, DowModule.BANDITS.name),
                variants = listOf(DowVariant.BETRAYAL.name),
                scenarioId = "home_sweet_home",
            ),
        )
        render("lobby_persian", 430, 932, persianTheme = true) {
            DowPassAndPlayLobbyScreen(
                uiState = uiState,
                strings = DowStrings(true),
                viewModel = vm,
                onBack = {},
                onStartMatch = {},
                onOpenArchive = {},
            )
        }
    }


    @Test
    fun matchNarrowLandscapeSnapshot() {
        val state = state().copy(activePlayerIndex = 0)
        val vm = DowSessionViewModel(application)
        val firstSurvivor = state.players.firstOrNull()?.livingSurvivors()?.firstOrNull()
        val uiState = vm.uiState.value.copy(
            gameState = state,
            localPlayerId = state.players.first().id,
            viewingPlayerId = state.players.first().id,
            selectedSurvivorId = firstSurvivor?.instanceId,
            selectedLocationId = firstSurvivor?.locationId,
        )
        render("match_narrow_landscape", 800, 480) {
            DowMatchWorkspaceScreen(
                uiState = uiState,
                nearbyState = NearbyConnectionUiState(),
                strings = DowStrings(false),
                viewModel = vm,
                soundEnabled = true,
                onToggleSound = {},
                onExitToHub = {},
            )
        }
    }

    @Test
    fun lobbySnapshot() {
        val vm = DowSessionViewModel(application)
        val uiState = vm.uiState.value.copy(
            passAndPlaySeats = listOf(
                LobbySeat("me", "Reza", 0, host = true),
                LobbySeat("b1", "Winter Bot", 1, isBot = true),
                LobbySeat("b2", "Quiet Bot", 2, isBot = true),
            ),
            settings = DowGameSettings(
                includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
                modules = listOf(DowModule.RAXXON.name, DowModule.BANDITS.name, DowModule.IMPROVEMENTS.name),
                variants = listOf(DowVariant.BETRAYAL.name),
                scenarioId = "home_sweet_home",
            ),
        )
        render("lobby_new", 430, 932) {
            DowPassAndPlayLobbyScreen(
                uiState = uiState,
                strings = DowStrings(false),
                viewModel = vm,
                onBack = {},
                onStartMatch = {},
                onOpenArchive = {},
            )
        }
    }
}
