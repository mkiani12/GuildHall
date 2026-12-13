package com.example.games.deadofwinter

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowLocationInspectorDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Request action must be reachable from the location inspector, not just in the engine. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowRequestCardInspectorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun state(): DowGameState {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 8181L, crossroadsEnabled = false),
            sessionId = "dow_request_inspector",
        )
        val p1 = base.players.first()
        val p2 = base.players[1]
        val p1Survivor = p1.survivors.first().copy(locationId = DowBoard.GROCERY)
        val p2Survivor = p2.survivors.first().copy(locationId = DowBoard.GROCERY)
        return base.copy(
            activeCrossroads = null,
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(survivors = listOf(p1Survivor) + p1.survivors.drop(1)),
                p2.copy(
                    survivors = listOf(p2Survivor) + p2.survivors.drop(1),
                    hand = listOf(DowContent.items.first { it.name == "Painkillers" }.id),
                ),
            ),
        )
    }

    private fun inspector(
        state: DowGameState,
        onRequest: (String) -> Unit,
    ): @androidx.compose.runtime.Composable () -> Unit = {
        GuildHallTheme(darkTheme = false) {
            val p1 = state.playerById("p1")!!
            DowLocationInspectorDialog(
                state = state,
                locationId = DowBoard.GROCERY,
                viewer = p1,
                selectedSurvivor = p1.survivors.first(),
                isMyTurn = true,
                selectedDieValue = 6,
                strings = DowStrings(isPersian = false),
                onSelectSurvivor = {},
                onMoveHere = { _, _ -> },
                onSearchHere = {},
                onAttackZombie = {},
                onAttackBandit = {},
                onAttackSurvivor = { _, _ -> },
                onBarricadeHere = {},
                onCleanWaste = {},
                onAttractFromColony = {},
                onBuildImprovement = {},
                onContainRaxxon = {},
                onHandOff = { _, _, _ -> },
                onRequestCard = onRequest,
                onDismiss = {},
            )
        }
    }

    @Test
    fun `inspector offers a request button for a player sharing the location`() {
        val state = state()
        var asked: String? = null
        composeTestRule.setContent(inspector(state) { asked = it })

        composeTestRule.onNodeWithTag("dow_request_card_p2", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        assertEquals("p2", asked)
    }

    @Test
    fun `a pending request replaces the request button with a waiting notice`() {
        val state = state()
        val requested = state.copy(
            players = state.players.map {
                if (it.id == "p1") it.copy(requestedThisTurn = true) else it
            },
            pendingCardRequest = com.example.games.deadofwinter.model.DowPendingCardRequest(
                requesterId = "p1",
                requesterSurvivorId = state.playerById("p1")!!.survivors.first().instanceId,
                targetPlayerId = "p2",
                locationId = DowBoard.GROCERY,
            ),
        )
        composeTestRule.setContent(inspector(requested) {})

        composeTestRule.onNodeWithTag("dow_request_pending_notice", useUnmergedTree = true)
            .performScrollTo()
            .assertExists()
        composeTestRule.onNodeWithTag("dow_request_card_p2", useUnmergedTree = true).assertDoesNotExist()
    }
}
