package com.example.games.risk

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationMapDock
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.viewmodel.RoomChatUiState
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.ui.screens.RiskMatchWorkspaceScreen
import com.example.games.risk.viewmodel.RiskUiState
import kotlin.random.Random
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Checks the redesigned Risk color-draft dock on a phone landscape viewport and records a
 * rendered screenshot for visual review.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w850dp-h392dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RiskPreparationDraftScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun draftState(): com.example.core.preparation.GamePreparationState {
        val seats = listOf(
            LobbySeat("p1", "Commander", 0, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "General Vance", 1, avatarId = 1, isBot = true),
            LobbySeat("p3", "Marshal Aria", 2, avatarId = 2, isBot = true),
            LobbySeat("p4", "General Nova", 3, avatarId = 3, isBot = true),
            LobbySeat("p5", "Colonel Raine", 4, avatarId = 4, isBot = true),
            LobbySeat("p6", "Field Marshal", 5, avatarId = 5, isBot = true),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        prep = GamePreparationEngine.rollDie(prep, "p5", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 5).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p4", forcedRoll = 4).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p6", forcedRoll = 3).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 2).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p3", forcedRoll = 1).getOrThrow()
        return GamePreparationEngine.pickColor(prep, "p5", 4).getOrThrow()
    }

    @Test
    fun renderDraftDockLight() {
        renderDock(darkTheme = false, name = "risk_prep_dock_light")
    }

    @Test
    fun renderDraftDockDark() {
        renderDock(darkTheme = true, name = "risk_prep_dock_dark")
    }

    @Test
    fun renderDraftDockPersianLight() {
        renderDock(darkTheme = false, name = "risk_prep_dock_persian_light", isPersian = true)
    }

    @Test
    fun draftDockKeepsTheLiveMapMountedAndVisibleBehindIt() {
        val prep = draftState()
        val seats = prep.seats.map { s ->
            LobbySeat(
                id = s.seatId,
                name = s.name,
                colorIndex = s.initialColorIndex,
                ready = true,
                host = s.host,
                avatarId = s.avatarId,
                isBot = s.isBot,
            )
        }
        val match = RiskEngine.applyPreparationUpdate(
            RiskEngine.createNewMatch(
                seats = seats,
                mode = GameMode.PASS_AND_PLAY,
                random = Random(21),
            ),
            prep,
        )
        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    RiskMatchWorkspaceScreen(
                        uiState = RiskUiState(
                            gameState = match,
                            activePreparation = prep,
                            viewingPlayerId = "p1",
                        ),
                        soundEnabled = true,
                        roomChatState = RoomChatUiState(),
                        onToggleSound = {},
                        onTerritoryTapped = {},
                        onSetDeployBatch = {},
                        onUndoLastReinforce = {},
                        onUndoAllReinforce = {},
                        onConfirmReinforce = {},
                        onDismissBattleAnimation = {},
                        onSelectAttackDice = {},
                        onRollAttack = {},
                        onAutoBlitz = {},
                        onConfirmOccupy = {},
                        onEndAttack = {},
                        onConfirmFortify = {},
                        onSkipFortify = {},
                        onToggleCardSelection = {},
                        onAutoPickCardSet = {},
                        onConfirmTradeCards = {},
                        onSetCardsSheetOpen = {},
                        onSetMissionDialogOpen = {},
                        onSetRulesDialogOpen = {},
                        onToggleBattleLog = {},
                        onRevealPrivacyCurtain = {},
                        onClearSelection = {},
                        onSendRoomChat = {},
                        onSetRoomChatOpen = {},
                        onClearRoomChatError = {},
                        onRematchPassAndPlay = {},
                        onExitToHub = {},
                    )
                    GamePreparationMapDock(
                        state = prep,
                        localSeatId = null,
                        isPassAndPlay = true,
                        isHostOrLocal = true,
                        isPersian = false,
                        allowCancel = false,
                        onRollDie = {},
                        onPickColor = { _, _ -> },
                        onLaunchMatch = {},
                        onCancel = {},
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_world_map_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_color_board").assertIsDisplayed()
        captureBitmap("risk_prep_dock_with_live_map")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
    fun renderFullscreenOverlayPortraitLight() {
        renderOverlay(darkTheme = false, name = "risk_prep_overlay_portrait_light")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h390dp-xhdpi")
    fun renderFullscreenOverlayLandscapeDark() {
        renderOverlay(darkTheme = true, name = "risk_prep_overlay_landscape_dark")
    }

    private fun renderOverlay(darkTheme: Boolean, name: String) {
        val prep = draftState()
        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = darkTheme) {
                GamePreparationOverlay(
                    state = prep,
                    localSeatId = "p1",
                    isPassAndPlay = true,
                    isHostOrLocal = true,
                    isPersian = false,
                    onRollDie = {},
                    onPickColor = { _, _ -> },
                    onLaunchMatch = {},
                    onCancel = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        val view = dialog.window!!.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("RISK_PREP[$name] screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
    }

    private fun renderDock(darkTheme: Boolean, name: String, isPersian: Boolean = false) {
        val prep = draftState()
        composeTestRule.setContent {
            GuildHallTheme(isPersian = isPersian, darkTheme = darkTheme) {
                GamePreparationMapDock(
                    state = prep,
                    localSeatId = "p1",
                    isPassAndPlay = true,
                    isHostOrLocal = true,
                    isPersian = isPersian,
                    onRollDie = {},
                    onPickColor = { _, _ -> },
                    onLaunchMatch = {},
                    onCancel = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        captureBitmap(name)
    }

    @Test
    fun renderRevealAfterHumanPicksCobalt() {
        val seats = draftState().seats.map { s ->
            LobbySeat(
                id = s.seatId,
                name = s.name,
                colorIndex = s.initialColorIndex,
                ready = true,
                host = s.host,
                avatarId = s.avatarId,
                isBot = s.isBot,
            )
        }
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        prep = GamePreparationEngine.rollDie(prep, "p5", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 5).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p4", forcedRoll = 4).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p6", forcedRoll = 3).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 2).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p3", forcedRoll = 1).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p5", 4).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p1", 2).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p4", 3).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p6", 5).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p2", 1).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p3", 0).getOrThrow()
        val match = RiskEngine.applyPreparationUpdate(
            RiskEngine.createNewMatch(
                seats = seats,
                mode = GameMode.PASS_AND_PLAY,
                random = Random(21),
            ),
            prep,
        )
        org.junit.Assert.assertEquals(2, match.playerById("p1")!!.colorIndex)
        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    RiskMatchWorkspaceScreen(
                        uiState = RiskUiState(
                            gameState = match,
                            activePreparation = prep,
                            viewingPlayerId = "p1",
                        ),
                        soundEnabled = true,
                        roomChatState = RoomChatUiState(),
                        onToggleSound = {},
                        onTerritoryTapped = {},
                        onSetDeployBatch = {},
                        onUndoLastReinforce = {},
                        onUndoAllReinforce = {},
                        onConfirmReinforce = {},
                        onDismissBattleAnimation = {},
                        onSelectAttackDice = {},
                        onRollAttack = {},
                        onAutoBlitz = {},
                        onConfirmOccupy = {},
                        onEndAttack = {},
                        onConfirmFortify = {},
                        onSkipFortify = {},
                        onToggleCardSelection = {},
                        onAutoPickCardSet = {},
                        onConfirmTradeCards = {},
                        onSetCardsSheetOpen = {},
                        onSetMissionDialogOpen = {},
                        onSetRulesDialogOpen = {},
                        onToggleBattleLog = {},
                        onRevealPrivacyCurtain = {},
                        onClearSelection = {},
                        onSendRoomChat = {},
                        onSetRoomChatOpen = {},
                        onClearRoomChatError = {},
                        onRematchPassAndPlay = {},
                        onExitToHub = {},
                    )
                    GamePreparationMapDock(
                        state = prep,
                        localSeatId = "p1",
                        isPassAndPlay = true,
                        isHostOrLocal = true,
                        isPersian = false,
                        allowCancel = false,
                        onRollDie = {},
                        onPickColor = { _, _ -> },
                        onLaunchMatch = {},
                        onCancel = {},
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        captureBitmap("risk_prep_after_human_cobalt")
    }

    @Test
    fun renderSixSeatDraftRightAfterHumanPicksJade() {
        val seats = listOf(
            LobbySeat("rp1", "Guild Player", 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat("rp2", "General Vance", 1, avatarId = 5, isBot = true),
            LobbySeat("rp3", "Marshal Aria", 2, avatarId = 11, isBot = true),
            LobbySeat("rp_d55b76", "General Nova", 3, avatarId = 15, isBot = true),
            LobbySeat("rp_3508f0", "Colonel Raine", 4, avatarId = 19, isBot = true),
            LobbySeat("rp_8d87c3", "Field Marshal", 5, avatarId = 23, isBot = true),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        prep = GamePreparationEngine.rollDie(prep, "rp_d55b76", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "rp1", forcedRoll = 5).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "rp_3508f0", forcedRoll = 4).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "rp_8d87c3", forcedRoll = 3).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "rp3", forcedRoll = 2).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "rp2", forcedRoll = 1).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "rp_d55b76", 3).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "rp1", 1).getOrThrow()
        val match = RiskEngine.applyPreparationUpdate(
            RiskEngine.createNewMatch(
                seats = seats,
                mode = GameMode.PASS_AND_PLAY,
                random = Random(21),
            ),
            prep,
        )
        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    RiskMatchWorkspaceScreen(
                        uiState = RiskUiState(
                            gameState = match,
                            activePreparation = prep,
                            viewingPlayerId = "rp1",
                        ),
                        soundEnabled = true,
                        roomChatState = RoomChatUiState(),
                        onToggleSound = {},
                        onTerritoryTapped = {},
                        onSetDeployBatch = {},
                        onUndoLastReinforce = {},
                        onUndoAllReinforce = {},
                        onConfirmReinforce = {},
                        onDismissBattleAnimation = {},
                        onSelectAttackDice = {},
                        onRollAttack = {},
                        onAutoBlitz = {},
                        onConfirmOccupy = {},
                        onEndAttack = {},
                        onConfirmFortify = {},
                        onSkipFortify = {},
                        onToggleCardSelection = {},
                        onAutoPickCardSet = {},
                        onConfirmTradeCards = {},
                        onSetCardsSheetOpen = {},
                        onSetMissionDialogOpen = {},
                        onSetRulesDialogOpen = {},
                        onToggleBattleLog = {},
                        onRevealPrivacyCurtain = {},
                        onClearSelection = {},
                        onSendRoomChat = {},
                        onSetRoomChatOpen = {},
                        onClearRoomChatError = {},
                        onRematchPassAndPlay = {},
                        onExitToHub = {},
                    )
                    GamePreparationMapDock(
                        state = prep,
                        localSeatId = prep.passAndPlaySelfSeatId(),
                        isPassAndPlay = true,
                        isHostOrLocal = true,
                        isPersian = false,
                        allowCancel = false,
                        onRollDie = {},
                        onPickColor = { _, _ -> },
                        onLaunchMatch = {},
                        onCancel = {},
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        captureBitmap("risk_prep_six_after_jade")
    }

    private fun captureBitmap(name: String): Bitmap {
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("RISK_PREP[$name] screenshot=${outFile.absolutePath}")
        return bitmap
    }
}
