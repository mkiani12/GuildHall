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
import androidx.compose.ui.test.onAllNodesWithText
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
import com.example.games.deadofwinter.model.DowDiceRoll
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.debug.DowDebugScenarios
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowStoryPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DOW_ACTION_STORY_DURATION_MS
import com.example.games.deadofwinter.ui.components.DOW_ACTION_STORY_ROLL_DURATION_MS
import com.example.games.deadofwinter.ui.components.DowActionStoryOverlay
import com.example.games.deadofwinter.viewmodel.DowActionFeedback
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
        assertEquals(4_000L, DOW_ACTION_STORY_ROLL_DURATION_MS)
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

    @Test
    fun preRollStoryCardLastsFourSecondsAndDoesNotSpoilTheDieResult() {
        val preRoll = sampleStory(
            id = 41L,
            actionType = DowActionTypes.MOVE,
            headline = "Alexis Grey travelled to Hospital",
        ).copy(
            phase = DowStoryPhase.PRE_ROLL,
            introHeadlineEn = "Alexis Grey is travelling to Hospital",
            introHeadlineFa = "الکسیس گری در حال سفر به بیمارستان است",
            introDetailEn = "Police Station → Hospital",
            introDetailFa = "ایستگاه پلیس ← بیمارستان",
            detailEn = "Police Station → Hospital",
            rollSummaryEn = "Exposure: Frostbite +1",
            rollSummaryFa = "تاس خطر: سرمازدگی +۱",
            exposureRolls = listOf(
                DowDiceRoll(
                    label = "Exposure",
                    face = DowExposureFace.FROSTBITE.name,
                    dieKind = "EXPOSURE_STANDARD",
                    sides = 12,
                ),
            ),
            frostbiteDelta = 1,
        )
        var finished = 0
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowActionStoryOverlay(
                    story = preRoll,
                    strings = DowStrings(isPersian = false),
                    animationsEnabled = true,
                    onFinished = { finished++ },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(1_200L)
        composeTestRule.onNodeWithText("Alexis Grey is travelling to Hospital", substring = true).assertExists()
        assertTrue(
            "Pre-roll card must not spoil the exposure result",
            composeTestRule.onAllNodesWithText("Frostbite", substring = true).fetchSemanticsNodes().isEmpty(),
        )
        composeTestRule.onNodeWithTag("dow_action_story_roll", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_action_story_delta_frostbite", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(0, finished)

        composeTestRule.mainClock.advanceTimeBy(2_700L)
        assertEquals("Still inside the 4s pre-roll window", 0, finished)
        composeTestRule.mainClock.advanceTimeBy(300L)
        assertEquals("Pre-roll card ends at 4s", 1, finished)
    }

    @Test
    fun exposureResultAndMatchingDeltaChipAreDeduplicated() {
        val story = sampleStory(
            id = 31L,
            actionType = DowActionTypes.ATTACK_ZOMBIE,
            headline = "Alexis Grey killed 1 zombie at Police Station",
        ).copy(
            detailEn = "Combat at Police Station",
            detailFa = "نبرد در ایستگاه پلیس",
            rollSummaryEn = "Exposure: Frostbite +1",
            rollSummaryFa = "تاس خطر: سرمازدگی +۱",
            exposureRolls = listOf(
                DowDiceRoll(
                    label = "Exposure",
                    face = DowExposureFace.FROSTBITE.name,
                    dieKind = "EXPOSURE_STANDARD",
                    sides = 12,
                ),
            ),
            frostbiteDelta = 1,
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowActionStoryOverlay(
                    story = story,
                    strings = DowStrings(isPersian = false),
                    animationsEnabled = false,
                    onFinished = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("dow_action_story_roll", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("dow_action_story_delta_frostbite", useUnmergedTree = true)
            .assertDoesNotExist()
        assertEquals(
            "Frostbite +1 must appear once, not as both an exposure chip and a delta chip",
            1,
            composeTestRule.onAllNodesWithText("Frostbite +1", substring = true)
                .fetchSemanticsNodes().size,
        )
    }

    @Test
    fun storyPlaysPreRollThenD12ThenResultAndCarriesTheActionContext() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val scenario = DowDebugScenarios.build("move_exposure_frostbite")
        assertNotNull(scenario)
        assertTrue(vm.loadDebugScenario("move_exposure_frostbite"))
        vm.debugRunScriptedAction(scenario!!.scriptedAction!!)

        val story = vm.uiState.value.actionStories.firstOrNull()
        assertNotNull("Action story must be queued", story)
        assertEquals(DowStoryPhase.PRE_ROLL, story!!.phase)
        assertTrue(
            "Pre-roll statement should be in progress ('travelling'), got: ${story.introHeadlineEn}",
            story.introHeadlineEn.contains("travelling", ignoreCase = true),
        )
        assertTrue(
            "Result statement should use 'travelled', got: ${story.headlineEn}",
            story.headlineEn.contains("travelled", ignoreCase = true),
        )
        assertTrue("Pre-roll copy must not spoil the die result", !story.introHeadlineEn.contains("Frostbite", ignoreCase = true))
        assertNull("Rulebook order: no d12 before the story card finishes", vm.uiState.value.activeExposureRoll)

        vm.consumeActionStory(story.id)
        val roll = vm.uiState.value.activeExposureRoll
        assertNotNull("Consuming the pre-roll story must queue the exposure d12", roll)
        assertEquals("The same story stays queued for the result phase", DowStoryPhase.RESULT, vm.uiState.value.actionStories.first().phase)
        assertTrue("d12 context must name the action", roll!!.contextEn.contains("Move", ignoreCase = true))
        assertTrue("d12 context must name the survivor", roll.contextEn.contains("Alexis", ignoreCase = true))

        vm.consumeActiveExposureRoll(roll.id)
        assertNull(vm.uiState.value.activeExposureRoll)
        assertEquals("Result story should remain up after the roll", DowStoryPhase.RESULT, vm.uiState.value.actionStories.first().phase)

        vm.consumeActionStory(story.id)
        assertTrue("Result story should be consumed after its 4 seconds", vm.uiState.value.actionStories.isEmpty())
    }
}
