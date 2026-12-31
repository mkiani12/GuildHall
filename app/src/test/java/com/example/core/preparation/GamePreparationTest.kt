package com.example.core.preparation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskVictoryMode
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
@Config(sdk = [36])
class GamePreparationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleSeats(count: Int = 4, includeBotIndices: Set<Int> = emptySet()): List<LobbySeat> =
        (1..count).map { i ->
            val idx = i - 1
            LobbySeat(
                id = "p$i",
                name = "Player $i",
                colorIndex = idx,
                ready = true,
                host = i == 1,
                avatarId = idx,
                isBot = idx in includeBotIndices,
            )
        }

    @Test
    fun `unique rolls determine descending color pick order and exact reverse turn order`() {
        var state = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.CHINATOWN_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = sampleSeats(4),
            prepId = "prep_unique",
        )
        assertEquals(PreparationPhase.DICE_ROLL_OFF, state.phaseEnum())

        state = GamePreparationEngine.rollDie(state, "p1", forcedRoll = 6).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p2", forcedRoll = 4).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p3", forcedRoll = 2).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p4", forcedRoll = 1).getOrThrow()

        assertEquals(PreparationPhase.COLOR_DRAFT, state.phaseEnum())
        assertEquals("p1", state.activePickerSeatId)
        assertEquals(listOf("p1", "p2", "p3", "p4"), state.seatsInPickOrder().map { it.seatId })

        // Out-of-turn pick rejected
        assertTrue(GamePreparationEngine.pickColor(state, "p2", 0).isFailure)

        // p1 (#1) picks color 2 (Cobalt)
        state = GamePreparationEngine.pickColor(state, "p1", 2).getOrThrow()
        assertEquals("p2", state.activePickerSeatId)

        // Duplicate color pick rejected
        assertTrue(GamePreparationEngine.pickColor(state, "p2", 2).isFailure)

        state = GamePreparationEngine.pickColor(state, "p2", 0).getOrThrow()
        assertEquals("p3", state.activePickerSeatId)

        state = GamePreparationEngine.pickColor(state, "p3", 3).getOrThrow()
        assertEquals("p4", state.activePickerSeatId)

        state = GamePreparationEngine.pickColor(state, "p4", 1).getOrThrow()
        assertEquals(PreparationPhase.ORDER_REVEAL, state.phaseEnum())
        assertNull(state.activePickerSeatId)

        val finalOrder = state.seatsInFinalTurnOrder()
        assertEquals(listOf("p4", "p3", "p2", "p1"), finalOrder.map { it.seatId })
        assertEquals(listOf(1, 2, 3, 4), finalOrder.map { it.finalTurnOrder })

        val finalSeats = GamePreparationEngine.buildFinalOrderedSeats(state)
        assertEquals(listOf("p4", "p3", "p2", "p1"), finalSeats.map { it.id })
        assertEquals(listOf(1, 3, 0, 2), finalSeats.map { it.colorIndex })
    }

    @Test
    fun `bracketed tie breaking isolates rank brackets across multiple re-roll rounds`() {
        // Multi-bracket tie: [5, 5, 2, 2]
        var state = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = sampleSeats(4),
            prepId = "prep_ties_multi",
        )
        state = GamePreparationEngine.rollDie(state, "p1", forcedRoll = 5).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p2", forcedRoll = 5).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p3", forcedRoll = 2).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p4", forcedRoll = 2).getOrThrow()

        assertEquals(PreparationPhase.DICE_ROLL_OFF, state.phaseEnum())
        assertEquals(2, state.roundNumber)
        assertEquals(2, state.activeBrackets.size)
        assertEquals(1, state.activeBrackets[0].startRank)
        assertEquals(2, state.activeBrackets[0].endRank)
        assertEquals(setOf("p1", "p2"), state.activeBrackets[0].seatIds.toSet())
        assertEquals(3, state.activeBrackets[1].startRank)
        assertEquals(4, state.activeBrackets[1].endRank)
        assertEquals(setOf("p3", "p4"), state.activeBrackets[1].seatIds.toSet())

        // Lower bracket rolls 6 & 5 while upper bracket ties again with 1 & 1.
        // Lower bracket MUST stay in ranks 3..4 and never jump ahead of upper bracket 1..2.
        state = GamePreparationEngine.rollDie(state, "p3", forcedRoll = 6).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p4", forcedRoll = 5).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p1", forcedRoll = 1).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p2", forcedRoll = 1).getOrThrow()

        assertEquals(PreparationPhase.DICE_ROLL_OFF, state.phaseEnum())
        assertEquals(3, state.roundNumber)
        assertEquals(3, state.seatById("p3")?.resolvedPickRank)
        assertEquals(4, state.seatById("p4")?.resolvedPickRank)
        assertEquals(1, state.activeBrackets.size)
        assertEquals(1, state.activeBrackets[0].startRank)
        assertEquals(2, state.activeBrackets[0].endRank)
        assertEquals(setOf("p1", "p2"), state.activeBrackets[0].seatIds.toSet())
        assertFalse(state.canSeatRoll("p3"))
        assertFalse(state.canSeatRoll("p4"))

        // Round 3 settles p2 (#1) vs p1 (#2)
        state = GamePreparationEngine.rollDie(state, "p1", forcedRoll = 2).getOrThrow()
        state = GamePreparationEngine.rollDie(state, "p2", forcedRoll = 4).getOrThrow()

        assertEquals(PreparationPhase.COLOR_DRAFT, state.phaseEnum())
        assertEquals(listOf("p2", "p1", "p3", "p4"), state.seatsInPickOrder().map { it.seatId })
        assertEquals("p2", state.activePickerSeatId)

        // Partial tie: [6, 4, 4, 1] -> p1 (#1) and p4 (#4) lock right away, only p2 & p3 re-roll
        var partial = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.MARS_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = sampleSeats(4),
            prepId = "prep_ties_partial",
        )
        partial = GamePreparationEngine.rollDie(partial, "p1", forcedRoll = 6).getOrThrow()
        partial = GamePreparationEngine.rollDie(partial, "p2", forcedRoll = 4).getOrThrow()
        partial = GamePreparationEngine.rollDie(partial, "p3", forcedRoll = 4).getOrThrow()
        partial = GamePreparationEngine.rollDie(partial, "p4", forcedRoll = 1).getOrThrow()

        assertEquals(PreparationPhase.DICE_ROLL_OFF, partial.phaseEnum())
        assertEquals(1, partial.seatById("p1")?.resolvedPickRank)
        assertEquals(4, partial.seatById("p4")?.resolvedPickRank)
        assertEquals(1, partial.activeBrackets.size)
        assertEquals(2, partial.activeBrackets[0].startRank)
        assertEquals(3, partial.activeBrackets[0].endRank)
        assertEquals(setOf("p2", "p3"), partial.activeBrackets[0].seatIds.toSet())

        partial = GamePreparationEngine.rollDie(partial, "p2", forcedRoll = 3).getOrThrow()
        partial = GamePreparationEngine.rollDie(partial, "p3", forcedRoll = 5).getOrThrow()

        assertEquals(PreparationPhase.COLOR_DRAFT, partial.phaseEnum())
        assertEquals(listOf("p1", "p3", "p2", "p4"), partial.seatsInPickOrder().map { it.seatId })
        assertEquals("p1", partial.activePickerSeatId)
    }

    @Test
    fun `buildFinalOrderedSeats preserves chosen colors and reversed turn order across all 3 engines`() {
        // 1. Chinatown 1965 (4 players)
        var chinaPrep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.CHINATOWN_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = sampleSeats(4),
        )
        chinaPrep = GamePreparationEngine.rollDie(chinaPrep, "p1", forcedRoll = 6).getOrThrow()
        chinaPrep = GamePreparationEngine.rollDie(chinaPrep, "p2", forcedRoll = 5).getOrThrow()
        chinaPrep = GamePreparationEngine.rollDie(chinaPrep, "p3", forcedRoll = 3).getOrThrow()
        chinaPrep = GamePreparationEngine.rollDie(chinaPrep, "p4", forcedRoll = 1).getOrThrow()
        chinaPrep = GamePreparationEngine.pickColor(chinaPrep, "p1", 2).getOrThrow()
        chinaPrep = GamePreparationEngine.pickColor(chinaPrep, "p2", 0).getOrThrow()
        chinaPrep = GamePreparationEngine.pickColor(chinaPrep, "p3", 3).getOrThrow()
        chinaPrep = GamePreparationEngine.pickColor(chinaPrep, "p4", 1).getOrThrow()

        val chinaSeats = GamePreparationEngine.buildFinalOrderedSeats(chinaPrep)
        val chinaGame = ChinatownEngine.createNewGame(
            sessionId = "test_china",
            mode = GameMode.PASS_AND_PLAY,
            seats = chinaSeats,
            seed = 42L,
        )
        assertEquals(listOf("p4", "p3", "p2", "p1"), chinaGame.players.map { it.id })
        assertEquals(listOf(1, 3, 0, 2), chinaGame.players.map { it.colorIndex })

        // 2. Risk (4 players)
        var riskPrep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.ONLINE.name,
            seats = sampleSeats(4),
        )
        riskPrep = GamePreparationEngine.rollDie(riskPrep, "p1", forcedRoll = 6).getOrThrow()
        riskPrep = GamePreparationEngine.rollDie(riskPrep, "p2", forcedRoll = 5).getOrThrow()
        riskPrep = GamePreparationEngine.rollDie(riskPrep, "p3", forcedRoll = 3).getOrThrow()
        riskPrep = GamePreparationEngine.rollDie(riskPrep, "p4", forcedRoll = 1).getOrThrow()
        riskPrep = GamePreparationEngine.pickColor(riskPrep, "p1", 5).getOrThrow()
        riskPrep = GamePreparationEngine.pickColor(riskPrep, "p2", 2).getOrThrow()
        riskPrep = GamePreparationEngine.pickColor(riskPrep, "p3", 4).getOrThrow()
        riskPrep = GamePreparationEngine.pickColor(riskPrep, "p4", 0).getOrThrow()

        val riskSeats = GamePreparationEngine.buildFinalOrderedSeats(riskPrep)
        val riskGame = RiskEngine.createNewMatch(
            seats = riskSeats,
            mode = GameMode.ONLINE,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            defaultBotDifficulty = RiskBotDifficulty.MEDIUM,
            sessionId = "test_risk",
            random = Random(42L),
        )
        assertEquals(listOf("p4", "p3", "p2", "p1"), riskGame.players.map { it.id })
        assertEquals(listOf(0, 4, 2, 5), riskGame.players.map { it.colorIndex })

        // 3. Terraforming Mars (3 players)
        var marsPrep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.MARS_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = sampleSeats(3),
        )
        marsPrep = GamePreparationEngine.rollDie(marsPrep, "p1", forcedRoll = 6).getOrThrow()
        marsPrep = GamePreparationEngine.rollDie(marsPrep, "p2", forcedRoll = 4).getOrThrow()
        marsPrep = GamePreparationEngine.rollDie(marsPrep, "p3", forcedRoll = 1).getOrThrow()
        marsPrep = GamePreparationEngine.pickColor(marsPrep, "p1", 4).getOrThrow()
        marsPrep = GamePreparationEngine.pickColor(marsPrep, "p2", 2).getOrThrow()
        marsPrep = GamePreparationEngine.pickColor(marsPrep, "p3", 0).getOrThrow()

        val marsSeats = GamePreparationEngine.buildFinalOrderedSeats(marsPrep).map { s ->
            MarsSeatConfig(
                id = s.id,
                name = s.name,
                avatarId = s.avatarId,
                colorHex = MarsSessionViewModel.SEAT_COLORS[s.colorIndex.coerceIn(0, MarsSessionViewModel.SEAT_COLORS.lastIndex)],
                isBot = s.isBot,
            )
        }
        val marsGame = MarsRulesEngine.createMatch(
            matchId = "test_mars",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = marsSeats,
            seed = 42L,
        )
        assertEquals(listOf("p3", "p2", "p1"), marsGame.players.map { it.id })
        assertEquals(MarsSessionViewModel.SEAT_COLORS[0], marsGame.players[0].colorHex)
        assertEquals(MarsSessionViewModel.SEAT_COLORS[2], marsGame.players[1].colorHex)
        assertEquals(MarsSessionViewModel.SEAT_COLORS[4], marsGame.players[2].colorHex)
    }

    @Test
    fun `bot auto advance and moshi codec round trip preserve state and actions`() {
        val seats = sampleSeats(count = 3, includeBotIndices = setOf(1, 2))
        val initial = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
            prepId = "prep_bots",
        )

        // All-bot round rolls for p2 & p3 automatically, leaving human p1 pending (or resolving after p1 rolls)
        val afterPreBotRolls = GamePreparationEngine.autoAdvanceBots(initial, Random(7L))
        assertNotNull(afterPreBotRolls.seatById("p2")?.currentRoundRoll)
        assertNotNull(afterPreBotRolls.seatById("p3")?.currentRoundRoll)

        // Roll human p1 until Color Draft (with deterministic Random)
        var cur = afterPreBotRolls
        var guard = 0
        while (cur.phaseEnum() == PreparationPhase.DICE_ROLL_OFF && guard < 12) {
            if (cur.canSeatRoll("p1")) {
                cur = GamePreparationEngine.rollDie(cur, "p1", forcedRoll = 1).getOrThrow()
            }
            cur = GamePreparationEngine.autoAdvanceBots(cur, Random(guard + 10))
            guard++
        }
        assertEquals(PreparationPhase.COLOR_DRAFT, cur.phaseEnum())
        // Since p1 rolled 1 and bots likely beat 1 (or after any remaining bot picks), if p1 is active picker, p1 picks last!
        while (cur.phaseEnum() == PreparationPhase.COLOR_DRAFT) {
            val activeId = cur.activePickerSeatId!!
            if (cur.seatById(activeId)?.isBot == true) {
                cur = GamePreparationEngine.autoAdvanceBots(cur, Random(99L))
            } else {
                val color = cur.availableColors().first().colorIndex
                cur = GamePreparationEngine.pickColor(cur, activeId, color).getOrThrow()
                cur = GamePreparationEngine.autoAdvanceBots(cur, Random(99L))
            }
        }
        assertEquals(PreparationPhase.ORDER_REVEAL, cur.phaseEnum())

        // Verify Codec round-trip
        val encodedState = GamePreparationCodec.encodeState(cur)
        val decodedState = GamePreparationCodec.decodeState(encodedState)
        assertEquals(cur, decodedState)

        val action = GamePreparationAction(
            actionId = "act_1",
            seatId = "p2",
            type = PreparationActionTypes.PICK_COLOR,
            colorIndex = 2,
            expectedRound = 1,
        )
        val decodedAction = GamePreparationCodec.decodeAction(GamePreparationCodec.encodeAction(action))
        assertEquals(action, decodedAction)
    }

    @Test
    fun `preparation toggle card renders interactive host switch in English Dark`() {
        var enabledState by mutableStateOf(false)
        composeRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                GamePreparationToggleCard(
                    enabled = enabledState,
                    canEdit = true,
                    isPersian = false,
                    onToggle = { enabledState = it },
                )
            }
        }
        composeRule.onNodeWithTag("prep_toggle_card").assertIsDisplayed()
        composeRule.onNodeWithTag("prep_stage_toggle_switch").assertIsDisplayed().performClick()
        assertTrue(enabledState)
    }

    @Test
    fun `preparation toggle card renders guest readonly badge in Persian Light`() {
        composeRule.setContent {
            GuildHallTheme(isPersian = true, darkTheme = false) {
                GamePreparationToggleCard(
                    enabled = true,
                    canEdit = false,
                    isPersian = true,
                    onToggle = {},
                )
            }
        }
        composeRule.onNodeWithText("آماده‌سازی با تاس و انتخاب رنگ").assertIsDisplayed()
        composeRule.onNodeWithText("فعال").assertIsDisplayed()
    }

    @Test
    fun `preparation overlay renders interactive controls across all three phases in English Dark and Persian Light`() {
        val initial = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.MARS_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = sampleSeats(2),
            prepId = "prep_ui",
        )
        val draft = initial.let {
            val s1 = GamePreparationEngine.rollDie(it, "p1", forcedRoll = 6).getOrThrow()
            GamePreparationEngine.rollDie(s1, "p2", forcedRoll = 2).getOrThrow()
        }
        val reveal = draft.let {
            val s1 = GamePreparationEngine.pickColor(it, "p1", 1).getOrThrow()
            GamePreparationEngine.pickColor(s1, "p2", 0).getOrThrow()
        }

        var rolledSeat: String? = null
        var rolledAll = false
        var pickedColor: Pair<String, Int>? = null
        var launched = false

        var phaseState by mutableStateOf(initial)
        var persianMode by mutableStateOf(false)
        var hostMode by mutableStateOf(true)

        composeRule.setContent {
            GuildHallTheme(isPersian = persianMode, darkTheme = !persianMode) {
                GamePreparationOverlay(
                    state = phaseState,
                    localSeatId = "p2",
                    isPassAndPlay = !persianMode,
                    isHostOrLocal = hostMode,
                    isPersian = persianMode,
                    onRollDie = { rolledSeat = it },
                    onRollAllRemaining = { rolledAll = true },
                    onPickColor = { seatId, cIdx -> pickedColor = seatId to cIdx },
                    onLaunchMatch = { launched = true },
                    onCancel = {},
                )
            }
        }

        // Phase 1: DICE_ROLL_OFF (English Dark, Pass & Play)
        composeRule.onNodeWithTag("prep_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("prep_roll_btn_p1").performScrollTo().performClick()
        assertEquals("p1", rolledSeat)
        composeRule.onNodeWithTag("prep_roll_all_btn").performClick()
        assertTrue(rolledAll)

        // Phase 2: COLOR_DRAFT (English Dark)
        composeRule.runOnIdle { phaseState = draft }
        composeRule.onNodeWithTag("prep_color_option_2")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        composeRule.runOnIdle {
            assertEquals("p1" to 2, pickedColor)
        }

        // Phase 3: ORDER_REVEAL (English Dark, Host)
        composeRule.runOnIdle { phaseState = reveal }
        composeRule.onNodeWithTag("prep_turn_order_row_1_p2")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("prep_launch_match_btn").performClick()
        assertTrue(launched)

        // Phase 3: ORDER_REVEAL (Persian Light, Non-Host Guest)
        composeRule.runOnIdle {
            persianMode = true
            hostMode = false
        }
        composeRule.onNodeWithTag("prep_waiting_host_banner").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h390dp-land")
    fun `risk preparation overlay renders clean landscape split across all phases and 6 colors without scrolling off screen`() {
        val rollInitial = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = sampleSeats(6),
            prepId = "prep_risk_land",
        )
        var draftState = rollInitial
        listOf(6, 5, 4, 3, 2, 1).forEachIndexed { idx, roll ->
            draftState = GamePreparationEngine.rollDie(draftState, "p${idx + 1}", forcedRoll = roll).getOrThrow()
        }
        var revealState = draftState
        listOf(0, 1, 2, 3, 4, 5).forEachIndexed { idx, color ->
            revealState = GamePreparationEngine.pickColor(revealState, "p${idx + 1}", color).getOrThrow()
        }

        var phaseState by mutableStateOf(draftState)
        var persianMode by mutableStateOf(false)
        var pickedColor: Pair<String, Int>? = null
        var rolledAll = false
        var launched = false

        composeRule.setContent {
            GuildHallTheme(isPersian = persianMode, darkTheme = !persianMode) {
                GamePreparationOverlay(
                    state = phaseState,
                    localSeatId = "p1",
                    isPassAndPlay = true,
                    isHostOrLocal = true,
                    isPersian = persianMode,
                    onRollDie = {},
                    onRollAllRemaining = { rolledAll = true },
                    onPickColor = { seatId, cIdx -> pickedColor = seatId to cIdx },
                    onLaunchMatch = { launched = true },
                    onCancel = {},
                )
            }
        }

        // COLOR_DRAFT (English Dark Landscape): split view, all 6 Risk swatches + ladder visible simultaneously
        composeRule.onNodeWithTag("prep_landscape_split").assertIsDisplayed()
        composeRule.onNodeWithTag("prep_overlay_list").assertIsDisplayed()
        for (cIdx in 0..5) {
            composeRule.onNodeWithTag("prep_color_option_$cIdx").assertIsDisplayed().assertIsEnabled()
        }
        composeRule.onNodeWithTag("prep_color_option_4").performClick()
        composeRule.runOnIdle { assertEquals("p1" to 4, pickedColor) }

        // COLOR_DRAFT (Persian Light Landscape): all 6 swatches still displayed & clickable
        composeRule.runOnIdle { persianMode = true }
        for (cIdx in 0..5) {
            composeRule.onNodeWithTag("prep_color_option_$cIdx").assertIsDisplayed()
        }

        // DICE_ROLL_OFF (Landscape): Roll All Remaining CTA stays visible without vertical scrolling
        composeRule.runOnIdle { phaseState = rollInitial }
        composeRule.onNodeWithTag("prep_landscape_split").assertIsDisplayed()
        composeRule.onNodeWithTag("prep_roll_all_btn").assertIsDisplayed().performClick()
        assertTrue(rolledAll)

        // ORDER_REVEAL (Landscape): Start Match CTA stays visible simultaneously with turn order list
        composeRule.runOnIdle { phaseState = revealState }
        composeRule.onNodeWithTag("prep_landscape_split").assertIsDisplayed()
        composeRule.onNodeWithTag("prep_launch_match_btn").assertIsDisplayed().performClick()
        assertTrue(launched)
    }
}
