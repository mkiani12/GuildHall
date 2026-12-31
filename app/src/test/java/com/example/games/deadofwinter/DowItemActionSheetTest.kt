package com.example.games.deadofwinter

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowItemActionSheet
import com.example.core.ui.AsyncDrawableBitmapCache
import com.example.core.ui.rememberAsyncDrawableBitmap
import com.example.R
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowItemActionSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun baseState(): com.example.games.deadofwinter.model.DowGameState {
        return DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 404L, crossroadsEnabled = false),
            sessionId = "dow_item_sheet_pass17",
        ).copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            activePlayerIndex = 0,
        )
    }

    @Test
    fun antidoteRequiresSelectingAfflictedSurvivorWithDespair() {
        val antidote = DowItems.catalog.first { it.playEffect == DowPlayEffect.REMOVE_DESPAIR }
        val base = baseState()
        val p1 = base.players.first()
        val firstSurv = p1.survivors[0].copy(despair = 0)
        val secondSurv = p1.survivors[1].copy(despair = 2)
        val stateWithOneDespair = base.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = listOf(firstSurv, secondSurv) + p.survivors.drop(2).map { it.copy(despair = 0) },
                        hand = listOf(antidote.id),
                    )
                } else {
                    p
                }
            },
        )
        val viewer = stateWithOneDespair.players.first()

        var chosenTarget: String? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowItemActionSheet(
                    item = antidote,
                    state = stateWithOneDespair,
                    viewer = viewer,
                    actingSurvivor = viewer.survivors.first(),
                    crisis = stateWithOneDespair.currentCrisis(),
                    isMyTurn = true,
                    selectedForCrisis = false,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                    onPlay = { targetId -> chosenTarget = targetId },
                    onMoveWithFuel = { _, _ -> },
                    onEquip = {},
                    onContributeToCrisis = {},
                    onToggleSelection = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_action_use").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        // Only the survivor with despair should appear as a selectable target; unaffected survivor is excluded.
        composeTestRule.onNodeWithTag("dow_item_target_${firstSurv.instanceId}").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_item_target_${secondSurv.instanceId}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(secondSurv.instanceId, chosenTarget)
    }

    @Test
    fun antidoteDisablesUseWhenNoLivingSurvivorHasDespair() {
        val antidote = DowItems.catalog.first { it.playEffect == DowPlayEffect.REMOVE_DESPAIR }
        val base = baseState()
        val p1 = base.players.first()
        val healthyState = base.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = p.survivors.map { it.copy(despair = 0) },
                        hand = listOf(antidote.id),
                    )
                } else {
                    p
                }
            },
        )
        val viewer = healthyState.players.first()

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowItemActionSheet(
                    item = antidote,
                    state = healthyState,
                    viewer = viewer,
                    actingSurvivor = viewer.survivors.first(),
                    crisis = healthyState.currentCrisis(),
                    isMyTurn = true,
                    selectedForCrisis = false,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                    onPlay = {},
                    onMoveWithFuel = { _, _ -> },
                    onEquip = {},
                    onContributeToCrisis = {},
                    onToggleSelection = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_action_use").assertIsNotEnabled()
        composeTestRule.onNodeWithText("None of your living survivors have despair.").assertIsDisplayed()
    }

    @Test
    fun medicineFiltersToWoundedOrFrostbittenSurvivorsAndAllowsSelection() {
        val medicine = DowItems.catalog.first { it.playEffect == DowPlayEffect.HEAL_WOUND && it.effectValue == 1 }
        val base = baseState()
        val p1 = base.players.first()
        val healthySurv = p1.survivors[0].copy(wounds = 0, frostbite = 0)
        val frostbittenSurv = p1.survivors[1].copy(wounds = 0, frostbite = 1)
        val stateWithFrostbite = base.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = listOf(healthySurv, frostbittenSurv) + p.survivors.drop(2).map { it.copy(wounds = 0, frostbite = 0) },
                        hand = listOf(medicine.id),
                    )
                } else {
                    p
                }
            },
        )
        val viewer = stateWithFrostbite.players.first()

        var chosenTarget: String? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowItemActionSheet(
                    item = medicine,
                    state = stateWithFrostbite,
                    viewer = viewer,
                    actingSurvivor = viewer.survivors.first(),
                    crisis = stateWithFrostbite.currentCrisis(),
                    isMyTurn = true,
                    selectedForCrisis = false,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                    onPlay = { targetId -> chosenTarget = targetId },
                    onMoveWithFuel = { _, _ -> },
                    onEquip = {},
                    onContributeToCrisis = {},
                    onToggleSelection = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_action_use").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_target_${healthySurv.instanceId}").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_item_target_${frostbittenSurv.instanceId}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(frostbittenSurv.instanceId, chosenTarget)
    }

    @Test
    fun medicineDisablesUseWhenAllLivingSurvivorsAreHealthy() {
        val medicine = DowItems.catalog.first { it.playEffect == DowPlayEffect.HEAL_WOUND && it.effectValue == 1 }
        val base = baseState()
        val p1 = base.players.first()
        val healthyState = base.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = p.survivors.map { it.copy(wounds = 0, frostbite = 0) },
                        hand = listOf(medicine.id),
                    )
                } else {
                    p
                }
            },
        )
        val viewer = healthyState.players.first()

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowItemActionSheet(
                    item = medicine,
                    state = healthyState,
                    viewer = viewer,
                    actingSurvivor = viewer.survivors.first(),
                    crisis = healthyState.currentCrisis(),
                    isMyTurn = true,
                    selectedForCrisis = false,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                    onPlay = {},
                    onMoveWithFuel = { _, _ -> },
                    onEquip = {},
                    onContributeToCrisis = {},
                    onToggleSelection = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_action_use").assertIsNotEnabled()
        composeTestRule.onNodeWithText("None of your living survivors have wounds or frostbite.").assertIsDisplayed()
    }

    @Test
    fun raxxonPillPromptsForLivingSurvivorSelection() {
        val pill = DowItems.catalog.first { it.id.startsWith("raxxon_pill_") }
        val base = baseState()
        val p1 = base.players.first()
        val targetSurv = p1.survivors[1]
        val stateWithPill = base.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) p.copy(hand = listOf(pill.id)) else p
            },
        )
        val viewer = stateWithPill.players.first()

        var chosenTarget: String? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowItemActionSheet(
                    item = pill,
                    state = stateWithPill,
                    viewer = viewer,
                    actingSurvivor = viewer.survivors.first(),
                    crisis = stateWithPill.currentCrisis(),
                    isMyTurn = true,
                    selectedForCrisis = false,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                    onPlay = { targetId -> chosenTarget = targetId },
                    onMoveWithFuel = { _, _ -> },
                    onEquip = {},
                    onContributeToCrisis = {},
                    onToggleSelection = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_action_use").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_target_${targetSurv.instanceId}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(targetSurv.instanceId, chosenTarget)
    }

    @Test
    fun traumaFieldPackShowsFrostbiteAwareTitleFiltersAfflictedAndSelectsTarget() {
        val pack = DowItems.catalog.first { it.id.startsWith("scav_trauma_field_pack_") }
        val base = baseState()
        val p1 = base.players.first()
        val healthySurv = p1.survivors[0].copy(wounds = 0, frostbite = 0)
        val afflictedSurv = p1.survivors[1].copy(wounds = 1, frostbite = 1)
        val stateWithPack = base.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = listOf(healthySurv, afflictedSurv) + p.survivors.drop(2).map { it.copy(wounds = 0, frostbite = 0) },
                        hand = listOf(pack.id),
                    )
                } else {
                    p
                }
            },
        )
        val viewer = stateWithPack.players.first()

        var chosenTarget: String? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowItemActionSheet(
                    item = pack,
                    state = stateWithPack,
                    viewer = viewer,
                    actingSurvivor = viewer.survivors.first(),
                    crisis = stateWithPack.currentCrisis(),
                    isMyTurn = true,
                    selectedForCrisis = false,
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                    onPlay = { targetId -> chosenTarget = targetId },
                    onMoveWithFuel = { _, _ -> },
                    onEquip = {},
                    onContributeToCrisis = {},
                    onToggleSelection = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Heal up to 2 wounds / frostbite").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_item_action_use").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_item_target_${healthySurv.instanceId}").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_item_target_${afflictedSurv.instanceId}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(afflictedSurv.instanceId, chosenTarget)
    }

    @Test
    fun asyncDrawableBitmapRespectsSyncTestDecodeAcrossIoDispatcher() {
        val resources = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources
        // Direct withContext(ioDispatcher) call with explicit captured allowSyncTestDecode succeeds on worker thread.
        val ioDecoded = AsyncDrawableBitmapCache.withSyncTestDecodeInRobolectric {
            val capturedFlag = AsyncDrawableBitmapCache.allowSyncTestDecodeInRobolectric
            runBlocking {
                withContext(AsyncDrawableBitmapCache.ioDispatcher()) {
                    AsyncDrawableBitmapCache.decodeSubsampled(
                        resources = resources,
                        resId = R.drawable.img_catan_icon,
                        reqWidthPx = 128,
                        reqHeightPx = 128,
                        allowSyncTestDecode = capturedFlag,
                    )
                }
            }
        }
        assertNotNull("UI-01: Captured allowSyncTestDecode must enable decode on IO dispatcher worker thread", ioDecoded)

        // rememberAsyncDrawableBitmap resolves non-null ImageBitmap inside withSyncTestDecodeInRobolectric.
        var remembered: androidx.compose.ui.graphics.ImageBitmap? = null
        AsyncDrawableBitmapCache.withSyncTestDecodeInRobolectric {
            composeTestRule.setContent {
                remembered = rememberAsyncDrawableBitmap(
                    resId = R.drawable.img_dead_of_winter_hero,
                    reqWidthPx = 128,
                    reqHeightPx = 128,
                )
            }
            composeTestRule.waitForIdle()
        }
        assertNotNull("UI-01: rememberAsyncDrawableBitmap must decode under withSyncTestDecodeInRobolectric", remembered)
    }
}

