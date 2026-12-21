package com.example.games.catan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.audio.BoardSfx
import com.example.core.theme.GuildHallTheme
import com.example.games.catan.engine.CatanAudioCueDetector
import com.example.games.catan.engine.CatanBoardTopology
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.engine.CatanSeatSpec
import com.example.games.catan.engine.CatanSmartBotEngine
import com.example.games.catan.model.CatanAction
import com.example.games.catan.model.CatanBoardPreset
import com.example.games.catan.model.CatanBuildingKind
import com.example.games.catan.model.CatanDevCard
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanEdgeRoad
import com.example.games.catan.model.CatanHarborType
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanRulesConfig
import com.example.games.catan.model.CatanStateCodec
import com.example.games.catan.model.CatanTerrain
import com.example.games.catan.model.CatanVertexBuilding
import com.example.games.catan.ui.screens.CatanMatchWorkspaceScreen
import com.example.games.catan.viewmodel.CatanTradeDraft
import com.example.games.catan.viewmodel.CatanTradeTab
import com.example.games.catan.viewmodel.CatanUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w840dp-h412dp-land-xhdpi")
class CatanEngineAndUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleSeats(count: Int = 4, bots: Boolean = false): List<CatanSeatSpec> = List(count) { idx ->
        CatanSeatSpec(
            id = "p${idx + 1}",
            name = "Settler ${idx + 1}",
            avatarId = idx,
            colorIndex = idx,
            isBot = bots,
        )
    }

    @Test
    fun topologyHasExact19Hexes54Vertices72Edges9HarborsAndFairNumbers() {
        assertEquals(19, CatanBoardTopology.hexSpecs.size)
        assertEquals(54, CatanBoardTopology.vertexSpecs.size)
        assertEquals(72, CatanBoardTopology.edgeSpecs.size)
        assertEquals(9, CatanBoardTopology.harborAnchors.size)

        val (beginnerHexes, beginnerHarbors) = CatanBoardTopology.generateBoard(CatanBoardPreset.BEGINNER_FIXED, Random(1L))
        assertEquals(19, beginnerHexes.size)
        assertEquals(9, beginnerHarbors.size)
        assertEquals(1, beginnerHexes.count { it.terrain == CatanTerrain.DESERT })
        assertEquals(18, beginnerHexes.count { it.numberToken != null })

        // Verify multiple random-balanced boards never place 6/8 adjacent
        for (seed in 10L..25L) {
            val (hexes, harbors) = CatanBoardTopology.generateBoard(CatanBoardPreset.RANDOM_BALANCED, Random(seed))
            assertEquals(19, hexes.size)
            assertEquals(9, harbors.size)
            val redHexes = hexes.filter { it.numberToken == 6 || it.numberToken == 8 }
            assertEquals(4, redHexes.size)
            for (i in redHexes.indices) {
                for (j in i + 1 until redHexes.size) {
                    val a = redHexes[i]
                    val b = redHexes[j]
                    val dist = (abs(a.q - b.q) + abs(a.r - b.r) + abs((a.q + a.r) - (b.q + b.r))) / 2
                    assertTrue("Red tokens 6/8 must never be adjacent on seed $seed", dist > 1)
                }
            }
        }
    }

    @Test
    fun snakeSetupGrantsSecondSettlementResourcesAndEnforcesDistanceRule() {
        var state = CatanEngine.createMatch(
            seats = sampleSeats(3),
            rules = CatanRulesConfig(boardPreset = CatanBoardPreset.BEGINNER_FIXED),
            seed = 123L,
        )
        assertEquals(CatanPhase.SETUP_SETTLEMENT_1, state.phase)
        assertEquals("p1", state.activePlayer.id)

        val v1 = CatanEngine.legalSetupSettlementVertices(state).first()
        state = CatanEngine.applyAction(state, CatanAction.PlaceSetupSettlement("p1", v1)).getOrThrow()
        assertEquals(CatanPhase.SETUP_ROAD_1, state.phase)
        val neighborsOfV1 = CatanBoardTopology.vertexSpecs[v1].adjacentVertexIds.toSet()

        val e1 = CatanEngine.legalSetupRoadEdges(state).first()
        state = CatanEngine.applyAction(state, CatanAction.PlaceSetupRoad("p1", e1)).getOrThrow()
        assertEquals("p2", state.activePlayer.id)
        val legalForP2 = CatanEngine.legalSetupSettlementVertices(state)
        assertTrue(neighborsOfV1.none { it in legalForP2 })

        // Complete all remaining setup placements using bot helper
        val botStateSetup = state.copy(players = state.players.map { it.copy(isBot = true) })
        var cur = botStateSetup
        var guard = 0
        while (cur.phase != CatanPhase.PRE_ROLL && guard < 30) {
            val action = CatanSmartBotEngine.nextAction(cur)!!
            cur = CatanEngine.applyAction(cur, action).getOrThrow()
            guard++
        }
        assertEquals(CatanPhase.PRE_ROLL, cur.phase)
        assertEquals("p1", cur.activePlayer.id)
        cur.players.forEach { p ->
            assertEquals(2, cur.buildings.values.count { it.ownerId == p.id })
            assertEquals(2, cur.roads.values.count { it.ownerId == p.id })
            assertTrue("Player ${p.id} should receive starting resources", p.totalResourceCount() >= 1)
        }
    }

    @Test
    fun longestRoadCalculatesDfsAndBreaksWhenRivalBuildsSettlementOnPath() {
        val base = CatanEngine.createMatch(
            seats = sampleSeats(3),
            rules = CatanRulesConfig(boardPreset = CatanBoardPreset.BEGINNER_FIXED),
            seed = 77L,
        )
        // Find a true simple path of 6 edges (7 distinct vertices) via DFS
        fun findSimplePath(v: Int, targetEdges: Int, visited: Set<Int>): Pair<List<Int>, List<Int>>? {
            if (targetEdges == 0) return listOf(v) to emptyList()
            for (edge in CatanBoardTopology.edgeSpecs) {
                val nxt = when {
                    edge.vertexA == v -> edge.vertexB
                    edge.vertexB == v -> edge.vertexA
                    else -> continue
                }
                if (nxt in visited) continue
                val sub = findSimplePath(nxt, targetEdges - 1, visited + nxt)
                if (sub != null) {
                    return (listOf(v) + sub.first) to (listOf(edge.edgeId) + sub.second)
                }
            }
            return null
        }

        val (pathVertices, pathEdges) = requireNotNull(findSimplePath(0, 6, setOf(0)))
        val withRoads = base.copy(roads = pathEdges.associateWith { CatanEdgeRoad(it, "p1") })
        assertEquals(6, CatanEngine.longestRoadLengthForPlayer(withRoads, "p1"))

        val splitVertex = pathVertices[3]
        val splitState = withRoads.copy(
            buildings = mapOf(splitVertex to CatanVertexBuilding(splitVertex, "p2", CatanBuildingKind.SETTLEMENT)),
        )
        assertEquals(3, CatanEngine.longestRoadLengthForPlayer(splitState, "p1"))
    }

    @Test
    fun friendlyRobberProtectsPlayersWithFewerThanThreeVisibleVp() {
        var state = CatanEngine.createMatch(
            seats = sampleSeats(3),
            rules = CatanRulesConfig(boardPreset = CatanBoardPreset.BEGINNER_FIXED, friendlyRobber = true),
            seed = 42L,
        )
        val hex0 = state.hexes.first { it.terrain != CatanTerrain.DESERT }
        val neighbors0 = CatanBoardTopology.hexNeighbors[hex0.hexId].orEmpty().toSet()
        val hex1 = state.hexes.first {
            it.terrain != CatanTerrain.DESERT && it.hexId != hex0.hexId && it.hexId !in neighbors0
        }
        val h0Verts = CatanBoardTopology.hexSpecs[hex0.hexId].vertexIds
        val h1Verts = CatanBoardTopology.hexSpecs[hex1.hexId].vertexIds
        state = state.copy(
            phase = CatanPhase.MOVE_ROBBER,
            activePlayerIndex = 0,
            buildings = mapOf(
                h0Verts[0] to CatanVertexBuilding(h0Verts[0], "p2", CatanBuildingKind.SETTLEMENT),
                h0Verts[2] to CatanVertexBuilding(h0Verts[2], "p2", CatanBuildingKind.SETTLEMENT),
                h1Verts[0] to CatanVertexBuilding(h1Verts[0], "p3", CatanBuildingKind.CITY),
                h1Verts[2] to CatanVertexBuilding(h1Verts[2], "p3", CatanBuildingKind.CITY),
            ),
        )
        val legalRobberHexes = CatanEngine.legalRobberHexIds(state, "p1")
        assertFalse("Friendly Robber must forbid placing robber on hex with only <3 VP rival", hex0.hexId in legalRobberHexes)
        assertTrue("Friendly Robber must allow placing robber on hex with >=3 VP rival", hex1.hexId in legalRobberHexes)
    }

    @Test
    fun devCardsLargestArmyAndMaritimeHarborTradeWorkDeterministically() {
        var state = CatanEngine.createMatch(
            seats = sampleSeats(3),
            rules = CatanRulesConfig(boardPreset = CatanBoardPreset.BEGINNER_FIXED),
            seed = 55L,
        )
        val brickHarbor = state.harbors.first { it.type.resource() == CatanResource.BRICK }
        val harborVertex = brickHarbor.vertexA
        val p1 = state.players[0].copy(
            resources = mapOf(
                CatanResource.BRICK to 2,
                CatanResource.LUMBER to 1,
                CatanResource.WOOL to 1,
                CatanResource.GRAIN to 1,
                CatanResource.ORE to 1,
            ),
            devCards = listOf(
                CatanDevCard("k1", CatanDevCardType.KNIGHT, boughtOnTurn = 1),
                CatanDevCard("y1", CatanDevCardType.YEAR_OF_PLENTY, boughtOnTurn = 1),
                CatanDevCard("m1", CatanDevCardType.MONOPOLY, boughtOnTurn = 1),
            ),
            knightsPlayed = 2,
        )
        val p2 = state.players[1].copy(resources = mapOf(CatanResource.ORE to 3))
        state = state.copy(
            phase = CatanPhase.MAIN_TURN,
            turnNumber = 4,
            activePlayerIndex = 0,
            players = listOf(p1, p2, state.players[2]),
            buildings = mapOf(harborVertex to CatanVertexBuilding(harborVertex, "p1", CatanBuildingKind.SETTLEMENT)),
        )

        // 1. Verify 2:1 Brick harbor trade ratio
        assertEquals(2, CatanEngine.bestMaritimeRate(state, "p1", CatanResource.BRICK))
        assertEquals(4, CatanEngine.bestMaritimeRate(state, "p1", CatanResource.ORE))
        val afterTrade = CatanEngine.applyAction(
            state,
            CatanAction.MaritimeTrade("p1", giveResource = CatanResource.BRICK, receiveResource = CatanResource.ORE),
        ).getOrThrow()
        assertEquals(0, afterTrade.playerById("p1")!!.resourceCount(CatanResource.BRICK))
        assertEquals(2, afterTrade.playerById("p1")!!.resourceCount(CatanResource.ORE))
        assertEquals(1, afterTrade.playerById("p1")!!.tradesCompleted)

        // 2. Verify Knight unlocks Largest Army (3rd knight) and transitions to MOVE_ROBBER
        val afterKnight = CatanEngine.applyAction(afterTrade, CatanAction.PlayKnight("p1")).getOrThrow()
        assertEquals(CatanPhase.MOVE_ROBBER, afterKnight.phase)
        assertEquals("p1", afterKnight.largestArmyHolderId)
        assertEquals(3, afterKnight.playerById("p1")!!.knightsPlayed)

        // 3. Verify Monopoly claims all Ore from rivals
        val beforeMonopoly = state.copy(devCardPlayedThisTurn = false)
        val afterMonopoly = CatanEngine.applyAction(beforeMonopoly, CatanAction.PlayMonopoly("p1", CatanResource.ORE)).getOrThrow()
        assertEquals(4, afterMonopoly.playerById("p1")!!.resourceCount(CatanResource.ORE))
        assertEquals(0, afterMonopoly.playerById("p2")!!.resourceCount(CatanResource.ORE))

        // 4. Verify audio cues & Moshi JSON codec round-trip (state + actions)
        val tradeCues = CatanAudioCueDetector.detectCues(state, afterTrade)
        assertTrue(tradeCues.any { it.sfx == BoardSfx.CATAN_HARBOR_TRADE })

        val encoded = CatanStateCodec.encodeState(afterMonopoly)
        val decoded = CatanStateCodec.decodeState(encoded)
        assertNotNull(decoded)
        assertEquals(afterMonopoly.matchId, decoded!!.matchId)
        assertEquals(afterMonopoly.players.size, decoded.players.size)
        assertEquals(afterMonopoly.buildings, decoded.buildings)

        val encodedAct = CatanStateCodec.encodeAction(CatanAction.MaritimeTrade("p1", CatanResource.BRICK, CatanResource.ORE))
        val decodedAct = CatanStateCodec.decodeAction(encodedAct)
        assertEquals(CatanAction.MaritimeTrade("p1", CatanResource.BRICK, CatanResource.ORE), decodedAct)
    }

    @Test
    fun fullFourPlayerSmartBotMatchCompletesCleanlyToGameOver() {
        var state = CatanEngine.createMatch(
            seats = sampleSeats(4, bots = true),
            rules = CatanRulesConfig(
                boardPreset = CatanBoardPreset.RANDOM_BALANCED,
                targetVictoryPoints = 8,
            ),
            matchId = "catan_bot_sim_4p",
            seed = 2026L,
        )
        var steps = 0
        while (state.phase != CatanPhase.GAME_OVER && steps < 4500) {
            val action = CatanSmartBotEngine.nextAction(state)
                ?: error("Smart Bot stalled at turn ${state.turnNumber}, phase=${state.phase}")
            state = CatanEngine.applyAction(state, action).getOrThrow()
            steps++
        }
        assertEquals("4-player bot match should finish cleanly", CatanPhase.GAME_OVER, state.phase)
        assertNotNull(state.winnerId)
        assertTrue(state.totalVictoryPoints(state.winnerId!!) >= 8)
    }

    @Test
    fun landscapeWorkspaceRendersIslandHudBuildRailAndSlideOutTradeDrawer() {
        var state = CatanEngine.createMatch(
            seats = sampleSeats(4, bots = true),
            rules = CatanRulesConfig(boardPreset = CatanBoardPreset.BEGINNER_FIXED),
            seed = 314L,
        )
        var guard = 0
        while (state.phase != CatanPhase.PRE_ROLL && guard < 40) {
            val action = CatanSmartBotEngine.nextAction(state)!!
            state = CatanEngine.applyAction(state, action).getOrThrow()
            guard++
        }
        state = state.copy(
            phase = CatanPhase.MAIN_TURN,
            players = state.players.mapIndexed { idx, p -> if (idx == 0) p.copy(isBot = false) else p },
        )

        val tradeOpenState = androidx.compose.runtime.mutableStateOf(false)
        val baseUiState = CatanUiState(
            localPlayerId = "p1",
            viewingPlayerId = "p1",
            matchState = state,
        )

        composeRule.setContent {
            GuildHallTheme {
                CatanMatchWorkspaceScreen(
                    uiState = baseUiState.copy(tradeDraft = CatanTradeDraft(open = tradeOpenState.value)),
                    soundEnabled = true,
                    unreadChatCount = 0,
                    onToggleSound = {},
                    onOpenOnlineChat = {},
                    onVertexTapped = {},
                    onEdgeTapped = {},
                    onHexTapped = {},
                    onRollDice = {},
                    onEndTurn = {},
                    onSelectBuildTool = {},
                    onBuyDevCard = {},
                    onOpenTradeDrawer = { tradeOpenState.value = true },
                    onCloseTradeDrawer = { tradeOpenState.value = false },
                    onSelectTradeTab = {},
                    onSelectTradeTarget = {},
                    onAdjustOffering = { _, _ -> },
                    onAdjustRequesting = { _, _ -> },
                    onSubmitPlayerTrade = {},
                    onSelectMaritimeGive = {},
                    onSelectMaritimeReceive = {},
                    onExecuteMaritimeTrade = {},
                    onRespondTrade = { _, _ -> },
                    onFinalizeTrade = {},
                    onCancelTrade = {},
                    onSetShowDevCards = {},
                    onPlayKnight = {},
                    onPlayRoadBuilding = {},
                    onOpenDevPrompt = {},
                    onPlayYearOfPlenty = { _, _ -> },
                    onPlayMonopoly = {},
                    onDismissDevReveal = {},
                    onConfirmDiscard = {},
                    onStealVictim = {},
                    onDismissHandoff = {},
                    onSetShowLogs = {},
                    onSetShowRules = {},
                    onSetShowBuildCosts = {},
                    onClearError = {},
                    onPlayAgain = {},
                    onLeaveTable = {},
                )
            }
        }

        composeRule.onNodeWithTag("catan_match_workspace").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_landscape_top_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_island_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_right_command_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_open_trade_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(tradeOpenState.value)
        composeRule.onNodeWithTag("catan_trade_drawer").assertIsDisplayed()
    }

    @Test
    fun harborTwoForOneAndThreeForOneMechanicsAndMaritimeFleetDrawerWorkEndToEnd() {
        var state = CatanEngine.createMatch(
            seats = sampleSeats(3, bots = false),
            rules = CatanRulesConfig(boardPreset = CatanBoardPreset.BEGINNER_FIXED),
            seed = 777L,
        )
        val genericHarbor = state.harbors.first { it.type == CatanHarborType.GENERIC_3_1 }
        val lumberHarbor = state.harbors.first { it.type == CatanHarborType.LUMBER_2_1 }

        // Initially no harbors unlocked -> 4:1 inland bank
        assertTrue(CatanEngine.unlockedHarborsForPlayer(state, "p1").isEmpty())
        assertEquals(4, CatanEngine.bestMaritimeRate(state, "p1", CatanResource.LUMBER))
        assertEquals(4, CatanEngine.bestMaritimeRate(state, "p1", CatanResource.BRICK))

        // Settle on a 3:1 Generic Harbor + 2:1 Lumber Specialty Harbor and give resources
        state = state.copy(
            phase = CatanPhase.MAIN_TURN,
            buildings = mapOf(
                genericHarbor.vertexA to CatanVertexBuilding(genericHarbor.vertexA, "p1", CatanBuildingKind.SETTLEMENT),
                lumberHarbor.vertexB to CatanVertexBuilding(lumberHarbor.vertexB, "p1", CatanBuildingKind.CITY),
            ),
            players = state.players.map { p ->
                if (p.id == "p1") {
                    p.copy(
                        resources = mapOf(
                            CatanResource.LUMBER to 2,
                            CatanResource.BRICK to 3,
                            CatanResource.WOOL to 1,
                            CatanResource.GRAIN to 0,
                            CatanResource.ORE to 0,
                        ),
                    )
                } else p
            },
        )

        val unlocked = CatanEngine.unlockedHarborsForPlayer(state, "p1")
        assertEquals(2, unlocked.size)
        assertEquals(listOf("p1"), CatanEngine.harborOwners(state, lumberHarbor).map { it.id })
        assertTrue(CatanEngine.canTradeAtHarbor(state, "p1", lumberHarbor))
        assertTrue(CatanEngine.canTradeAtHarbor(state, "p1", genericHarbor))

        val lumberOffer = CatanEngine.bestMaritimeOffer(state, "p1", CatanResource.LUMBER)
        assertEquals(2, lumberOffer.rate)
        assertTrue(lumberOffer.isSpecialtyPort)
        assertTrue(lumberOffer.canAfford)

        val brickOffer = CatanEngine.bestMaritimeOffer(state, "p1", CatanResource.BRICK)
        assertEquals(3, brickOffer.rate)
        assertTrue(brickOffer.isGenericPort)
        assertTrue(brickOffer.canAfford)

        // Execute 2:1 Lumber -> Ore trade
        val afterTwoForOne = CatanEngine.applyAction(
            state,
            CatanAction.MaritimeTrade("p1", CatanResource.LUMBER, CatanResource.ORE),
        ).getOrThrow()
        assertEquals(0, afterTwoForOne.playerById("p1")!!.resourceCount(CatanResource.LUMBER))
        assertEquals(1, afterTwoForOne.playerById("p1")!!.resourceCount(CatanResource.ORE))

        // Execute 3:1 Brick -> Grain trade via Generic 3:1 Harbor
        val afterThreeForOne = CatanEngine.applyAction(
            afterTwoForOne,
            CatanAction.MaritimeTrade("p1", CatanResource.BRICK, CatanResource.GRAIN),
        ).getOrThrow()
        assertEquals(0, afterThreeForOne.playerById("p1")!!.resourceCount(CatanResource.BRICK))
        assertEquals(1, afterThreeForOne.playerById("p1")!!.resourceCount(CatanResource.GRAIN))

        // Verify Trade Drawer Maritime Bank & Ports Fleet Strip renders docked trade ship chips
        var executed = false
        composeRule.setContent {
            GuildHallTheme {
                com.example.games.catan.ui.components.CatanTradeDrawer(
                    state = state,
                    actor = state.playerById("p1")!!,
                    draft = CatanTradeDraft(
                        open = true,
                        tab = CatanTradeTab.MARITIME_BANK,
                        maritimeGive = CatanResource.LUMBER,
                        maritimeReceive = CatanResource.ORE,
                    ),
                    isPersian = false,
                    onClose = {},
                    onSelectTab = {},
                    onSelectTarget = {},
                    onAdjustOffering = { _, _ -> },
                    onAdjustRequesting = { _, _ -> },
                    onSubmitPlayerTrade = {},
                    onSelectMaritimeGive = {},
                    onSelectMaritimeReceive = {},
                    onExecuteMaritimeTrade = { executed = true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catan_maritime_fleet_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_harbor_ship_chip_${lumberHarbor.harborId}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("catan_harbor_ship_chip_${genericHarbor.harborId}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("catan_maritime_execute_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(executed)
    }

    @Test
    fun vintageParchmentVictoryModalDisplaysResourceBreakdownChartsAndMvpPlayerStats() {
        var state = CatanEngine.createMatch(
            seats = sampleSeats(4, bots = true),
            rules = CatanRulesConfig(
                boardPreset = CatanBoardPreset.RANDOM_BALANCED,
                targetVictoryPoints = 8,
            ),
            matchId = "catan_victory_parchment_test",
            seed = 2026L,
        )
        var steps = 0
        while (state.phase != CatanPhase.GAME_OVER && steps < 4500) {
            val action = CatanSmartBotEngine.nextAction(state)!!
            state = CatanEngine.applyAction(state, action).getOrThrow()
            steps++
        }
        assertEquals(CatanPhase.GAME_OVER, state.phase)

        // Verify per-resource harvested totals accumulated and survive CatanStateCodec round-trip
        val totalByResource = state.players.sumOf { it.harvestedByResource.values.sum() }
        assertTrue("Match must track per-resource harvested totals", totalByResource > 0)
        val encoded = CatanStateCodec.encodeState(state)
        val decoded = CatanStateCodec.decodeState(encoded)
        assertNotNull(decoded)
        assertEquals(state.players.first().harvestedByResource, decoded!!.players.first().harvestedByResource)

        val report = com.example.games.catan.engine.CatanMatchAnalytics.buildReport(state)
        assertTrue("Island harvest breakdown should be positive", report.totalIslandHarvested > 0)
        assertTrue("MVP awards should be populated", report.mvpAwards.isNotEmpty())

        var playAgainClicked = false
        var exitClicked = false
        composeRule.setContent {
            GuildHallTheme {
                com.example.games.catan.ui.components.CatanVictoryOverlay(
                    state = state,
                    isPersian = false,
                    onPlayAgain = { playAgainClicked = true },
                    onExitToHub = { exitClicked = true },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("catan_victory_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_victory_resource_chart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("catan_victory_vp_ledger").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("catan_victory_mvp_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("catan_victory_standings").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("catan_victory_play_again_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(playAgainClicked)
        composeRule.onNodeWithTag("catan_victory_exit_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(exitClicked)
    }

    @Test
    fun extendedFiveToSixPlayerIslandHas30Hexes11Harbors34DevCardsAndCompletesBotSim() {
        val state = CatanEngine.createMatch(
            seats = sampleSeats(6, bots = true),
            rules = CatanRulesConfig(
                boardPreset = CatanBoardPreset.RANDOM_BALANCED,
                targetVictoryPoints = 8,
                harborMasterEnabled = true,
                goldHexesEnabled = true,
            ),
            matchId = "catan_6p_extended_sim",
            seed = 9001L,
        )
        assertEquals(30, state.hexes.size)
        assertEquals(11, state.harbors.size)
        assertEquals(34, state.devDeck.size)
        assertEquals(6, state.players.size)
        assertTrue("Extended board with Gold Hexes enabled should include Gold River hexes", state.hexes.any { it.terrain == CatanTerrain.GOLD_RIVER })

        val graph = CatanBoardTopology.forState(state)
        assertTrue(graph.isExtended5To6)
        assertEquals(30, graph.hexSpecs.size)
        assertEquals(24, CatanEngine.bankRemaining(state, CatanResource.LUMBER))

        var cur = state
        var steps = 0
        while (cur.phase != CatanPhase.GAME_OVER && steps < 7000) {
            val action = CatanSmartBotEngine.nextAction(cur)
                ?: error("6P Smart Bot stalled at turn ${cur.turnNumber}, phase=${cur.phase}")
            cur = CatanEngine.applyAction(cur, action).getOrThrow()
            steps++
        }
        assertEquals("6-player extended island bot match should finish cleanly", CatanPhase.GAME_OVER, cur.phase)
        assertNotNull(cur.winnerId)
        assertTrue("Dice roll history should accumulate during match", cur.diceRollHistory.isNotEmpty())
    }

    @Test
    fun harborMasterGoldRiverSetupUndoCounterOfferAndAnalyticsWorkEndToEnd() {
        // 1. Setup Undo in Round 1 and Round 2 (including starting-resource rollback)
        var state = CatanEngine.createMatch(
            seats = sampleSeats(3, bots = false),
            rules = CatanRulesConfig(
                boardPreset = CatanBoardPreset.BEGINNER_FIXED,
                harborMasterEnabled = true,
                goldHexesEnabled = true,
            ),
            matchId = "catan_tactical_upgrades_test",
            seed = 404L,
        )
        val v1 = CatanEngine.legalSetupSettlementVertices(state).first()
        val afterPlace1 = CatanEngine.applyAction(state, CatanAction.PlaceSetupSettlement("p1", v1)).getOrThrow()
        assertEquals(CatanPhase.SETUP_ROAD_1, afterPlace1.phase)
        assertNotNull(afterPlace1.lastSetupSnapshot)
        val afterUndo1 = CatanEngine.applyAction(afterPlace1, CatanAction.UndoSetupSettlement("p1")).getOrThrow()
        assertEquals(CatanPhase.SETUP_SETTLEMENT_1, afterUndo1.phase)
        assertFalse("Undone settlement must be removed", v1 in afterUndo1.buildings)

        // Advance to SETUP_SETTLEMENT_2 for p3, place, verify starting resources rolled back on undo
        var cur = afterUndo1
        val setupOrder = listOf("p1", "p2", "p3")
        for (pid in setupOrder) {
            val sv = CatanEngine.legalSetupSettlementVertices(cur).first()
            cur = CatanEngine.applyAction(cur, CatanAction.PlaceSetupSettlement(pid, sv)).getOrThrow()
            val se = CatanEngine.legalSetupRoadEdges(cur).first()
            cur = CatanEngine.applyAction(cur, CatanAction.PlaceSetupRoad(pid, se)).getOrThrow()
        }
        assertEquals(CatanPhase.SETUP_SETTLEMENT_2, cur.phase)
        assertEquals("p3", cur.activePlayer.id)
        val v2 = CatanEngine.legalSetupSettlementVertices(cur).first { vid ->
            CatanBoardTopology.vertexSpecs[vid].adjacentHexIds.any { cur.hexes[it].terrain.produces() != null }
        }
        val beforeRes = cur.playerById("p3")!!.totalResourceCount()
        val afterPlace2 = CatanEngine.applyAction(cur, CatanAction.PlaceSetupSettlement("p3", v2)).getOrThrow()
        assertTrue(afterPlace2.playerById("p3")!!.totalResourceCount() > beforeRes)
        val afterUndo2 = CatanEngine.applyAction(afterPlace2, CatanAction.UndoSetupSettlement("p3")).getOrThrow()
        assertEquals(CatanPhase.SETUP_SETTLEMENT_2, afterUndo2.phase)
        assertEquals(beforeRes, afterUndo2.playerById("p3")!!.totalResourceCount())

        // 2. Harbor Master (+2 VP at 3 points, stolen at 4 points)
        val h0 = state.harbors[0]
        val h1 = state.harbors[1]
        val h2 = state.harbors[2]
        val h3 = state.harbors[3]
        var hmState = state.copy(
            phase = CatanPhase.MAIN_TURN,
            buildings = mapOf(
                h0.vertexA to CatanVertexBuilding(h0.vertexA, "p1", CatanBuildingKind.CITY), // 2 pts
                h1.vertexA to CatanVertexBuilding(h1.vertexA, "p1", CatanBuildingKind.SETTLEMENT), // +1 = 3 pts
            ),
            players = state.players.map {
                if (it.id == "p1") it.copy(resources = mapOf(CatanResource.LUMBER to 2, CatanResource.BRICK to 2, CatanResource.WOOL to 2, CatanResource.GRAIN to 2, CatanResource.ORE to 3))
                else it
            },
        )
        // Trigger Harbor Master recalculation via upgrading a harbor settlement to a city
        assertEquals(3, CatanEngine.harborMasterPointsForPlayer(hmState, "p1"))
        val upgradedHm = CatanEngine.applyAction(hmState, CatanAction.UpgradeCity("p1", h1.vertexA)).getOrThrow()
        assertEquals("p1", upgradedHm.harborMasterHolderId)
        assertEquals(4, upgradedHm.harborMasterPoints)
        assertEquals(6, upgradedHm.visibleVictoryPoints("p1")) // 2 cities (4 VP) + Harbor Master (+2 VP)

        // 3. Gold River Hex harvest + ClaimGoldResources
        val goldHex = state.hexes.first { it.terrain == CatanTerrain.GOLD_RIVER && it.numberToken != null }
        val goldVert = CatanBoardTopology.hexSpecs[goldHex.hexId].vertexIds.first()
        val targetSum = goldHex.numberToken!!
        val d1 = (targetSum / 2).coerceIn(1, 6)
        val d2 = (targetSum - d1).coerceIn(1, 6)
        val goldReady = state.copy(
            phase = CatanPhase.PRE_ROLL,
            robberHexId = state.hexes.first { it.hexId != goldHex.hexId }.hexId,
            buildings = mapOf(goldVert to CatanVertexBuilding(goldVert, "p1", CatanBuildingKind.CITY)),
        )
        val afterGoldRoll = CatanEngine.applyAction(goldReady, CatanAction.RollDice("p1", d1, d2)).getOrThrow()
        assertEquals(CatanPhase.GOLD_HARVEST_CHOICE, afterGoldRoll.phase)
        assertEquals(2, afterGoldRoll.pendingGoldPicks["p1"])
        assertEquals(listOf(targetSum), afterGoldRoll.diceRollHistory)
        val afterGoldClaim = CatanEngine.applyAction(
            afterGoldRoll,
            CatanAction.ClaimGoldResources("p1", mapOf(CatanResource.ORE to 1, CatanResource.GRAIN to 1)),
        ).getOrThrow()
        assertEquals(CatanPhase.MAIN_TURN, afterGoldClaim.phase)
        assertEquals(1, afterGoldClaim.playerById("p1")!!.resourceCount(CatanResource.ORE))
        assertEquals(1, afterGoldClaim.playerById("p1")!!.resourceCount(CatanResource.GRAIN))

        // 4. Counter-Offer trade role reversal + codec round-trip
        val tradeReady = state.copy(
            phase = CatanPhase.MAIN_TURN,
            players = listOf(
                state.players[0].copy(resources = mapOf(CatanResource.LUMBER to 2, CatanResource.BRICK to 1)),
                state.players[1].copy(resources = mapOf(CatanResource.ORE to 2, CatanResource.WOOL to 1)),
                state.players[2],
            ),
        )
        val proposed = CatanEngine.applyAction(
            tradeReady,
            CatanAction.ProposeTrade(
                actorId = "p1",
                targetPlayerId = "p2",
                offering = mapOf(CatanResource.LUMBER to 1),
                requesting = mapOf(CatanResource.ORE to 1),
            ),
        ).getOrThrow()
        val origTradeId = proposed.activeTrade!!.id
        val countered = CatanEngine.applyAction(
            proposed,
            CatanAction.CounterTrade(
                actorId = "p2",
                tradeId = origTradeId,
                offering = mapOf(CatanResource.ORE to 1),
                requesting = mapOf(CatanResource.LUMBER to 2),
            ),
        ).getOrThrow()
        assertNotNull(countered.activeTrade)
        assertTrue(countered.activeTrade!!.isCounterOffer)
        assertEquals("p2", countered.activeTrade!!.proposerId)
        assertEquals("p1", countered.activeTrade!!.targetPlayerId)

        // 5. Production Forecast & Longest Road chain & State/Action Codec round-trip
        val forecast = CatanEngine.computeProductionForecast(afterGoldClaim, "p1")
        assertTrue(
            "Production forecast expected cards/roll should be > 0",
            forecast.totalPips > 0 && (forecast.expectedPerRoll.values.sum() + forecast.expectedGoldPerRoll) > 0f,
        )
        val encodedState = CatanStateCodec.encodeState(countered)
        val decodedState = CatanStateCodec.decodeState(encodedState)
        assertNotNull(decodedState)
        assertEquals(countered.activeTrade?.isCounterOffer, decodedState!!.activeTrade?.isCounterOffer)
        assertEquals(countered.rules.harborMasterEnabled, decodedState.rules.harborMasterEnabled)
        assertEquals(countered.rules.goldHexesEnabled, decodedState.rules.goldHexesEnabled)
        assertEquals(
            CatanAction.UndoSetupSettlement("p1"),
            CatanStateCodec.decodeAction(CatanStateCodec.encodeAction(CatanAction.UndoSetupSettlement("p1"))),
        )
        assertEquals(
            CatanAction.ClaimGoldResources("p1", mapOf(CatanResource.ORE to 2)),
            CatanStateCodec.decodeAction(CatanStateCodec.encodeAction(CatanAction.ClaimGoldResources("p1", mapOf(CatanResource.ORE to 2)))),
        )
        assertEquals(
            CatanAction.CounterTrade("p2", "t1", mapOf(CatanResource.ORE to 1), mapOf(CatanResource.LUMBER to 2)),
            CatanStateCodec.decodeAction(CatanStateCodec.encodeAction(CatanAction.CounterTrade("p2", "t1", mapOf(CatanResource.ORE to 1), mapOf(CatanResource.LUMBER to 2)))),
        )
    }

    @Test
    fun tacticalAnalyticsDialogAndPinConfirmBarRenderCleanly() {
        var state = CatanEngine.createMatch(
            seats = sampleSeats(4, bots = false),
            rules = CatanRulesConfig(boardPreset = CatanBoardPreset.BEGINNER_FIXED, harborMasterEnabled = true, goldHexesEnabled = true),
            seed = 808L,
        )
        val v1 = CatanEngine.legalSetupSettlementVertices(state).first()
        state = CatanEngine.applyAction(state, CatanAction.PlaceSetupSettlement("p1", v1)).getOrThrow()

        var confirmed = false
        composeRule.setContent {
            GuildHallTheme {
                CatanMatchWorkspaceScreen(
                    uiState = CatanUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        matchState = state,
                        showPipHeatmap = true,
                        showTacticalStatsSheet = true,
                        pendingBoardPin = com.example.games.catan.viewmodel.CatanBoardPin.Edge(
                            CatanEngine.legalSetupRoadEdges(state).first(),
                        ),
                    ),
                    soundEnabled = true,
                    unreadChatCount = 0,
                    onToggleSound = {},
                    onOpenOnlineChat = {},
                    onVertexTapped = {},
                    onEdgeTapped = {},
                    onHexTapped = {},
                    onRollDice = {},
                    onEndTurn = {},
                    onSelectBuildTool = {},
                    onBuyDevCard = {},
                    onOpenTradeDrawer = {},
                    onCloseTradeDrawer = {},
                    onSelectTradeTab = {},
                    onSelectTradeTarget = {},
                    onAdjustOffering = { _, _ -> },
                    onAdjustRequesting = { _, _ -> },
                    onSubmitPlayerTrade = {},
                    onSelectMaritimeGive = {},
                    onSelectMaritimeReceive = {},
                    onExecuteMaritimeTrade = {},
                    onRespondTrade = { _, _ -> },
                    onFinalizeTrade = {},
                    onCancelTrade = {},
                    onSetShowDevCards = {},
                    onPlayKnight = {},
                    onPlayRoadBuilding = {},
                    onOpenDevPrompt = {},
                    onPlayYearOfPlenty = { _, _ -> },
                    onPlayMonopoly = {},
                    onDismissDevReveal = {},
                    onConfirmDiscard = {},
                    onStealVictim = {},
                    onDismissHandoff = {},
                    onSetShowLogs = {},
                    onSetShowRules = {},
                    onSetShowBuildCosts = {},
                    onClearError = {},
                    onPlayAgain = {},
                    onLeaveTable = {},
                    onConfirmBoardPin = { confirmed = true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catan_tactical_analytics_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_production_forecast_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("catan_analytics_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catan_dice_histogram_chart").assertIsDisplayed()
    }
}


