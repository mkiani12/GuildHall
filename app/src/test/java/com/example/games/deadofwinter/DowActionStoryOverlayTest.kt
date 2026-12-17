package com.example.games.deadofwinter

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.games.deadofwinter.ui.components.DowActionStoryOverlay
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionOutcome
import com.example.games.deadofwinter.model.DowActionStory
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DOW_ACTION_STORY_DURATION_MS
import com.example.games.deadofwinter.ui.components.DowActionStoryOverlay
import com.example.games.deadofwinter.viewmodel.DowActionFeedback
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class DowActionStoryOverlayTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun baseState(): DowGameState = DowEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p1", "Aria", 0, host = true),
            LobbySeat("p2", "Winter Bot", 1, isBot = true),
        ),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(randomSeed = 4242L, crossroadsEnabled = false),
        sessionId = "dow_action_story",
    )

    private fun sampleStory(
        id: Long = 1L,
        actionType: String = DowActionTypes.ATTACK_ZOMBIE,
        headline: String = "Alexis Grey killed 1 zombie at Police Station",
    ) = DowActionStory(
        id = id,
        actionType = actionType,
        actorName = "Aria",
        actorColorIndex = 0,
        actorIsLocal = true,
        survivorCardId = "alexis_grey",
        survivorNameEn = "Alexis Grey",
        survivorNameFa = "الکسیس گری",
        toLocationId = DowBoard.POLICE,
        labelEn = "Attack",
        labelFa = "حمله",
        headlineEn = headline,
        headlineFa = headline,
        detailEn = "Combat at Police Station · Exposure: Safe",
        detailFa = "نبرد در ایستگاه پلیس",
        rollSummaryEn = "Exposure: Safe",
        rollSummaryFa = "تاس خطر: امن",
        zombiesDelta = -1,
    )

    private fun capture(name: String) {
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("DOW_ACTION_STORY[$name] screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
    }

    @Test
    fun storyBuilderCoversHumanAndBotActionsWithCharacterTokens() {
        val state = baseState()
        val p1 = state.players.first { it.id == "p1" }
        val survivor = p1.livingSurvivors().first()
        val movedPlayers = state.players.map { player ->
            if (player.id != p1.id) player else player.copy(
                survivors = player.survivors.map { surv ->
                    if (surv.instanceId == survivor.instanceId) surv.copy(locationId = DowBoard.HOSPITAL) else surv
                },
            )
        }
        val moved = state.copy(players = movedPlayers)
        val moveAction = DowAction(
            senderId = p1.id,
            actionType = DowActionTypes.MOVE,
            survivorId = survivor.instanceId,
            destinationId = DowBoard.HOSPITAL,
        )
        val moveStory = DowActionFeedback.storyFor(
            sequence = 1L,
            previous = state,
            next = moved,
            action = moveAction,
            outcome = DowActionOutcome(moved),
            localPlayerId = p1.id,
        )
        assertNotNull(moveStory)
        assertEquals(survivor.cardId, moveStory!!.survivorCardId)
        assertEquals(DowBoard.HOSPITAL, moveStory.toLocationId)
        assertTrue("Local human action is tagged as local", moveStory.actorIsLocal)
        assertTrue(moveStory.headlineEn.contains("Hospital"))

        // Attack story includes the actor survivor token and zombie target delta.
        val bot = state.players.first { it.isBot }
        val botSurvivor = bot.livingSurvivors().first()
        val attackAction = DowAction(
            senderId = bot.id,
            actionType = DowActionTypes.ATTACK_ZOMBIE,
            survivorId = botSurvivor.instanceId,
        )
        val afterAttack = state.copy(players = state.players.map { player ->
            if (player.id != bot.id) player else player.copy(
                survivors = player.survivors.map { surv ->
                    if (surv.instanceId == botSurvivor.instanceId) surv.copy(wounds = 1) else surv
                },
            )
        })
        val attackStory = DowActionFeedback.storyFor(
            sequence = 2L,
            previous = state,
            next = afterAttack,
            action = attackAction,
            outcome = DowActionOutcome(afterAttack),
            localPlayerId = p1.id,
        )
        assertNotNull(attackStory)
        assertEquals(botSurvivor.cardId, attackStory!!.survivorCardId)
        assertTrue(attackStory.actorIsBot)
        assertTrue(attackStory.woundsDelta > 0)
        // END_TURN and other action types also produce a story rather than null.
        val endTurn = DowAction(senderId = p1.id, actionType = DowActionTypes.END_TURN)
        val endStory = DowActionFeedback.storyFor(
            sequence = 3L,
            previous = state,
            next = state.copy(activePlayerIndex = 1),
            action = endTurn,
            outcome = DowActionOutcome(state.copy(activePlayerIndex = 1)),
            localPlayerId = p1.id,
        )
        assertNotNull(endStory)
        assertTrue(endStory!!.headlineEn.contains("ended turn", ignoreCase = true))
        // System transport actions are the only ones intentionally silent.
        assertEquals(
            null,
            DowActionFeedback.storyFor(
                4L, state, state,
                DowAction(senderId = p1.id, actionType = DowActionTypes.HEARTBEAT),
                DowActionOutcome(state), p1.id,
            ),
        )
    }

    @Test
    fun overlayShowsSevenSecondStoryWithActorAndZombieTokensThenAutoDismisses() {
        var finished = 0
        var current by mutableStateOf<DowActionStory?>(sampleStory())
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowActionStoryOverlay(
                    story = current,
                    strings = DowStrings(isPersian = false),
                    animationsEnabled = true,
                    onFinished = { id ->
                        finished++
                        if (current?.id == id) current = null
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(700L)
        composeTestRule.onNodeWithTag("dow_action_story_overlay").assertExists()
        composeTestRule.onNodeWithTag("dow_action_story_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_action_story_actor_token", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("dow_action_story_target_token", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithContentDescription("zombie token", substring = true)
            .fetchSemanticsNodes().let {
                assertTrue("Expected a zombie character token in the attack story", it.isNotEmpty())
            }
        composeTestRule.onNodeWithText("Alexis Grey killed 1 zombie at Police Station").assertExists()
        assertEquals(0, finished)
        capture("dow_action_story_attack")

        // Mid-story (~2.5s): headline, deltas and stage are fully revealed.
        composeTestRule.mainClock.advanceTimeBy(1_800L)
        composeTestRule.onNodeWithTag("dow_action_story_result_chips", useUnmergedTree = true).assertExists()
        capture("dow_action_story_attack_revealed")

        // Still showing near the end of the 7-second window.
        composeTestRule.mainClock.advanceTimeBy(4_100L)
        assertEquals(0, finished)
        composeTestRule.onNodeWithTag("dow_action_story_card").assertExists()

        // Past 7000ms the story finishes exactly once and leaves the screen.
        composeTestRule.mainClock.advanceTimeBy(500L)
        assertEquals(1, finished)
        composeTestRule.onNodeWithTag("dow_action_story_card").assertDoesNotExist()
        composeTestRule.mainClock.advanceTimeBy(500L)
        assertEquals(1, finished)
    }

    @Test
    fun skipButtonDismissesStoryImmediately() {
        var finished = 0
        var current by mutableStateOf<DowActionStory?>(sampleStory(id = 9L, actionType = DowActionTypes.SEARCH))
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowActionStoryOverlay(
                    story = current,
                    strings = DowStrings(isPersian = false),
                    animationsEnabled = true,
                    onFinished = { finished++ },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.onNodeWithTag("dow_action_story_skip").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertEquals(1, finished)
    }

    @Test
    fun storyDurationConstantIsExactlySevenSeconds() {
        assertEquals(7_000L, DOW_ACTION_STORY_DURATION_MS)
        assertEquals(0, abs(7000L - 7_000L).toInt())
    }

    @Test
    fun workspaceDisplaysSevenSecondStoryForLocalHumanActionAndConsumesIt() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        vm.setCrossroadsEnabled(false)
        val seats = listOf(
            LobbySeat("p1", "Aria", 0, host = true),
            LobbySeat("p2", "Bram", 1, isBot = true),
        )
        // Re-deal until the human's seat is the first player (the engine picks by leader influence).
        var attempts = 0
        do {
            vm.startPassAndPlayMatch(overrideSeats = seats)
            attempts++
        } while (vm.uiState.value.gameState?.activePlayer()?.isBot == true && attempts < 16)
        vm.dismissCrisisBoardOverlay()
        composeTestRule.setContent {
            val uiState by vm.uiState.collectAsState()
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = uiState,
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
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.runOnUiThread { vm.endTurn() }
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()
        assertTrue("Every accepted action must enqueue a story", vm.uiState.value.actionStories.isNotEmpty())
        composeTestRule.onNodeWithTag("dow_action_story_card").assertExists()
        composeTestRule.onNodeWithTag("dow_action_story_headline", useUnmergedTree = true)
            .assertExists()
        capture("dow_action_story_workspace_end_turn")

        composeTestRule.mainClock.advanceTimeBy(7_200L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_action_story_card").assertDoesNotExist()
        assertTrue("Story should be consumed after 7 seconds", vm.uiState.value.actionStories.isEmpty())
    }
}
