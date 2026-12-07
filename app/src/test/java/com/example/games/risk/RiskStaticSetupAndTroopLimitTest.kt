package com.example.games.risk

import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.risk.engine.RiskBotAi
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskRevisedStaticSetups
import com.example.games.risk.engine.RiskStateCodec
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RiskStaticSetupAndTroopLimitTest {

    private fun canonicalSeats(colorIndices: List<Int>): List<LobbySeat> =
        colorIndices.mapIndexed { idx, colorIdx ->
            LobbySeat(
                id = "seat_${idx + 1}",
                name = "Commander ${idx + 1}",
                colorIndex = colorIdx,
                ready = true,
                host = idx == 0,
                avatarId = idx,
                isBot = idx > 0,
                botDifficulty = RiskBotDifficulty.MEDIUM.name,
            )
        }

    @Test
    fun revisedStaticSetup3PlayersMatchesOfficialHasbroChart() {
        // Yellow(3), Green(1), Blue(2) passed out-of-order to verify turn-order alignment
        val seats = canonicalSeats(listOf(2, 3, 1))
        val state = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            revisedStaticSetup = true,
            troopLimitPerPlayer = RiskTroopLimitMode.OFFICIAL_REVISED_80.limitPerPlayer,
            random = Random(7),
        )

        assertTrue(state.revisedStaticSetup)
        assertEquals(80, state.troopLimitPerPlayer)
        assertEquals(RiskPhase.REINFORCE, state.phaseEnum())
        assertEquals(42, state.territories.size)
        assertEquals(RiskRevisedStaticSetups.OFFICIAL_CITIES.toSet(), state.cityTerritoryIds.toSet())
        assertEquals(15, state.cityTerritoryIds.size)
        assertEquals(8, state.objectives.size)

        // Official 3P Turn Order: Yellow -> Green -> Blue
        assertEquals(listOf(3, 1, 2), state.players.map { it.colorIndex })
        val yellow = state.players[0]
        val green = state.players[1]
        val blue = state.players[2]

        // Exact capitals & troop totals (30 each)
        assertEquals("new_guinea", state.capitals[yellow.id])
        assertEquals("argentina", state.capitals[green.id])
        assertEquals("greenland", state.capitals[blue.id])
        assertEquals(30, state.totalDeployedTroops(yellow.id))
        assertEquals(30, state.totalDeployedTroops(green.id))
        assertEquals(30, state.totalDeployedTroops(blue.id))

        // Spot-check chart values & starting cards ({BLUE: 1})
        assertEquals(4, state.territories["new_guinea"]?.armies)
        assertEquals(4, state.territories["japan"]?.armies)
        assertEquals(4, state.territories["greenland"]?.armies)
        assertEquals(0, yellow.cards.size)
        assertEquals(0, green.cards.size)
        assertEquals(1, blue.cards.size)
        assertEquals(41, state.cardDeck.size)
        assertTrue(yellow.reinforcementsRemaining >= 3)
    }

    @Test
    fun revisedStaticSetup4And5PlayersMatchOfficialChartsAndSimultaneousCityCapitals() {
        val state4 = RiskEngine.createNewMatch(
            seats = canonicalSeats(listOf(0, 2, 1, 3)),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            revisedStaticSetup = true,
            random = Random(11),
        )
        assertEquals(listOf(3, 1, 2, 0), state4.players.map { it.colorIndex })
        state4.players.forEach { p -> assertEquals(25, state4.totalDeployedTroops(p.id)) }
        assertEquals("south_africa", state4.capitals[state4.players[0].id])
        assertEquals("argentina", state4.capitals[state4.players[1].id])
        assertEquals("northwest_territory", state4.capitals[state4.players[2].id])
        assertEquals("indonesia", state4.capitals[state4.players[3].id])
        assertEquals(listOf(0, 0, 1, 1), state4.players.map { it.cards.size })
        // south_africa is simultaneously a City and Yellow's Capital in 4P
        assertTrue(state4.isAnyCapital("south_africa") && state4.isCityTerritory("south_africa"))

        // 5P including off-palette color fallback (5 -> slot WHITE/BLACK fallback)
        val state5 = RiskEngine.createNewMatch(
            seats = canonicalSeats(listOf(5, 2, 3, 0, 1)),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            revisedStaticSetup = true,
            random = Random(19),
        )
        assertEquals(listOf(3, 1, 2, 0, 5), state5.players.map { it.colorIndex })
        state5.players.forEach { p -> assertEquals(20, state5.totalDeployedTroops(p.id)) }
        assertEquals("ukraine", state5.capitals[state5.players[0].id])
        assertEquals("quebec", state5.capitals[state5.players[1].id])
        assertEquals("south_africa", state5.capitals[state5.players[2].id])
        assertEquals("argentina", state5.capitals[state5.players[3].id])
        assertEquals("eastern_australia", state5.capitals[state5.players[4].id])
        assertEquals(listOf(0, 0, 1, 1, 2), state5.players.map { it.cards.size })
        assertEquals(38, state5.cardDeck.size)
        assertTrue(state5.isAnyCapital("ukraine") && state5.isCityTerritory("ukraine"))
    }

    @Test
    fun revisedStaticSetupFallsBackCleanlyFor2And6Players() {
        for (count in listOf(2, 6)) {
            val state = RiskEngine.createNewMatch(
                seats = canonicalSeats((0 until count).toList()),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                revisedStaticSetup = true,
                random = Random(29 + count),
            )
            assertFalse("Count $count should fall back to balanced random", state.revisedStaticSetup)
            assertEquals(RiskPhase.SETUP_CAPITALS, state.phaseEnum())
            assertEquals(12, state.cityTerritoryIds.size)
        }
    }

    @Test
    fun troopLimitCapsTurnReinforcementsAndClassicAndRevisedCardTradesWithoutDeadlock() {
        val base = RiskEngine.createNewMatch(
            seats = canonicalSeats(listOf(0, 1, 2)),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            troopLimitPerPlayer = 80,
            random = Random(42),
        )
        val p1 = base.players[0]
        val p1Ids = base.territories.values.filter { it.ownerId == p1.id }.map { it.territoryId }
        val targetId = p1Ids.first()

        // Push P1 deployed total to 76/80, holding 5 cards
        val pushedTerrs = base.territories.toMutableMap()
        val delta = 76 - base.totalDeployedTroops(p1.id)
        pushedTerrs[targetId] = pushedTerrs[targetId]!!.copy(armies = pushedTerrs[targetId]!!.armies + delta)
        val hand5 = listOf(
            RiskCard("c1", targetId, RiskCardType.INFANTRY.name, 1),
            RiskCard("c2", "brazil", RiskCardType.INFANTRY.name, 1),
            RiskCard("c3", "egypt", RiskCardType.INFANTRY.name, 1),
            RiskCard("c4", "india", RiskCardType.CAVALRY.name, 1),
            RiskCard("c5", "japan", RiskCardType.ARTILLERY.name, 1),
        )
        val nearCap = base.copy(
            territories = pushedTerrs,
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(reinforcementsRemaining = 0, cards = hand5) else p
            },
        )
        assertEquals(76, nearCap.totalDeployedTroops(p1.id))
        assertTrue(RiskEngine.mustForceCardTrade(nearCap, nearCap.players[0]))

        // Trade c1/c2/c3 (setBonus=4, matching bonus=+2): supplyLeft=4 -> capped to +4 pool, +0 matching
        val tradeRes = RiskEngine.applyAction(
            nearCap,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.TRADE_CARDS, cardIds = listOf("c1", "c2", "c3")),
        )
        assertTrue(tradeRes.accepted)
        assertEquals(4, tradeRes.state.players[0].reinforcementsRemaining)
        assertEquals(0, tradeRes.state.remainingTroopSupplyForDraft(p1.id))

        // Deploy those 4 armies (keep REINFORCE open with autoFinalize = false) -> now 80/80 on board; second trade rejected & mustForceCardTrade becomes false
        val deployRes = RiskEngine.applyAction(
            tradeRes.state,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = targetId,
                count = 4,
                autoFinalize = false,
            ),
        )
        assertTrue(deployRes.accepted)
        assertEquals(80, deployRes.state.totalDeployedTroops(p1.id))

        val atCapWith6Cards = deployRes.state.copy(
            players = deployRes.state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(cards = hand5 + RiskCard("c6", "siam", RiskCardType.CAVALRY.name, 1)) else p
            },
        )
        assertFalse(RiskEngine.mustForceCardTrade(atCapWith6Cards, atCapWith6Cards.players[0]))
        val blockedTrade = RiskEngine.applyAction(
            atCapWith6Cards,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.TRADE_CARDS, cardIds = listOf("c1", "c2", "c3")),
        )
        assertFalse(blockedTrade.accepted)
        val confirmAtCap = RiskEngine.applyAction(
            atCapWith6Cards,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.CONFIRM_REINFORCE),
        )
        assertTrue("CONFIRM_REINFORCE must never deadlock at supply cap", confirmAtCap.accepted)

        // Losing 5 troops reopens 5 supply slots for trading/reinforcements
        val postLossTerrs = confirmAtCap.state.territories.toMutableMap()
        val beforeArmies = postLossTerrs[targetId]!!.armies
        postLossTerrs[targetId] = postLossTerrs[targetId]!!.copy(armies = (beforeArmies - 5).coerceAtLeast(1))
        val afterLosses = confirmAtCap.state.copy(
            phase = RiskPhase.REINFORCE.name,
            territories = postLossTerrs,
        )
        val lost = beforeArmies - afterLosses.territories[targetId]!!.armies
        assertEquals(80 - lost, afterLosses.totalDeployedTroops(p1.id))
        assertEquals(lost, afterLosses.remainingTroopSupplyForDraft(p1.id))
        val reopenedTrade = RiskEngine.applyAction(
            afterLosses,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.TRADE_CARDS, cardIds = listOf("c1", "c2", "c3")),
        )
        assertTrue(reopenedTrade.accepted)
        assertEquals(lost, reopenedTrade.state.players[0].reinforcementsRemaining)

        // Revised Star-card cap at 78/80 + Bot avoids trade at 80/80
        val revisedCap = RiskEngine.createNewMatch(
            seats = canonicalSeats(listOf(3, 1, 2)),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            revisedStaticSetup = true,
            troopLimitPerPlayer = 80,
        )
        val rp0 = revisedCap.players[0]
        val rp0Ids = revisedCap.territories.values.filter { it.ownerId == rp0.id }.map { it.territoryId }
        val rTerrs = revisedCap.territories.toMutableMap()
        rTerrs[rp0Ids.first()] = rTerrs[rp0Ids.first()]!!.copy(armies = rTerrs[rp0Ids.first()]!!.armies + (78 - 30))
        val revAt78 = revisedCap.copy(
            territories = rTerrs,
            players = revisedCap.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(
                    reinforcementsRemaining = 0,
                    cards = listOf(RiskCard("s1", rp0Ids[0], RiskCardType.INFANTRY.name, 2), RiskCard("s2", rp0Ids[1], RiskCardType.CAVALRY.name, 2)),
                ) else p
            },
        )
        val revTrade = RiskEngine.applyAction(
            revAt78,
            RiskAction(senderId = rp0.id, actionType = RiskActionTypes.TRADE_CARDS, cardIds = listOf("s1", "s2")),
        )
        assertTrue(revTrade.accepted)
        assertEquals(2, revTrade.state.players[0].reinforcementsRemaining) // 4★ payout=7 capped to 2!

        // Bot with 0 remaining supply and stars does not issue doomed TRADE_CARDS
        val rFullTerrs = revisedCap.territories.toMutableMap()
        rFullTerrs[rp0Ids.first()] = rFullTerrs[rp0Ids.first()]!!.copy(armies = rFullTerrs[rp0Ids.first()]!!.armies + (80 - 30))
        val botAt80 = revisedCap.copy(
            territories = rFullTerrs,
            players = revisedCap.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(
                    isBot = true,
                    reinforcementsRemaining = 0,
                    cards = listOf(RiskCard("s1", rp0Ids[0], RiskCardType.INFANTRY.name, 2), RiskCard("s2", rp0Ids[1], RiskCardType.CAVALRY.name, 2)),
                ) else p
            },
        )
        val botAction = RiskBotAi.chooseNextAction(botAt80, Random(5))
        assertEquals(RiskActionTypes.CONFIRM_REINFORCE, botAction?.actionType)
    }

    @Test
    fun codecAndBoardStateRoundTripsPreserveOptionsAndLimits() {
        val opts = RiskMatchOptions(
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            setupStyle = RiskSetupStyle.MANUAL_DRAFT,
            revisedStaticSetup = true,
            troopLimitMode = RiskTroopLimitMode.OFFICIAL_CLASSIC_180,
            botDifficulty = RiskBotDifficulty.HARD,
            preparationStageEnabled = true,
        ).normalized()
        assertEquals(RiskSetupStyle.AUTO_DEAL, opts.setupStyle)

        val decodedBoard = RiskMatchOptions.fromBoardState(opts.toBoardStateEntries())
        assertEquals(opts, decodedBoard)

        val decodedJson = RiskStateCodec.optionsFromJson(RiskStateCodec.optionsToJson(opts))
        assertEquals(opts, decodedJson)

        val original = RiskEngine.createNewMatch(
            seats = canonicalSeats(listOf(3, 1, 2)),
            mode = GameMode.ONLINE,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            revisedStaticSetup = true,
            troopLimitPerPlayer = 180,
            random = Random(3),
        )
        val fsDecoded = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = original.sessionId,
            turnNumber = original.turnNumber,
            phase = original.phase,
            revision = original.revision,
            map = RiskStateCodec.encodeStateToFirestoreMap(original),
        )
        assertEquals(true, fsDecoded?.revisedStaticSetup)
        assertEquals(180, fsDecoded?.troopLimitPerPlayer)

        val jsonDecoded = RiskStateCodec.stateFromJson(RiskStateCodec.stateToJson(original))
        assertEquals(true, jsonDecoded?.revisedStaticSetup)
        assertEquals(180, jsonDecoded?.troopLimitPerPlayer)
    }
}
