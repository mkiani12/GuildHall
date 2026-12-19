package com.example.games.risk

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskBotAi
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskStateCodec
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskAirfieldToken
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskObjectiveTier
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskRewardType
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.components.sortObjectivesByCloseness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RiskRevisedEditionTest {

    private fun seats(count: Int, allBots: Boolean = false): List<LobbySeat> = (0 until count).map { idx ->
        LobbySeat(
            id = "p${idx + 1}",
            name = "Commander ${idx + 1}",
            colorIndex = idx,
            ready = true,
            host = idx == 0,
            avatarId = idx,
            isBot = allBots || idx > 0,
            botDifficulty = when (idx % 3) {
                0 -> RiskBotDifficulty.HARD.name
                1 -> RiskBotDifficulty.MEDIUM.name
                else -> RiskBotDifficulty.EASY.name
            },
        )
    }

    private fun placeAllCapitals(initial: RiskGameState): RiskGameState {
        var state = initial
        var guard = 0
        while (state.phaseEnum() == RiskPhase.SETUP_CAPITALS && guard < 12) {
            val active = state.activePlayer()!!
            val candidate = state.territories.values.first {
                it.ownerId == active.id && !state.isCityTerritory(it.territoryId) && !state.isAnyCapital(it.territoryId)
            }
            val outcome = RiskEngine.applyAction(
                state = state,
                action = RiskAction(
                    senderId = active.id,
                    actionType = RiskActionTypes.PLACE_CAPITAL,
                    territoryId = candidate.territoryId,
                ),
                random = Random(guard + 1),
            )
            assertTrue("Capital placement should succeed: ${outcome.errorMessage}", outcome.accepted)
            state = outcome.state
            guard++
        }
        return state
    }

    @Test
    fun revisedSetupDealsBalancedCitiesStarDeckObjectivesAndCapitalDraft() {
        val state = RiskEngine.createNewMatch(
            seats = seats(4),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            random = Random(101),
        )

        assertTrue(state.isRevisedMode())
        assertEquals(RiskPhase.SETUP_CAPITALS, state.phaseEnum())
        assertEquals(42, state.territories.size)
        assertTrue(state.territories.values.all { it.ownerId != null && it.armies >= 1 })

        // 12 Cities balanced across all 6 continents
        assertEquals(12, state.cityTerritoryIds.size)
        assertEquals(12, state.cityTerritoryIds.toSet().size)
        val continentsCovered = state.cityTerritoryIds.mapNotNull { RiskWorldAtlas.byId[it]?.continent }.toSet()
        assertEquals(RiskContinent.entries.toSet(), continentsCovered)

        // 42-card Star-only deck: 14 x 2-star, 28 x 1-star, 0 Wilds
        assertEquals(42, state.cardDeck.size)
        assertEquals(14, state.cardDeck.count { it.stars == 2 })
        assertEquals(28, state.cardDeck.count { it.stars == 1 })
        assertTrue(state.cardDeck.none { it.typeEnum() == RiskCardType.WILD })

        // 8 Shared Objectives: 4 Minor + 4 Major, each paired with a distinct reward
        assertEquals(8, state.objectives.size)
        assertEquals(4, state.objectives.count { it.tierEnum() == RiskObjectiveTier.MINOR })
        assertEquals(4, state.objectives.count { it.tierEnum() == RiskObjectiveTier.MAJOR })
        assertEquals(8, state.objectives.map { it.rewardEnum() }.toSet().size)
        assertTrue(state.objectives.all { !it.isClaimed })

        // Reject placing a Capital on an existing City territory when non-city territories exist
        val p1 = state.activePlayer()!!
        val ownedCity = state.cityTerritoryIds.firstOrNull { state.territories[it]?.ownerId == p1.id }
        if (ownedCity != null) {
            val bad = RiskEngine.applyAction(
                state = state,
                action = RiskAction(
                    senderId = p1.id,
                    actionType = RiskActionTypes.PLACE_CAPITAL,
                    territoryId = ownedCity,
                ),
            )
            assertFalse("Capital cannot be placed on a City territory when non-city territories exist", bad.accepted)
        }

        // Placing all 4 capitals transitions cleanly into REINFORCE
        val ready = placeAllCapitals(state)
        assertEquals(RiskPhase.REINFORCE, ready.phaseEnum())
        assertEquals(4, ready.capitals.size)
        assertTrue(ready.activePlayer()!!.reinforcementsRemaining >= 3)
    }

    @Test
    fun twoPlayerRevisedModeSwapsTwoEnemyCapitalsObjective() {
        val state = RiskEngine.createNewMatch(
            seats = seats(2),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            random = Random(77),
        )
        assertEquals(8, state.objectives.size)
        assertTrue(
            "2-player mode must never deal CONTROL_2_ENEMY_CAPITALS",
            state.objectives.none { it.typeEnum() == RiskObjectiveType.CONTROL_2_ENEMY_CAPITALS },
        )
    }

    @Test
    fun revisedReinforcementsCountTerritoriesCitiesCapitalsContinentsAndExtraTwoTroops() {
        val base = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(2),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(12),
            ),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        // Give p1 all 4 territories of South America + 2 more territories = 6 territories
        val saIds = RiskWorldAtlas.territoriesByContinent[RiskContinent.SOUTH_AMERICA]!!.map { it.id }
        val extraIds = listOf("alaska", "kamchatka")
        val p1Territories = (saIds + extraIds).toSet()

        val customTerritories = base.territories.mapValues { (tid, t) ->
            if (tid in p1Territories) t.copy(ownerId = p1.id, armies = 2)
            else t.copy(ownerId = p2.id, armies = 2)
        }
        // Put 2 cities and 1 capital in p1's territories -> 6 territories + 3 landmarks = 9 -> 9/3 = 3;
        // add 1 more city (total 4 landmarks -> (6+4)/3 = 3), plus another city -> (6+6)/3 = 4!
        val customState = base.copy(
            territories = customTerritories,
            cityTerritoryIds = listOf("brazil", "argentina", "peru", "venezuela", "alaska"),
            capitals = mapOf(p1.id to "kamchatka", p2.id to "egypt"),
            players = base.players.map {
                if (it.id == p1.id) it.copy(activeRewards = listOf(RiskRewardType.EXTRA_TWO_TROOPS.name)) else it
            },
        )

        val breakdown = RiskEngine.calculateTurnReinforcements(customState, p1.id)
        // Territories = 6, Cities+Capitals = 5 + 1 = 6 -> (6 + 6) / 3 = 4 base
        // South America continent bonus = +2
        // EXTRA_TWO_TROOPS reward bonus = +2
        assertEquals(6, breakdown.territoryCount)
        assertEquals(6, breakdown.cityAndCapitalCount)
        assertEquals(4, breakdown.baseFromTerritories)
        assertEquals(2, breakdown.continentTotal)
        assertEquals(2, breakdown.rewardBonus)
        assertEquals(8, breakdown.total)
    }

    @Test
    fun revisedStarCardPayoutLadderFlexibleSubsetsAndNoFiveCardCap() {
        val expectedPayouts = mapOf(
            2 to 2, 3 to 4, 4 to 7, 5 to 10,
            6 to 13, 7 to 17, 8 to 21, 9 to 25, 10 to 30,
        )
        expectedPayouts.forEach { (stars, troops) ->
            assertEquals(troops, RiskEngine.revisedStarTradeBonus(stars))
        }
        assertEquals(0, RiskEngine.revisedStarTradeBonus(1))
        assertEquals(0, RiskEngine.revisedStarTradeBonus(11))

        val ready = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(2),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(31),
            ),
        )
        val p1 = ready.activePlayer()!!
        val ownedTerrId = ready.territories.values.first { it.ownerId == p1.id }.territoryId
        val ownedArmiesBefore = ready.territories[ownedTerrId]!!.armies

        // Give p1 6 cards (exceeding classic 5-card limit) including an owned territory card
        val hand = listOf(
            RiskCard("c1", ownedTerrId, RiskCardType.INFANTRY.name, stars = 2),
            RiskCard("c2", "egypt", RiskCardType.CAVALRY.name, stars = 2),
            RiskCard("c3", "china", RiskCardType.ARTILLERY.name, stars = 2),
            RiskCard("c4", "alaska", RiskCardType.INFANTRY.name, stars = 1),
            RiskCard("c5", "brazil", RiskCardType.CAVALRY.name, stars = 1),
            RiskCard("c6", "iceland", RiskCardType.ARTILLERY.name, stars = 1),
        )
        val stateWith6Cards = ready.copy(
            players = ready.players.map {
                if (it.id == p1.id) it.copy(cards = hand, reinforcementsRemaining = 3) else it
            },
        )

        // Revised Edition has NO 5-card forced trade limit: player can place troops while holding 6 cards!
        val placeOutcome = RiskEngine.applyAction(
            state = stateWith6Cards,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = ownedTerrId,
                count = 1,
                autoFinalize = false,
            ),
        )
        assertTrue("Should allow troop placement with 6 cards in Revised Edition", placeOutcome.accepted)

        // Trade 2 cards summing to 4★ -> +7 troops, and NO +2 matching-territory bonus on ownedTerrId
        val tradeOutcome = RiskEngine.applyAction(
            state = stateWith6Cards,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.TRADE_CARDS,
                cardIds = listOf("c1", "c2"), // 2★ + 2★ = 4★ -> 7 troops
            ),
        )
        assertTrue("4★ trade should succeed: ${tradeOutcome.errorMessage}", tradeOutcome.accepted)
        assertTrue(tradeOutcome.cardSetTraded)
        assertEquals(3 + 7, tradeOutcome.state.playerById(p1.id)!!.reinforcementsRemaining)
        assertEquals(4, tradeOutcome.state.playerById(p1.id)!!.cards.size)
        assertEquals(
            "No +2 matching territory bonus in Revised Edition",
            ownedArmiesBefore,
            tradeOutcome.state.territories[ownedTerrId]!!.armies,
        )

        // Trading a single 2★ card works (2★ -> +2 troops)
        val singleTwoStarOutcome = RiskEngine.applyAction(
            state = tradeOutcome.state,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.TRADE_CARDS,
                cardIds = listOf("c3"), // 2★ -> 2 troops
            ),
        )
        assertTrue("Single 2★ card trade should succeed", singleTwoStarOutcome.accepted)
        assertEquals(3 + 7 + 2, singleTwoStarOutcome.state.playerById(p1.id)!!.reinforcementsRemaining)

        // Trading 1★ alone must fail
        val oneStarFail = RiskEngine.applyAction(
            state = singleTwoStarOutcome.state,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.TRADE_CARDS,
                cardIds = listOf("c4"),
            ),
        )
        assertFalse("1★ trade must be rejected", oneStarFail.accepted)

        // Best subset picker picks up to 10★ (here 9★ = 3×2★ + 3×1★)
        val best = RiskEngine.findBestRevisedStarCards(hand)
        assertNotNull(best)
        assertEquals(9, best!!.sumOf { it.stars })
    }

    @Test
    fun combatModifiersCapitalDefenseBonusDiceAirfieldsAndAirfieldDestruction() {
        val base = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(2),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(5),
            ),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        // Alaska (p1, 10 armies) attacks Kamchatka (p2's Capital, 5 armies)
        // p1 has BONUS_ATTACK_DIE + MAJOR_COMMAND_AIRFIELD on Alaska (adjacent to Kamchatka)
        // p2 has Kamchatka Capital (3 defense dice!) + MINOR_AIRFIELD on Kamchatka (+1 defense die)
        val attackState = base.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            capitals = mapOf(p1.id to "brazil", p2.id to "kamchatka"),
            airfields = listOf(
                RiskAirfieldToken(territoryId = "alaska", ownerId = p1.id, isMajorCommandAirfield = true),
                RiskAirfieldToken(territoryId = "kamchatka", ownerId = p2.id, isMajorCommandAirfield = false),
            ),
            players = listOf(
                p1.copy(reinforcementsRemaining = 0, activeRewards = listOf(RiskRewardType.BONUS_ATTACK_DIE.name)),
                p2.copy(reinforcementsRemaining = 0, activeRewards = emptyList()),
            ),
            territories = base.territories + mapOf(
                "alaska" to RiskTerritoryState("alaska", p1.id, 10),
                "kamchatka" to RiskTerritoryState("kamchatka", p2.id, 5),
            ),
        )

        val volley = RiskEngine.applyAction(
            state = attackState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                attackDice = 3,
            ),
            random = Random(42),
        )
        assertTrue("Attack should succeed: ${volley.errorMessage}", volley.accepted)
        val report = volley.battleReport
        assertNotNull(report)
        // Attacker rolls 3+1=4 dice and keeps top 3; Defender rolls 2+1=3 dice on Capital and keeps top 2
        assertEquals(3, report!!.attackerDice.size)
        assertEquals(2, report.defenderDice.size)
        assertEquals(4, report.attackerRolledDice.size)
        assertEquals(3, report.defenderRolledDice.size)
        assertEquals(3, report.attackerKeptCount)
        assertEquals(2, report.defenderKeptCount)
        assertEquals(1, report.attackerBonusApplied)
        assertEquals(1, report.defenderBonusApplied)
        assertTrue("BONUS_ATK_DIE" in report.attackerModifiers)
        assertTrue("CMD_AIRFIELD_PLUS_1" in report.attackerModifiers)
        assertTrue("CAPITAL_3D" in report.defenderModifiers)
        assertTrue("AIRFIELD_PLUS_1" in report.defenderModifiers)

        // Now test conquest destroys enemy Airfield on the conquered territory
        val weakDefenderState = attackState.copy(
            territories = attackState.territories + mapOf(
                "alaska" to RiskTerritoryState("alaska", p1.id, 15),
                "kamchatka" to RiskTerritoryState("kamchatka", p2.id, 1),
            ),
        )
        val blitz = RiskEngine.applyAction(
            state = weakDefenderState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.BLITZ,
                fromId = "alaska",
                toId = "kamchatka",
                stopAtArmies = 1,
            ),
            random = Random(99),
        )
        assertTrue(blitz.accepted)
        assertEquals("Kamchatka should be conquered", p1.id, blitz.state.territories["kamchatka"]?.ownerId)
        assertNull(
            "Enemy Airfield on conquered territory must be destroyed",
            blitz.state.airfieldAt("kamchatka"),
        )
        assertNotNull(
            "Attacker's own Airfield on Alaska must remain intact",
            blitz.state.airfieldAt("alaska"),
        )
    }

    @Test
    fun objectiveClaimingAirfieldPlacementTurnRewardsAndHomeCapitalVictoryRule() {
        val base = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(2),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(19),
            ),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        val p1HomeCapital = base.capitals[p1.id]!!
        val p2HomeCapital = base.capitals[p2.id]!!

        // Build deterministic objectives:
        // obj1 -> MINOR_AIRFIELD (fulfilled via CONTROL_1_ENEMY_CAPITAL)
        // obj2 -> STARTING_MANEUVER (already claimed by p1)
        // obj3 -> ADDITIONAL_MANEUVER (fulfilled via CONTROL_18_TERRITORIES)
        // obj4 -> GUARANTEED_CARD (fulfilled via CONTROL_8_CITIES)
        val obj1 = RiskObjectiveCard(
            id = "obj_1",
            tier = RiskObjectiveTier.MINOR.name,
            type = RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL.name,
            rewardType = RiskRewardType.MINOR_AIRFIELD.name,
        )
        val obj2 = RiskObjectiveCard(
            id = "obj_2",
            tier = RiskObjectiveTier.MINOR.name,
            type = RiskObjectiveType.CONTROL_NORTH_AMERICA.name,
            rewardType = RiskRewardType.STARTING_MANEUVER.name,
            claimedByPlayerId = p1.id,
            claimedTurn = 1,
        )
        val obj3 = RiskObjectiveCard(
            id = "obj_3",
            tier = RiskObjectiveTier.MAJOR.name,
            type = RiskObjectiveType.CONTROL_18_TERRITORIES.name,
            rewardType = RiskRewardType.ADDITIONAL_MANEUVER.name,
        )
        val obj4 = RiskObjectiveCard(
            id = "obj_4",
            tier = RiskObjectiveTier.MINOR.name,
            type = RiskObjectiveType.CONTROL_8_CITIES.name,
            rewardType = RiskRewardType.GUARANTEED_CARD.name,
            claimedByPlayerId = p1.id,
            claimedTurn = 2,
        )

        // Give p1 20 territories (including p2's capital), BUT let p2 hold p1's Home Capital!
        val allIds = RiskWorldAtlas.territories.map { it.id }
        val p1Owned = allIds.filter { it != p1HomeCapital }.take(20).toMutableSet().apply { add(p2HomeCapital) }
        val customTerrs = base.territories.mapValues { (tid, t) ->
            when {
                tid == p1HomeCapital -> t.copy(ownerId = p2.id, armies = 3)
                tid in p1Owned -> t.copy(ownerId = p1.id, armies = 4)
                else -> t.copy(ownerId = p2.id, armies = 2)
            }
        }

        val stateBeforeClaim = base.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            objectives = listOf(obj1, obj2, obj3, obj4),
            territories = customTerrs,
            players = listOf(
                p1.copy(
                    reinforcementsRemaining = 0,
                    claimedObjectiveIds = listOf("obj_2", "obj_4"),
                    activeRewards = listOf(
                        RiskRewardType.STARTING_MANEUVER.name,
                        RiskRewardType.GUARANTEED_CARD.name,
                    ),
                    hasClaimedObjectiveThisTurn = false,
                ),
                p2.copy(reinforcementsRemaining = 0),
            ),
        )

        // Claiming obj1 gives p1 their 3rd objective AND MINOR_AIRFIELD reward!
        // Because p1 does NOT control their own Home Capital, game must NOT end yet,
        // and phase must transition to PLACE_AIRFIELD while preserving phaseBeforeAirfield = ATTACK.
        val claimOutcome = RiskEngine.applyAction(
            state = stateBeforeClaim,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.CLAIM_OBJECTIVE,
                objectiveId = "obj_1",
            ),
        )
        assertTrue("Objective claim should succeed: ${claimOutcome.errorMessage}", claimOutcome.accepted)
        assertNotNull(claimOutcome.claimedObjective)
        assertEquals(3, claimOutcome.state.playerById(p1.id)!!.claimedObjectiveIds.size)
        assertNull("Cannot win with 3 objectives while Home Capital is lost", claimOutcome.state.winnerId)
        assertEquals(RiskPhase.PLACE_AIRFIELD, claimOutcome.state.phaseEnum())
        assertEquals(RiskPhase.ATTACK.name, claimOutcome.state.phaseBeforeAirfield)

        // Trying to claim a second objective on the same turn must be rejected
        val secondClaimAttempt = RiskEngine.applyAction(
            state = claimOutcome.state.copy(phase = RiskPhase.ATTACK.name),
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.CLAIM_OBJECTIVE,
                objectiveId = "obj_3",
            ),
        )
        assertFalse("Max 1 objective claim per turn", secondClaimAttempt.accepted)

        // Place the Minor Airfield on an owned territory -> restores phase back to ATTACK
        val placeAirfieldOutcome = RiskEngine.applyAction(
            state = claimOutcome.state,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_AIRFIELD,
                territoryId = p2HomeCapital,
            ),
        )
        assertTrue("Airfield placement should succeed: ${placeAirfieldOutcome.errorMessage}", placeAirfieldOutcome.accepted)
        assertEquals(RiskPhase.ATTACK, placeAirfieldOutcome.state.phaseEnum())
        assertNotNull(placeAirfieldOutcome.state.airfieldAt(p2HomeCapital))

        // Test GUARANTEED_CARD draws a Star Card at turn end even with conqueredTerritoryThisTurn = false
        val cardsBeforeEndTurn = placeAirfieldOutcome.state.playerById(p1.id)!!.cards.size
        val toFortify = RiskEngine.applyAction(
            state = placeAirfieldOutcome.state.copy(conqueredTerritoryThisTurn = false),
            action = RiskAction(senderId = p1.id, actionType = RiskActionTypes.END_ATTACK),
        )
        assertTrue(toFortify.accepted)
        val endTurn = RiskEngine.applyAction(
            state = toFortify.state,
            action = RiskAction(senderId = p1.id, actionType = RiskActionTypes.SKIP_FORTIFY),
        )
        assertTrue(endTurn.accepted)
        assertEquals(
            "GUARANTEED_CARD reward should grant 1 card without conquering",
            cardsBeforeEndTurn + 1,
            endTurn.state.playerById(p1.id)!!.cards.size,
        )

        // Now verify claiming 3rd objective WHILE controlling Home Capital wins immediately!
        val holdingHomeState = stateBeforeClaim.copy(
            territories = stateBeforeClaim.territories + (p1HomeCapital to RiskTerritoryState(p1HomeCapital, p1.id, 4)),
        )
        val winOutcome = RiskEngine.applyAction(
            state = holdingHomeState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.CLAIM_OBJECTIVE,
                objectiveId = "obj_3", // ADDITIONAL_MANEUVER -> 3rd objective with Home Capital held
            ),
        )
        assertTrue(winOutcome.accepted)
        assertTrue(winOutcome.newlyFinished)
        assertEquals(p1.id, winOutcome.state.winnerId)
        assertEquals(RiskPhase.GAME_OVER, winOutcome.state.phaseEnum())
    }

    @Test
    fun startingManeuverAndAdditionalManeuverFlowWorkProperly() {
        val base = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(2),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(64),
            ),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        // Ensure p1 owns two connected territories (alaska + northwest_territory + alberta) with armies
        val customTerrs = base.territories.mapValues { (tid, t) ->
            when (tid) {
                "alaska", "northwest_territory", "alberta" -> t.copy(ownerId = p1.id, armies = 4)
                else -> t.copy(ownerId = p2.id, armies = 2)
            }
        }
        val stateWithRewards = base.copy(
            phase = RiskPhase.REINFORCE.name,
            activePlayerIndex = 0,
            territories = customTerrs,
            players = listOf(
                p1.copy(
                    reinforcementsRemaining = 1,
                    activeRewards = listOf(
                        RiskRewardType.STARTING_MANEUVER.name,
                        RiskRewardType.ADDITIONAL_MANEUVER.name,
                    ),
                    fortifiesRemainingThisTurn = 2,
                ),
                p2.copy(reinforcementsRemaining = 0),
            ),
        )

        // Placing last reinforcement with autoFinalize=true should enter STARTING_MANEUVER
        val afterReinforce = RiskEngine.applyAction(
            state = stateWithRewards,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = "alaska",
                count = 1,
                autoFinalize = true,
            ),
        )
        assertTrue(afterReinforce.accepted)
        assertEquals(RiskPhase.STARTING_MANEUVER, afterReinforce.state.phaseEnum())

        // Execute Starting Maneuver: move 2 troops from alaska -> alberta -> enters ATTACK
        val afterStartMove = RiskEngine.applyAction(
            state = afterReinforce.state,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.FORTIFY,
                fromId = "alaska",
                toId = "alberta",
                count = 2,
            ),
        )
        assertTrue("Starting Maneuver move should succeed: ${afterStartMove.errorMessage}", afterStartMove.accepted)
        assertEquals(RiskPhase.ATTACK, afterStartMove.state.phaseEnum())
        assertEquals(6, afterStartMove.state.territories["alberta"]!!.armies)

        // End Attack -> enters FORTIFY with 2 fortifies remaining (ADDITIONAL_MANEUVER)
        val inFortify = RiskEngine.applyAction(
            state = afterStartMove.state,
            action = RiskAction(senderId = p1.id, actionType = RiskActionTypes.END_ATTACK),
        )
        assertTrue(inFortify.accepted)
        assertEquals(RiskPhase.FORTIFY, inFortify.state.phaseEnum())

        // First Fortify keeps player in FORTIFY with 1 maneuver remaining!
        val fortify1 = RiskEngine.applyAction(
            state = inFortify.state,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.FORTIFY,
                fromId = "alberta",
                toId = "northwest_territory",
                count = 2,
            ),
        )
        assertTrue("First fortify should succeed: ${fortify1.errorMessage}", fortify1.accepted)
        assertEquals(RiskPhase.FORTIFY, fortify1.state.phaseEnum())
        assertEquals(1, fortify1.state.playerById(p1.id)!!.fortifiesRemainingThisTurn)

        // Second Fortify completes turn and hands off to p2!
        val fortify2 = RiskEngine.applyAction(
            state = fortify1.state,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.FORTIFY,
                fromId = "northwest_territory",
                toId = "alaska",
                count = 1,
            ),
        )
        assertTrue("Second fortify should succeed: ${fortify2.errorMessage}", fortify2.accepted)
        assertEquals(1, fortify2.state.activePlayerIndex)
    }

    @Test
    fun revisedStateRoundTripsThroughJsonAndFirestoreCodecLosslessly() {
        val ready = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(3),
                mode = GameMode.ONLINE,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(88),
            ),
        )
        val enriched = ready.copy(
            airfields = listOf(
                RiskAirfieldToken("alaska", "p1", isMajorCommandAirfield = true),
                RiskAirfieldToken("brazil", "p2", isMajorCommandAirfield = false),
            ),
            players = ready.players.mapIndexed { idx, p ->
                if (idx == 0) {
                    p.copy(
                        cards = listOf(RiskCard("star_1", "alaska", RiskCardType.INFANTRY.name, stars = 2)),
                        activeRewards = listOf(RiskRewardType.EXTRA_TWO_TROOPS.name),
                        claimedObjectiveIds = listOf(ready.objectives.first().id),
                    )
                } else p
            },
        )

        val jsonRoundTrip = RiskStateCodec.stateFromJson(RiskStateCodec.stateToJson(enriched))
        assertNotNull(jsonRoundTrip)
        assertEquals(enriched.cityTerritoryIds, jsonRoundTrip!!.cityTerritoryIds)
        assertEquals(enriched.capitals, jsonRoundTrip.capitals)
        assertEquals(enriched.airfields, jsonRoundTrip.airfields)
        assertEquals(enriched.objectives, jsonRoundTrip.objectives)
        assertEquals(2, jsonRoundTrip.players[0].cards.first().stars)

        val mapRoundTrip = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = enriched.sessionId,
            turnNumber = enriched.turnNumber,
            phase = enriched.phase,
            revision = enriched.revision,
            map = RiskStateCodec.encodeStateToFirestoreMap(enriched, redactSecrets = false),
        )
        assertNotNull(mapRoundTrip)
        assertEquals(enriched.cityTerritoryIds, mapRoundTrip!!.cityTerritoryIds)
        assertEquals(enriched.capitals, mapRoundTrip.capitals)
        assertEquals(enriched.airfields, mapRoundTrip.airfields)
        assertEquals(enriched.objectives, mapRoundTrip.objectives)
        assertEquals(enriched.players[0].activeRewards, mapRoundTrip.players[0].activeRewards)
        assertEquals(2, mapRoundTrip.players[0].cards.first().stars)
    }

    @Test
    fun botsPlayFullRevisedEditionMatchAcrossDifficultiesWithoutGettingStuck() {
        var state = RiskEngine.createNewMatch(
            seats = seats(3, allBots = true),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            random = Random(2026),
        )
        val rng = Random(2026)
        var steps = 0
        while (state.phaseEnum() != RiskPhase.GAME_OVER && steps < 400) {
            val action = RiskBotAi.chooseNextAction(state, rng)
            assertNotNull("Bot returned null action at step $steps in phase ${state.phase}", action)
            val outcome = RiskEngine.applyAction(state, action!!, rng)
            assertTrue(
                "Bot action ${action.actionType} failed at step $steps (phase=${state.phase}): ${outcome.errorMessage}",
                outcome.accepted,
            )
            state = outcome.state
            steps++
        }
        assertTrue("Bots should advance past SETUP_CAPITALS", state.capitals.size == 3)
        assertTrue("Bots should execute multiple turns cleanly", state.turnNumber >= 2 || state.phaseEnum() == RiskPhase.GAME_OVER)
    }

    @Test
    fun revisedQuickRollSimulatesExactRollCountAndStopsOnDominateOrNoTroopsLeft() {
        val base = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(2),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(303),
            ),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        // 1. Exact roll count: 30 vs 30 with maxRounds = 4 must simulate exactly 4 volleys and record all 4 rolls
        val largeBattleState = base.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            players = listOf(p1.copy(reinforcementsRemaining = 0), p2.copy(reinforcementsRemaining = 0)),
            territories = base.territories + mapOf(
                "alaska" to RiskTerritoryState("alaska", p1.id, 30),
                "kamchatka" to RiskTerritoryState("kamchatka", p2.id, 30),
            ),
        )
        val exactRolls = RiskEngine.applyAction(
            state = largeBattleState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.BLITZ,
                fromId = "alaska",
                toId = "kamchatka",
                stopAtArmies = 1,
                maxRounds = 4,
            ),
            random = Random(17),
        )
        assertTrue("Exact 4-roll blitz should succeed: ${exactRolls.errorMessage}", exactRolls.accepted)
        val exactReport = exactRolls.battleReport
        assertNotNull(exactReport)
        assertTrue(exactReport!!.wasBlitz)
        assertEquals(4, exactReport.roundsFought)
        assertEquals(4, exactReport.requestedMaxRounds)
        assertEquals(4, exactReport.roundRolls.size)
        assertEquals(exactReport.attackerLosses, exactReport.roundRolls.sumOf { it.attackerLosses })
        assertEquals(exactReport.defenderLosses, exactReport.roundRolls.sumOf { it.defenderLosses })
        assertEquals(
            exactRolls.state.territories["alaska"]!!.armies,
            exactReport.roundRolls.last().attackerArmiesAfter,
        )
        assertEquals(
            exactRolls.state.territories["kamchatka"]!!.armies,
            exactReport.roundRolls.last().defenderArmiesAfter,
        )

        // Verify JSON & Firestore codec round-trip for maxRounds, requestedMaxRounds, and roundRolls
        val actionPayload = RiskStateCodec.encodeActionPayload(
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.BLITZ,
                fromId = "alaska",
                toId = "kamchatka",
                stopAtArmies = 1,
                maxRounds = 7,
            )
        )
        val decodedAction = RiskStateCodec.decodeAction("a1", p1.id, RiskActionTypes.BLITZ, actionPayload)
        assertEquals(7, decodedAction.maxRounds)

        val firestoreRoundTrip = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = exactRolls.state.sessionId,
            turnNumber = exactRolls.state.turnNumber,
            phase = exactRolls.state.phase,
            revision = exactRolls.state.revision,
            map = RiskStateCodec.encodeStateToFirestoreMap(exactRolls.state),
        )
        val rtReport = requireNotNull(firestoreRoundTrip?.lastBattleReport)
        assertEquals(4, rtReport.requestedMaxRounds)
        assertEquals(exactReport.roundRolls, rtReport.roundRolls)

        // 2. Unlimited (maxRounds = null) until Dominate: strong attacker (20 vs 3) conquers target
        val dominateState = largeBattleState.copy(
            territories = largeBattleState.territories + mapOf(
                "alaska" to RiskTerritoryState("alaska", p1.id, 20),
                "kamchatka" to RiskTerritoryState("kamchatka", p2.id, 3),
            ),
        )
        val dominateOutcome = RiskEngine.applyAction(
            state = dominateState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.BLITZ,
                fromId = "alaska",
                toId = "kamchatka",
                stopAtArmies = 1,
                maxRounds = null,
            ),
            random = Random(42),
        )
        assertTrue(dominateOutcome.accepted)
        val dominateReport = requireNotNull(dominateOutcome.battleReport)
        assertTrue(dominateReport.conquered)
        assertNull(dominateReport.requestedMaxRounds)
        assertEquals(0, dominateReport.roundRolls.last().defenderArmiesAfter)

        // 3. Unlimited (maxRounds = null) until No Attacking Troops Left: weak attacker (5 vs 40) drains down to 1 garrison army
        val outOfTroopsState = largeBattleState.copy(
            territories = largeBattleState.territories + mapOf(
                "alaska" to RiskTerritoryState("alaska", p1.id, 5),
                "kamchatka" to RiskTerritoryState("kamchatka", p2.id, 40),
            ),
        )
        val depletedOutcome = RiskEngine.applyAction(
            state = outOfTroopsState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.BLITZ,
                fromId = "alaska",
                toId = "kamchatka",
                stopAtArmies = 1,
                maxRounds = null,
            ),
            random = Random(55),
        )
        assertTrue(depletedOutcome.accepted)
        val depletedReport = requireNotNull(depletedOutcome.battleReport)
        assertFalse(depletedReport.conquered)
        assertEquals(1, depletedOutcome.state.territories["alaska"]!!.armies)
        assertEquals(1, depletedReport.roundRolls.last().attackerArmiesAfter)
    }

    @Test
    fun revisedConquestAlwaysAdvancesMinTroopsWhileClassicAllowsOccupyChoice() {
        val revisedBase = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(2),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(404),
            ),
        )
        val p1 = revisedBase.players[0]
        val p2 = revisedBase.players[1]

        // Revised Edition: 10 armies attack 1 defender with deterministic 3 attacker dice (6,6,6) vs (1)
        val revisedAttackState = revisedBase.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            players = listOf(p1.copy(reinforcementsRemaining = 0), p2.copy(reinforcementsRemaining = 0)),
            territories = revisedBase.territories + mapOf(
                "ukraine" to RiskTerritoryState("ukraine", p1.id, 10),
                "ural" to RiskTerritoryState("ural", p2.id, 1),
            ),
        )
        val revisedOutcome = RiskEngine.applyAction(
            state = revisedAttackState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "ukraine",
                toId = "ural",
                attackDice = 3,
                manualAttackerDice = listOf(6, 6, 6),
                manualDefenderDice = listOf(1),
            ),
        )
        assertTrue("Revised attack should succeed", revisedOutcome.accepted)
        assertTrue(revisedOutcome.battleReport!!.conquered)
        assertEquals(
            "Revised Edition must skip OCCUPY phase and remain in ATTACK",
            RiskPhase.ATTACK,
            revisedOutcome.state.phaseEnum(),
        )
        assertNull("Revised Edition must not create pendingOccupy", revisedOutcome.state.pendingOccupy)
        assertEquals("Minimum 3 armies (matching 3 attack dice) advance into conquered territory", 3, revisedOutcome.state.territories["ural"]!!.armies)
        assertEquals("Remaining 7 armies stay in attacking origin", 7, revisedOutcome.state.territories["ukraine"]!!.armies)

        // Classic World Domination: identical 10 vs 1 conquest MUST enter OCCUPY phase so player can choose 3..9
        val classicBase = RiskEngine.createNewMatch(
            seats = seats(2),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(404),
        )
        val cp1 = classicBase.players[0]
        val cp2 = classicBase.players[1]
        val classicAttackState = classicBase.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            players = listOf(cp1.copy(reinforcementsRemaining = 0), cp2.copy(reinforcementsRemaining = 0)),
            territories = classicBase.territories + mapOf(
                "ukraine" to RiskTerritoryState("ukraine", cp1.id, 10),
                "ural" to RiskTerritoryState("ural", cp2.id, 1),
            ),
        )
        val classicOutcome = RiskEngine.applyAction(
            state = classicAttackState,
            action = RiskAction(
                senderId = cp1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "ukraine",
                toId = "ural",
                attackDice = 3,
                manualAttackerDice = listOf(6, 6, 6),
                manualDefenderDice = listOf(1),
            ),
        )
        assertTrue("Classic attack should succeed", classicOutcome.accepted)
        assertEquals(
            "Classic World Domination must enter OCCUPY phase for troop choice",
            RiskPhase.OCCUPY,
            classicOutcome.state.phaseEnum(),
        )
        val pendingOccupy = requireNotNull(classicOutcome.state.pendingOccupy)
        assertEquals(3, pendingOccupy.minArmies)
        assertEquals(9, pendingOccupy.maxArmies)
    }

    @Test
    fun selectAttackFocusSyncsAcrossMultiplayerAndRoundTripsThroughCodecs() {
        val base = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(2),
                mode = GameMode.ONLINE,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(505),
            ),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]
        val attackState = base.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            territories = base.territories + mapOf(
                "ukraine" to RiskTerritoryState("ukraine", p1.id, 6),
                "ural" to RiskTerritoryState("ural", p2.id, 2),
            ),
        )

        val focusOutcome = RiskEngine.applyAction(
            state = attackState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.SELECT_ATTACK_FOCUS,
                fromId = "ukraine",
                toId = "ural",
            ),
        )
        assertTrue(focusOutcome.accepted)
        assertEquals("ukraine", focusOutcome.state.activeAttackOriginId)
        assertEquals("ural", focusOutcome.state.activeAttackTargetId)

        // JSON & Firestore round-trip
        val fromJson = RiskStateCodec.stateFromJson(RiskStateCodec.stateToJson(focusOutcome.state))!!
        assertEquals("ukraine", fromJson.activeAttackOriginId)
        assertEquals("ural", fromJson.activeAttackTargetId)

        val fromFirestore = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = focusOutcome.state.sessionId,
            turnNumber = focusOutcome.state.turnNumber,
            phase = focusOutcome.state.phase,
            revision = focusOutcome.state.revision,
            map = RiskStateCodec.encodeStateToFirestoreMap(focusOutcome.state),
        )!!
        assertEquals("ukraine", fromFirestore.activeAttackOriginId)
        assertEquals("ural", fromFirestore.activeAttackTargetId)

        // Ending attack phase clears synced attack focus
        val ended = RiskEngine.applyAction(
            state = focusOutcome.state,
            action = RiskAction(senderId = p1.id, actionType = RiskActionTypes.END_ATTACK),
        )
        assertTrue(ended.accepted)
        assertNull(ended.state.activeAttackOriginId)
        assertNull(ended.state.activeAttackTargetId)
    }

    @Test
    fun sortObjectivesByClosenessRanksReadyThenHighestProgressThenFewestRemainingAndClaimedLast() {
        val base = placeAllCapitals(
            RiskEngine.createNewMatch(
                seats = seats(3),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(606),
            ),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        // Give p1: 12 territories (67% toward CONTROL_18_TERRITORIES), 1 enemy capital, 0 in CONQUER_10_TERRITORIES_IN_TURN, 0/1 in CONQUER_CONTINENT_IN_TURN
        val p1Terrs = RiskWorldAtlas.territories.map { it.id }.take(12).toMutableSet()
        val p2Cap = base.capitals[p2.id]!!
        p1Terrs.add(p2Cap)
        val board = base.territories.mapValues { (tid, t) ->
            when {
                tid in p1Terrs -> t.copy(ownerId = p1.id, armies = 2)
                else -> t.copy(ownerId = p2.id, armies = 2)
            }
        }
        // Adjust exact p1 territory count to 12 (if adding p2Cap made 13) -> drop non-cap until 12
        val exact12Ids = p1Terrs.filter { it != p2Cap }.take(11).toSet() + p2Cap
        val exactBoard = board.mapValues { (tid, t) ->
            if (tid in exact12Ids) t.copy(ownerId = p1.id, armies = 2) else t.copy(ownerId = p2.id, armies = 2)
        }

        // Objectives in unsorted input order:
        // - objClaimedOlder (claimed turn 1)
        // - objZeroTen (CONQUER_10_TERRITORIES_IN_TURN: 0/10 -> ratio 0f, remaining 10)
        // - objTwelveOf18 (CONTROL_18_TERRITORIES: 12/18 -> 0.67f, remaining 6)
        // - objReady (CONTROL_1_ENEMY_CAPITAL: 1/1 -> fulfilled!)
        // - objZeroOne (CONQUER_CONTINENT_IN_TURN: 0/1 -> ratio 0f, remaining 1)
        // - objClaimedNewer (claimed turn 3)
        val objectives = listOf(
            RiskObjectiveCard("o_claimed_old", RiskObjectiveTier.MINOR.name, RiskObjectiveType.CONTROL_8_CITIES.name, RiskRewardType.GUARANTEED_CARD.name, claimedByPlayerId = p2.id, claimedTurn = 1),
            RiskObjectiveCard("o_zero_ten", RiskObjectiveTier.MAJOR.name, RiskObjectiveType.CONQUER_10_TERRITORIES_IN_TURN.name, RiskRewardType.BONUS_ATTACK_DIE.name),
            RiskObjectiveCard("o_12_of_18", RiskObjectiveTier.MAJOR.name, RiskObjectiveType.CONTROL_18_TERRITORIES.name, RiskRewardType.EXTRA_TWO_TROOPS.name),
            RiskObjectiveCard("o_ready", RiskObjectiveTier.MINOR.name, RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL.name, RiskRewardType.MINOR_AIRFIELD.name),
            RiskObjectiveCard("o_zero_one", RiskObjectiveTier.MAJOR.name, RiskObjectiveType.CONQUER_CONTINENT_IN_TURN.name, RiskRewardType.BONUS_DEFENSE_DIE.name),
            RiskObjectiveCard("o_claimed_new", RiskObjectiveTier.MINOR.name, RiskObjectiveType.CONTROL_EUROPE.name, RiskRewardType.STARTING_MANEUVER.name, claimedByPlayerId = p2.id, claimedTurn = 3),
        )
        val sorted = sortObjectivesByCloseness(
            state = base.copy(territories = exactBoard, objectives = objectives),
            playerId = p1.id,
            objectives = objectives,
        )
        assertEquals(
            listOf("o_ready", "o_12_of_18", "o_zero_one", "o_zero_ten", "o_claimed_new", "o_claimed_old"),
            sorted.map { it.id },
        )
    }

    @Test
    fun allFourAttackAndFourDefenseDiceAreRetainedAndRoundTripThroughCodec() {
        val base = RiskEngine.createNewMatch(
            seats = seats(2),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            random = Random(314),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        // 4 attack dice (3 + BONUS_ATTACK_DIE + CMD_AIRFIELD_PLUS_1) vs 4 defense dice (2 + CAPITAL_3D + BONUS_DEFENSE_DIE + AIRFIELD_PLUS_1)
        val attackState = base.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            capitals = mapOf(p1.id to "brazil", p2.id to "kamchatka"),
            airfields = listOf(
                RiskAirfieldToken(territoryId = "alaska", ownerId = p1.id, isMajorCommandAirfield = true),
                RiskAirfieldToken(territoryId = "kamchatka", ownerId = p2.id, isMajorCommandAirfield = false),
            ),
            players = listOf(
                p1.copy(reinforcementsRemaining = 0, activeRewards = listOf(RiskRewardType.BONUS_ATTACK_DIE.name)),
                p2.copy(reinforcementsRemaining = 0, activeRewards = listOf(RiskRewardType.BONUS_DEFENSE_DIE.name)),
            ),
            territories = base.territories + mapOf(
                "alaska" to RiskTerritoryState("alaska", p1.id, 12),
                "kamchatka" to RiskTerritoryState("kamchatka", p2.id, 6),
            ),
        )

        val volley = RiskEngine.applyAction(
            state = attackState,
            action = RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                attackDice = 3,
            ),
            random = Random(77),
        )
        assertTrue("Expected attack accepted: ${volley.errorMessage}", volley.accepted)
        val report = volley.battleReport!!
        assertEquals(4, report.attackerRolledDice.size)
        assertEquals(4, report.defenderRolledDice.size)
        assertEquals(3, report.attackerKeptCount)
        assertEquals(2, report.defenderKeptCount)
        assertEquals(1, report.attackerBonusApplied)
        assertEquals(1, report.defenderBonusApplied)
        assertEquals(3, report.attackerDice.size)
        assertEquals(2, report.defenderDice.size)
        assertTrue(report.attackerRolledDice.all { it in 1..6 })
        assertTrue(report.defenderRolledDice.all { it in 1..6 })
        assertTrue(report.attackerRolledDice.zipWithNext().all { (a, b) -> a >= b })
        assertTrue(report.defenderRolledDice.zipWithNext().all { (a, b) -> a >= b })
        assertEquals(report.attackerRolledDice[0] + 1, report.attackerDice[0])
        assertEquals(report.defenderRolledDice[0] + 1, report.defenderDice[0])

        val decoded = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = volley.state.sessionId,
            turnNumber = volley.state.turnNumber,
            phase = volley.state.phase,
            revision = volley.state.revision,
            map = RiskStateCodec.encodeStateToFirestoreMap(volley.state),
        )
        val decodedReport = decoded?.lastBattleReport
        assertNotNull(decodedReport)
        assertEquals(report.attackerRolledDice, decodedReport!!.attackerRolledDice)
        assertEquals(report.defenderRolledDice, decodedReport.defenderRolledDice)
        assertEquals(3, decodedReport.attackerKeptCount)
        assertEquals(2, decodedReport.defenderKeptCount)
        assertEquals(1, decodedReport.attackerBonusApplied)
        assertEquals(1, decodedReport.defenderBonusApplied)
        assertEquals(report.roundRolls.first().attackerRolledDice, decodedReport.roundRolls.first().attackerRolledDice)
        assertEquals(report.roundRolls.first().defenderRolledDice, decodedReport.roundRolls.first().defenderRolledDice)
    }
}

