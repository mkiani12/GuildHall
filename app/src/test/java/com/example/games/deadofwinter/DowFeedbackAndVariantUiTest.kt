package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.debug.DowDebug
import com.example.games.deadofwinter.debug.DowDebugCategory
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPendingSearch
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowCardRequestDialog
import com.example.games.deadofwinter.ui.components.DowCrisisIntelRevealDialog
import com.example.games.deadofwinter.ui.components.DowDebugPanel
import com.example.games.deadofwinter.ui.components.DowSearchDialog
import com.example.games.deadofwinter.ui.screens.DowColonyHubScreen
import com.example.games.deadofwinter.viewmodel.DowActionFeedback
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Coverage for the batch of user-facing clarity fixes: the SEARCH_EXTRA ability must be visible
 * and once-per-round, the Request dialog must explain immediate play, Panic/Rest are opt-in
 * variants in the UI, and the debug panel stays usable on small landscape screens.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w533dp-h320dp-land-xhdpi")
class DowFeedbackAndVariantUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun baseState(settings: DowGameSettings = DowGameSettings(randomSeed = 8811L, crossroadsEnabled = false)): DowGameState {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = settings,
            sessionId = "dow_feedback_ui",
        )
        return base.copy(activeCrossroads = null, activePlayerIndex = 0)
    }

    private fun withSearchReady(state: DowGameState, cardId: String, locationId: String): DowGameState {
        val p1 = state.players.first()
        val target = p1.survivors.first()
        val die = DowDieInstance(id = "die_search_6", kindId = "standard_d6", faceId = "6", rank = 6, spent = false)
        val location = (state.locations[locationId] ?: error("missing location $locationId")).let { loc ->
            val deck = (loc.itemDeck + DowContent.items.map { it.id }).distinct().take(8)
            loc.copy(itemDeck = deck, noise = 0, zombies = 0)
        }
        return state.copy(
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(
                    survivors = p1.survivors.mapIndexed { idx, surv ->
                        if (idx == 0) surv.copy(
                            cardId = cardId,
                            locationId = locationId,
                            isDead = false,
                            wounds = 0,
                            frostbite = 0,
                            abilityUsedThisRound = false,
                        ) else surv
                    },
                    dice = listOf(die),
                    unusedDice = listOf(6),
                    usedDice = emptyList(),
                ),
            ) + state.players.drop(1),
            locations = state.locations + (locationId to location),
        )
    }

    private fun searchState(): DowGameState = withSearchReady(baseState(), "andrew_evans", DowBoard.GROCERY)

    @Test
    fun searchExtraAbilityDrawsExtraCardOncePerRoundAndLogsClearly() {
        val state = searchState()
        val survivorId = state.players.first().survivors.first().instanceId
        val out = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.SEARCH,
                survivorId = survivorId,
                dieId = "die_search_6",
                noise = 0,
                useAbilityBonus = true,
            ),
            random = kotlin.random.Random(3L),
        )
        assertTrue(out.errorMessage, out.accepted)
        val pending = out.state.pendingSearch
        assertNotNull(pending)
        assertEquals(2, pending!!.drawnItemIds.size)
        assertEquals(1, pending.abilityExtraCount)
        assertEquals(survivorId, pending.abilitySurvivorId)
        assertTrue(out.state.playerById("p1")!!.survivorById(survivorId)!!.abilityUsedThisRound)
        assertTrue(out.state.log.any { it.category == "ABILITY" && it.summary.contains("Andrew Evans") && it.summary.contains("extra card") })

        // During the pending search, making noise adds 1 noise token and reveals one more card.
        val noiseOutcome = DowEngine.applyAction(
            out.state,
            DowAction(senderId = "p1", actionType = DowActionTypes.REPEAT_SEARCH, survivorId = survivorId),
            random = kotlin.random.Random(4L),
        )
        assertTrue(noiseOutcome.errorMessage, noiseOutcome.accepted)
        val noisePending = noiseOutcome.state.pendingSearch
        assertNotNull(noisePending)
        assertEquals(3, noisePending!!.drawnItemIds.size)
        assertEquals(1, noisePending.noiseAdded)
        assertEquals(1, noiseOutcome.state.locations.getValue(DowBoard.GROCERY).noise)
        assertEquals(1, noisePending.abilityExtraCount)

        val resolved = DowEngine.applyAction(
            noiseOutcome.state,
            DowAction(senderId = "p1", actionType = DowActionTypes.RESOLVE_SEARCH, keepIndex = 0),
            random = kotlin.random.Random(5L),
        )
        assertTrue(resolved.errorMessage, resolved.accepted)
        // A second search at the same location requires another action die and gets no extra card.
        val p1After = resolved.state.playerById("p1")!!
        val secondDie = DowDieInstance(id = "die_search_6b", kindId = "standard_d6", faceId = "6", rank = 6, spent = false)
        val secondSearchState = resolved.state.copy(
            players = listOf(
                p1After.copy(
                    dice = listOf(secondDie),
                    unusedDice = listOf(6),
                    usedDice = emptyList(),
                ),
            ) + resolved.state.players.drop(1),
        )
        val secondSearch = DowEngine.applyAction(
            secondSearchState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.SEARCH,
                survivorId = survivorId,
                dieId = secondDie.id,
                noise = 0,
            ),
            random = kotlin.random.Random(7L),
        )
        assertTrue(secondSearch.errorMessage, secondSearch.accepted)
        assertEquals(1, secondSearch.state.pendingSearch!!.drawnItemIds.size)
        assertEquals(0, secondSearch.state.pendingSearch!!.abilityExtraCount)
    }

    @Test
    fun searchExtraAbilityDoesNotTriggerAtANonSpecialistLocation() {
        val state = withSearchReady(baseState(), "andrew_evans", DowBoard.POLICE)
        val survivorId = state.players.first().survivors.first().instanceId
        val out = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.SEARCH,
                survivorId = survivorId,
                dieId = "die_search_6",
                noise = 0,
            ),
            random = kotlin.random.Random(11L),
        )
        assertTrue(out.errorMessage, out.accepted)
        assertEquals(1, out.state.pendingSearch!!.drawnItemIds.size)
        assertEquals(0, out.state.pendingSearch!!.abilityExtraCount)
        assertFalse(out.state.playerById("p1")!!.survivorById(survivorId)!!.abilityUsedThisRound)
    }

    @Test
    fun searchDialogShowsAbilityExtraCalloutAndMakeNoiseAction() {
        val state = searchState()
        val survivorId = state.players.first().survivors.first().instanceId
        val pending = DowPendingSearch(
            playerId = "p1",
            survivorId = survivorId,
            locationId = DowBoard.GROCERY,
            drawnItemIds = listOf("canned_food", "flashlight"),
            noiseAdded = 0,
            abilityExtraCount = 1,
            abilitySurvivorId = survivorId,
        )
        var madeNoise = 0
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowSearchDialog(
                    pendingSearch = pending,
                    state = state,
                    strings = DowStrings(isPersian = false),
                    onKeepCard = {},
                    onMakeNoise = { madeNoise++ },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_search_ability_extra").assertIsDisplayed()
        composeTestRule.onNodeWithText("Andrew Evans's ability revealed 1 extra card", substring = true).assertExists()
        composeTestRule.onNodeWithTag("dow_search_make_noise").assertIsDisplayed().performClick()
        assertEquals(1, madeNoise)
    }

    @Test
    fun taliaJonesAbilityRevealsTopCrisisCardsToLocalPlayer() {
        val base = baseState()
        val p1 = base.players.first()
        val talia = p1.survivors.first().copy(
            cardId = "talia_jones",
            locationId = DowBoard.COLONY_ID,
            isDead = false,
            abilityUsedThisRound = false,
        )
        val state = base.copy(
            activePlayerIndex = 0,
            players = listOf(p1.copy(survivors = listOf(talia) + p1.survivors.drop(1))) + base.players.drop(1),
        )
        val topTwo = state.crisisDeck.take(2)
        assertTrue(topTwo.size == 2)
        val out = DowEngine.applyAction(
            state,
            DowAction(senderId = "p1", actionType = DowActionTypes.USE_ABILITY, survivorId = talia.instanceId),
        )
        assertTrue(out.errorMessage, out.accepted)
        val intel = out.state.playerById("p1")!!.privateIntel
        assertEquals(topTwo, intel)
        assertTrue(out.state.log.any { it.category == "ABILITY" && it.summary.contains("Crisis deck") })
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowCrisisIntelRevealDialog(
                    cardIds = intel,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_crisis_intel_reveal").assertIsDisplayed()
    }

    @Test
    fun requestDialogExplainsImmediatePlayRule() {
        val state = baseState()
        val target = state.players[1].copy(hand = listOf("flashlight"))
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowCardRequestDialog(
                    requesterName = "Aria",
                    locationName = "Grocery Store",
                    targetPlayer = target,
                    strings = DowStrings(isPersian = false),
                    onGive = { _, _ -> },
                    onDecline = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_card_request_rule_notice").assertIsDisplayed()
        composeTestRule.onNodeWithText("revealed and played immediately", substring = true).assertExists()
    }

    @Test
    fun restControlIsHiddenWhenRestVariantIsOff() {
        val base = baseState(DowGameSettings(randomSeed = 8822L, crossroadsEnabled = false, variants = emptyList()))
        val p1 = base.players.first()
        val wounded = p1.survivors.first().copy(locationId = DowBoard.COLONY_ID, wounds = 2)
        val state = base.copy(players = listOf(p1.copy(survivors = listOf(wounded) + p1.survivors.drop(1))) + base.players.drop(1))
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowColonyHubScreen(
                    state = state,
                    viewer = state.players.first(),
                    selectedSurvivor = wounded,
                    isMyTurn = true,
                    selectedDieIndex = 0,
                    selectedDieValue = 5,
                    strings = DowStrings(isPersian = false),
                    onSelectSurvivor = {},
                    onInspectLocation = {},
                    onOpenOuterLocations = {},
                    onOpenCrossroadsDrawer = {},
                    onOpenCrisisTab = {},
                    onCleanWaste = {},
                    onBarricadeColony = {},
                    onAttackColonyZombie = {},
                    onSpendFood = { _, _ -> },
                    onUseAbility = {},
                    onBuildImprovement = {},
                    onContainRaxxon = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("dow_colony_hub_screen").performScrollToKey("colony_entrances")
        composeTestRule.waitForIdle()
        assertTrue(
            "Rest toggle must not be offered when the optional Rest variant is disabled",
            composeTestRule.onAllNodesWithTag("dow_survivor_rest_toggle_${wounded.instanceId}", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun debugPanelHeaderTabsAndScenarioBrowserStayVisibleOnSmallLandscape() {
        DowDebug.resetForTests()
        val state = searchState()
        DowDebug.log(DowDebugCategory.ENGINE, "debug panel test entry", "state=fixture")
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowDebugPanel(
                    uiState = DowUiState(localPlayerId = "p1", viewingPlayerId = "p1", gameState = state),
                    viewModel = vm,
                    strings = DowStrings(isPersian = false),
                    initialTab = "STATE",
                    onClose = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_debug_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_debug_tab_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_debug_tab_logs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_debug_tab_scenarios").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_debug_tab_systems").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_debug_close").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_debug_state_tab").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_debug_tab_logs").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_debug_log_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_debug_tab_scenarios").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_debug_scenario_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_debug_autoplay_btn").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_debug_tab_systems").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SUBSYSTEM LOGGING — ENABLE ANY PART").assertExists()
    }

    @Test
    fun lorettaClayRequiresA4OrHigherDieForHerFoodAbility() {
        val base = baseState()
        val p1 = base.players.first()
        val actor = p1.survivors.first().copy(
            cardId = "loretta_clay",
            locationId = DowBoard.COLONY_ID,
            isDead = false,
            abilityUsedThisRound = false,
            isLeader = true,
        )
        fun die(id: String, rank: Int) = DowDieInstance(id = id, kindId = "standard_d6", faceId = rank.toString(), rank = rank, spent = false)
        val withActor = base.copy(
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(
                    survivors = listOf(actor) + p1.survivors.drop(1),
                    dice = listOf(die("d0", 3), die("d1", 6)),
                    unusedDice = listOf(3, 6),
                ),
            ) + base.players.drop(1),
        )
        val tooLow = DowEngine.applyAction(
            withActor,
            DowAction(senderId = "p1", actionType = DowActionTypes.USE_ABILITY, survivorId = actor.instanceId, dieId = "d0", dieIndex = 0),
        )
        assertFalse(tooLow.accepted)
        val foodBefore = withActor.colony.food
        val ok = DowEngine.applyAction(
            withActor,
            DowAction(senderId = "p1", actionType = DowActionTypes.USE_ABILITY, survivorId = actor.instanceId, dieId = "d1", dieIndex = 1),
        )
        assertTrue(ok.errorMessage, ok.accepted)
        assertEquals(foodBefore + 2, ok.state.colony.food)
    }

    @Test
    fun bernadetteIncreasesUpToTwoUnusedDiceOnlyWhileGroupLeader() {
        val base = baseState()
        val p1 = base.players.first()
        fun die(id: String, rank: Int) = DowDieInstance(id = id, kindId = "standard_d6", faceId = rank.toString(), rank = rank, spent = false)
        val leader = p1.survivors.first().copy(
            cardId = "bernadette_wilson",
            locationId = DowBoard.COLONY_ID,
            isDead = false,
            abilityUsedThisRound = false,
            isLeader = true,
        )
        val leadState = base.copy(
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(
                    survivors = listOf(leader) + p1.survivors.drop(1),
                    dice = listOf(die("d0", 2), die("d1", 3), die("d2", 6)),
                    unusedDice = listOf(2, 3, 6),
                ),
            ) + base.players.drop(1),
        )
        val ok = DowEngine.applyAction(
            leadState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = leader.instanceId,
                dieIndices = listOf(0, 1),
            ),
        )
        assertTrue(ok.errorMessage, ok.accepted)
        val ranks = ok.state.playerById("p1")!!.dice.map { it.rank }
        assertEquals(listOf(3, 4, 6), ranks)

        val followerState = leadState.copy(
            players = listOf(
                p1.copy(
                    survivors = listOf(leader.copy(isLeader = false)) + p1.survivors.drop(1),
                    dice = listOf(die("d0", 2), die("d1", 3), die("d2", 6)),
                    unusedDice = listOf(2, 3, 6),
                ),
            ) + base.players.drop(1),
        )
        val denied = DowEngine.applyAction(
            followerState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = leader.instanceId,
                dieIndices = listOf(0, 1),
            ),
        )
        assertFalse(denied.accepted)
    }

    @Test
    fun oliviaBrownCanHealAnotherPlayersSurvivorAtHerLocation() {
        val base = baseState()
        val p1 = base.players.first()
        val p2 = base.players[1]
        val olivia = p1.survivors.first().copy(
            cardId = "olivia_brown",
            locationId = DowBoard.COLONY_ID,
            isDead = false,
            abilityUsedThisRound = false,
        )
        val patient = p2.survivors.first().copy(
            locationId = DowBoard.COLONY_ID,
            wounds = 2,
            frostbite = 0,
            isDead = false,
        )
        val state = base.copy(
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(survivors = listOf(olivia) + p1.survivors.drop(1)),
                p2.copy(survivors = listOf(patient) + p2.survivors.drop(1)),
            ),
        )
        val out = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = olivia.instanceId,
                targetSurvivorId = patient.instanceId,
            ),
        )
        assertTrue(out.errorMessage, out.accepted)
        assertEquals(1, out.state.playerById("p2")!!.survivorById(patient.instanceId)!!.wounds)
    }

    @Test
    fun resolveSearchStoryAttributesSearchToTaliaNotAnotherSurvivor() {
        val base = baseState()
        val p1 = base.players.first()
        val talia = p1.survivors.first().copy(
            cardId = "talia_jones",
            locationId = DowBoard.HOSPITAL,
            isDead = false,
        )
        val thomas = p1.survivors.getOrNull(1)?.copy(
            cardId = "thomas_heart",
            locationId = DowBoard.COLONY_ID,
            isDead = false,
        ) ?: talia.copy(instanceId = "thomas_extra", cardId = "thomas_heart", locationId = DowBoard.COLONY_ID)
        val die = DowDieInstance(id = "die_talia_6", kindId = "standard_d6", faceId = "6", rank = 6, spent = false)
        val state = base.copy(
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(
                    survivors = listOf(talia, thomas) + p1.survivors.drop(2),
                    dice = listOf(die),
                    unusedDice = listOf(6),
                    usedDice = emptyList(),
                ),
            ) + base.players.drop(1),
        )
        val search = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.SEARCH,
                survivorId = talia.instanceId,
                dieId = die.id,
            ),
            random = kotlin.random.Random(3L),
        )
        assertTrue(search.errorMessage, search.accepted)
        val resolveAction = DowAction(senderId = "p1", actionType = DowActionTypes.RESOLVE_SEARCH, keepIndex = 0)
        val resolved = DowEngine.applyAction(search.state, resolveAction, random = kotlin.random.Random(5L))
        assertTrue(resolved.errorMessage, resolved.accepted)
        val story = DowActionFeedback.storyFor(1L, search.state, resolved.state, resolveAction, resolved, "p1")
        assertEquals("talia_jones", story?.survivorCardId)
        assertTrue(story?.headlineEn.orEmpty().contains("Talia Jones"))
        assertFalse(story?.headlineEn.orEmpty().contains("Thomas Heart"))
    }
}
