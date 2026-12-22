package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.audio.BoardSfx
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.profile.PixelAvatarCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.ui.components.DowScarcityBadge
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionOutcome
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowBotActionNotice
import com.example.games.deadofwinter.model.DowActiveCrossroads
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowTriggerType
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowCrossroadsDeckDrawer
import com.example.games.deadofwinter.ui.components.DowBotActionTicker
import com.example.games.deadofwinter.ui.components.DowHelpTip
import com.example.games.deadofwinter.ui.screens.DowSettingsSectionHeader
import com.example.games.deadofwinter.ui.components.DowPhysicalSurvivorCard
import com.example.games.deadofwinter.ui.components.DowStoryObjectiveDialog
import com.example.games.deadofwinter.ui.components.DowSurvivorPortrait
import com.example.games.deadofwinter.viewmodel.DowActionFeedback
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowUxPolishTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun match(seed: Long = 71L): DowGameState {
        val state = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = seed, crossroadsEnabled = false),
            sessionId = "dow_ux_polish_$seed",
        )
        val p1 = state.players.first()
        return state.copy(
            activePlayerIndex = 0,
            firstPlayerIndex = 0,
            activeCrossroads = null,
            players = listOf(
                p1.copy(
                    unusedDice = listOf(6, 3),
                    dice = emptyList(),
                    survivors = p1.survivors.map {
                        if (it.instanceId == p1.survivors.first().instanceId) it.copy(locationId = DowBoard.GROCERY) else it
                    },
                ),
            ) + state.players.drop(1),
        )
    }

    @Test
    fun dieSpendingActionsRejectSilentAutoPickAndAcceptExplicitSelection() {
        val state = match()
        val p1 = state.players.first()
        val survivor = p1.livingSurvivors().first()

        val noDieSearch = DowEngine.applyAction(
            state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.SEARCH,
                survivorId = survivor.instanceId,
                noise = 0,
            ),
        )
        assertFalse("A search without a chosen die must be rejected", noDieSearch.accepted)

        val explicitSearch = DowEngine.applyAction(
            state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.SEARCH,
                survivorId = survivor.instanceId,
                dieIndex = 0,
                noise = 0,
            ),
        )
        assertTrue(explicitSearch.errorMessage ?: "Explicit die search must succeed", explicitSearch.accepted)

        val noDieBarricade = DowEngine.applyAction(
            state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.BARRICADE,
                survivorId = survivor.instanceId,
            ),
        )
        assertFalse("A barricade without a chosen die must be rejected", noDieBarricade.accepted)

        val noDieFood = DowEngine.applyAction(
            state.copy(colony = state.colony.copy(food = 2)),
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.SPEND_FOOD,
                amount = 1,
            ),
        )
        assertFalse("Spend Food without a chosen die must be rejected", noDieFood.accepted)

        val explicitFood = DowEngine.applyAction(
            state.copy(colony = state.colony.copy(food = 2)),
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.SPEND_FOOD,
                amount = 1,
                dieIndex = 1,
            ),
        )
        assertTrue("Spend Food with an explicit die must succeed", explicitFood.accepted)
    }

    @Test
    fun actionFocusPlannerTargetsAffectedSurvivorAndLocation() {
        val state = match()
        val p1 = state.players.first()
        val survivor = p1.livingSurvivors().first()
        val moved = state.copy(
            players = state.players.map { player ->
                if (player.id == p1.id) {
                    player.copy(survivors = player.survivors.map {
                        if (it.instanceId == survivor.instanceId) it.copy(locationId = DowBoard.HOSPITAL) else it
                    })
                } else player
            },
        )
        val focus = DowActionFeedback.focusFor(
            sequence = 1L,
            previous = state,
            next = moved,
            action = DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.MOVE,
                survivorId = survivor.instanceId,
                destinationId = DowBoard.HOSPITAL,
            ),
        )
        assertNotNull(focus)
        assertEquals(DowBoard.HOSPITAL, focus!!.locationId)
        assertEquals(survivor.instanceId, focus.survivorId)
        assertEquals("Move", focus.labelEn)
    }

    @Test
    fun synthesizedCuesCoverMoveFuelDamageFrostbiteZombieWalkAndCrossroads() {
        val state = match()
        val p1 = state.players.first()
        val survivor = p1.livingSurvivors().first()
        val fuelItem = DowContent.items.first { it.playEffect == DowPlayEffect.FUEL_MOVE }

        fun cues(
            next: DowGameState,
            action: DowAction,
            outcome: DowActionOutcome = DowActionOutcome(next),
        ): List<BoardSfx> = DowActionFeedback.sfxFor(state, next, action, outcome)

        val moveAction = DowAction(
            senderId = p1.id,
            actionType = DowActionTypes.MOVE,
            survivorId = survivor.instanceId,
            destinationId = DowBoard.HOSPITAL,
        )
        assertTrue(BoardSfx.DOW_MOVE in cues(state, moveAction))
        assertTrue(
            BoardSfx.DOW_FUEL in cues(
                state,
                moveAction.copy(itemId = fuelItem.id),
            ),
        )

        val wounded = state.copy(
            players = state.players.map { player ->
                if (player.id == p1.id) {
                    player.copy(survivors = player.survivors.map {
                        if (it.instanceId == survivor.instanceId) it.copy(wounds = 1) else it
                    })
                } else player
            },
        )
        assertTrue(BoardSfx.DOW_DAMAGE in cues(wounded, moveAction))

        val frostbitten = state.copy(
            players = state.players.map { player ->
                if (player.id == p1.id) {
                    player.copy(survivors = player.survivors.map {
                        if (it.instanceId == survivor.instanceId) it.copy(frostbite = 1) else it
                    })
                } else player
            },
        )
        assertTrue(BoardSfx.DOW_FROSTBITE in cues(frostbitten, moveAction))

        val zombieRise = state.copy(
            colony = state.colony.copy(entranceZombies = state.colony.entranceZombies.mapIndexed { idx, z -> if (idx == 0) z + 1 else z }),
        )
        assertTrue(BoardSfx.DOW_ZOMBIE_ADDED in cues(zombieRise, moveAction))

        val attract = DowAction(
            senderId = p1.id,
            actionType = DowActionTypes.ATTRACT,
            survivorId = survivor.instanceId,
            locationId = DowBoard.POLICE,
        )
        assertTrue(BoardSfx.DOW_WALK in cues(state, attract))

        val crossroads = state.copy(
            activeCrossroads = DowActiveCrossroads(
                cardId = "christmas",
                playerId = p1.id,
                triggeredByAction = DowTriggerType.START_TURN.name,
            ),
        )
        assertTrue(BoardSfx.DOW_CROSSROADS in cues(crossroads, moveAction))
    }

    @Test
    fun survivorPortraitUsesStableLocallyGeneratedAvatarAndExistingInitials() {
        val avatarId = DowSurvivorPortrait.avatarIdFor("alexis_grey")
        assertTrue(avatarId in PixelAvatarCatalog.all.indices)
        assertEquals(avatarId, DowSurvivorPortrait.avatarIdFor("alexis_grey"))
        assertEquals("AG", DowSurvivorPortrait.initialsFor("Alexis Grey"))
    }

    @Test
    fun footerSurvivorCardShowsSpecialAbilityInEnglishAndPersian() {
        val state = match()
        val p1 = state.players.first()
        val survivor = p1.livingSurvivors().first()
        val def = DowContent.survivorById(survivor.cardId)!!

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowPhysicalSurvivorCard(
                    survivor = survivor,
                    def = def,
                    playerColorIndex = p1.colorIndex,
                    selected = true,
                    selectedDieValue = 6,
                    strings = DowStrings(isPersian = false),
                    onClick = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_survivor_portrait_${def.id}", useUnmergedTree = true)
            .assertExists()
        composeTestRule.onNodeWithTag("dow_survivor_ability_en_${survivor.instanceId}", useUnmergedTree = true)
            .assertExists()
            .assertTextContains(def.abilityText)
        // One UI language per app: the Persian reading must not be printed alongside it.
        composeTestRule.onNodeWithTag("dow_survivor_ability_fa_${survivor.instanceId}", useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun footerSurvivorCardUsesTheActiveLanguageOnly() {
        val state = match()
        val p1 = state.players.first()
        val survivor = p1.livingSurvivors().first()
        val def = DowContent.survivorById(survivor.cardId)!!

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowPhysicalSurvivorCard(
                    survivor = survivor,
                    def = def,
                    playerColorIndex = p1.colorIndex,
                    selected = true,
                    selectedDieValue = 6,
                    strings = DowStrings(isPersian = true),
                    onClick = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_survivor_ability_fa_${survivor.instanceId}", useUnmergedTree = true)
            .assertExists()
            .assertTextContains(def.abilityTextFa)
        composeTestRule.onNodeWithTag("dow_survivor_ability_en_${survivor.instanceId}", useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun crossroadsDrawerSealsWatchCardForNonActiveViewerAndHasNoManualDrawCta() {
        val state = match().copy(
            settings = match().settings.copy(crossroadsEnabled = true),
            drawnCrossroadsId = "little_survivors",
        )
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowCrossroadsDeckDrawer(
                    state = state,
                    selectedSurvivorId = state.players.first().livingSurvivors().first().instanceId,
                    canReadWatchCard = false,
                    strings = DowStrings(isPersian = false),
                    onOpenTriggeredModal = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_crossroads_deck_drawer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_watch_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_sealed_badge", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("dow_crossroads_draw_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_crossroads_trigger_now_btn").assertDoesNotExist()
    }

    @Test
    fun helpTipOpensDismissibleParchmentPopover() {
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowHelpTip(
                    textEn = "This is a manual help popover.",
                    textFa = "این یک راهنمای دستی است.",
                    strings = DowStrings(isPersian = false),
                    testTag = "dow_test_help",
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_test_help").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_test_help_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_test_help_close").performClick()
        composeTestRule.onNodeWithTag("dow_test_help_popover").assertDoesNotExist()
    }

    @Test
    fun actionFocusToggleDefaultsOnAndCanBeDisabledFromSettings() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        assertTrue("Action focus should default ON", vm.uiState.value.settings.actionFocusEnabled)
        vm.setActionFocusEnabled(false)
        assertFalse(vm.uiState.value.settings.actionFocusEnabled)
        vm.setActionFocusEnabled(true)
        assertTrue(vm.uiState.value.settings.actionFocusEnabled)
    }



    @Test
    fun soloBotTickerShowsATickAndTheActionThatJustHappened() {
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowBotActionTicker(
                    notice = DowBotActionNotice(
                        id = 1L,
                        playerName = "آرش",
                        labelEn = "Search",
                        labelFa = "جست‌وجو",
                        detailEn = "Grocery Store",
                        detailFa = "فروشگاه",
                    ),
                    queuedCount = 2,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_bot_action_ticker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_bot_action_tick_icon", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Search", substring = true).assertExists()
        composeTestRule.onNodeWithText("Grocery Store", substring = true).assertExists()
    }

    @Test
    fun settingsSectionHelpTipExplainsTheOptionsInAPopover() {
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowSettingsSectionHeader(
                    title = "INCLUDED EDITIONS",
                    helpEn = "Each edition contributes its own survivor, item and location cards.",
                    helpFa = "هر نسخه کارت‌های بازمانده، کالا و مکان خودش را اضافه می‌کند.",
                    strings = DowStrings(isPersian = false),
                    tipTag = "dow_help_editions",
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_help_editions").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_help_editions_popover").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Each edition contributes its own survivor, item and location cards.",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun locationDecksExposeTheirRealTypeScarcityOrder() {
        fun top(locationId: String) = DowItems.deckDistribution(locationId).first()
        assertEquals(
            "Police Station is weapon-heavy",
            DowSymbol.WEAPON to 12,
            top(DowBoard.POLICE),
        )
        val police = DowItems.deckDistribution(DowBoard.POLICE)
        assertTrue("bullets are the second most common there", police.any { it.first == DowSymbol.BULLET && it.second == 11 })
        assertEquals(DowSymbol.FOOD to 10, top(DowBoard.GROCERY))
        assertEquals(DowSymbol.FUEL to 9, top(DowBoard.GAS))
        assertEquals(DowSymbol.MEDICINE to 11, top(DowBoard.HOSPITAL))
        assertEquals(DowSymbol.TOOL, top(DowBoard.LIBRARY).first)
        // Strictly descending order.
        police.zipWithNext().forEach { (a, b) ->
            assertTrue("deck order must be descending: $a then $b", a.second >= b.second)
        }
    }

    @Test
    fun scarcityStripShowsOnlyTheFixedPrintedIconOrder() {
        val strings = DowStrings(isPersian = false)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowScarcityBadge(
                    locationId = DowBoard.POLICE,
                    strings = strings,
                )
            }
        }
        composeTestRule.onNodeWithTag("dow_scarcity_badge_${DowBoard.POLICE}", useUnmergedTree = true)
            .assertExists()
        // Icons, not copy counts: the old strip printed 12 weapons and 11 ammo.
        composeTestRule.onNodeWithText("12", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("11", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(
            "Scarcity: Weapon, Ammo, Tool, Medicine, Junk",
        ).assertExists()

        // Most common on the left, least common on the right.
        val order = listOf(
            DowSymbol.WEAPON,
            DowSymbol.BULLET,
            DowSymbol.TOOL,
            DowSymbol.MEDICINE,
            DowSymbol.JUNK,
        )
        val lefts = order.map { symbol ->
            composeTestRule.onNodeWithTag(
                "dow_scarcity_icon_${DowBoard.POLICE}_${symbol.name}",
                useUnmergedTree = true,
            ).assertExists().getUnclippedBoundsInRoot().left
        }
        lefts.zipWithNext().forEach { (left, right) ->
            assertTrue("scarcity icons must stay sorted most to least", left < right)
        }
    }

    @Test
    fun scarcityOrderDoesNotChangeWhenAStationIsSearched() {
        val state = match(seed = 771L)
        val beforeOrder = DowItems.scarcityOrder(DowBoard.GROCERY)
        assertEquals(
            listOf(DowSymbol.FOOD, DowSymbol.JUNK, DowSymbol.SURVIVOR),
            beforeOrder,
        )
        // Expansion sites resolve through their location definition too, not only the six
        // original board ids (this used to come back empty for the graveyard).
        assertEquals(
            listOf(
                DowSymbol.JUNK,
                DowSymbol.TOOL,
                DowSymbol.WEAPON,
                DowSymbol.FOOD,
                DowSymbol.FUEL,
                DowSymbol.MEDICINE,
            ),
            DowItems.scarcityOrder(DowBoard.GRAVEYARD),
        )
        val beforeDeckSize = state.locations.getValue(DowBoard.GROCERY).itemDeck.size
        val p1 = state.players.first()
        val survivor = p1.livingSurvivors().first()

        val search = DowEngine.applyAction(
            state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.SEARCH,
                survivorId = survivor.instanceId,
                dieIndex = 0,
                noise = 0,
            ),
            Random(5),
        )
        assertTrue(search.accepted)
        assertNotNull(search.state.pendingSearch)
        val resolve = DowEngine.applyAction(
            search.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.RESOLVE_SEARCH, keepIndex = 0),
            Random(6),
        )
        assertTrue(resolve.accepted)

        assertTrue(
            "a search must actually consume the live deck",
            resolve.state.locations.getValue(DowBoard.GROCERY).itemDeck.size < beforeDeckSize,
        )
        assertEquals(
            "scarcity is the printed order, not the remaining deck",
            beforeOrder,
            DowItems.scarcityOrder(DowBoard.GROCERY),
        )
    }

    @Test
    fun storyObjectiveDialogShowsTheScenarioAndSharedGoal() {
        val state = match()
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowStoryObjectiveDialog(
                    state = state,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_story_objective_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_story_goal_text", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("dow_story_progress_track", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("dow_story_rounds", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Story & Main Objective", substring = true).assertExists()
    }

    @Test
    fun zeroCostRerollAbilityStillRequiresAnExplicitDie() {
        val base = match()
        val p1 = base.players.first()
        val target = p1.survivors.first()
        val withBernadette = base.copy(
            players = listOf(
                p1.copy(
                    unusedDice = listOf(6, 3),
                    dice = emptyList(),
                    survivors = p1.survivors.map { survivor ->
                        if (survivor.instanceId == target.instanceId) {
                            survivor.copy(
                                cardId = "bernadette_wilson",
                                isDead = false,
                                isLeader = true,
                                abilityUsedThisRound = false,
                            )
                        } else {
                            survivor
                        }
                    },
                ),
            ) + base.players.drop(1),
        )

        val noDie = DowEngine.applyAction(
            withBernadette,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = target.instanceId,
                dieIndex = -1,
            ),
            random = Random(3L),
        )
        assertFalse("A free die-increase must still demand a chosen die", noDie.accepted)

        val withDie = DowEngine.applyAction(
            withBernadette,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = target.instanceId,
                dieIndex = 1,
            ),
            random = Random(3L),
        )
        assertTrue("Choosing a die lets the free die-increase resolve", withDie.accepted)
    }

    @Test
    fun crossroadsTriggersResolutionsAndDecisionsArePubliclyRecorded() {
        val state = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 5L, crossroadsEnabled = true),
            sessionId = "dow_crossroads_public",
        )
        val activeId = state.players.first().id
        val triggered = DowEngine.drawOrEvaluateCrossroadsWatch(
            state.copy(activeCrossroads = null, drawnCrossroadsId = null, crossroadsDeck = listOf("christmas", "car_crash")),
            rng = Random(9L),
        )
        assertTrue(triggered.accepted)
        assertEquals("christmas", triggered.state.activeCrossroads?.cardId)
        val triggerLog = triggered.state.log.last { it.category == "CROSSROADS" }
        assertNull("Other players must be aware of the triggered Crossroads card", triggerLog.privateToPlayerId)
        assertTrue(triggerLog.summary.contains("Christmas"))

        val resolved = DowEngine.applyAction(
            triggered.state,
            DowAction(
                senderId = activeId,
                actionType = DowActionTypes.RESOLVE_CROSSROADS,
                optionIndex = 0,
            ),
            random = Random(11L),
        )
        assertTrue(resolved.accepted)
        val resolveLog = resolved.state.log.last { it.category == "CROSSROADS" }
        assertNull("Resolved Crossroads decisions must be visible to everyone", resolveLog.privateToPlayerId)
        val record = resolved.state.crossroadsHistory.lastOrNull()
        assertNotNull("Resolved Crossroads decisions must persist for review", record)
        assertEquals("christmas", record!!.cardId)
        assertEquals(0, record.optionIndex)
        assertFalse(record.viaVote)
        assertTrue(record.optionLabelEn.isNotBlank())
    }
}
