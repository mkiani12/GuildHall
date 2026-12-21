package com.example.games.risk

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskBotAi
import com.example.games.risk.engine.RiskBotDiplomacy
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskStateCodec
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskBotMindState
import com.example.games.risk.model.RiskBotPivotReason
import com.example.games.risk.model.RiskBotStrategicPlan
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskObjectiveTier
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskRewardType
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskTurnAggression
import com.example.games.risk.model.RiskVictoryMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RiskBotIntelligenceAndDiplomacyTest {

    private fun seats(difficulties: List<RiskBotDifficulty>, humanFirst: Boolean = false): List<LobbySeat> =
        difficulties.mapIndexed { idx, diff ->
            LobbySeat(
                id = "p${idx + 1}",
                name = if (idx == 0 && humanFirst) "Human" else "Bot ${idx + 1} (${diff.name})",
                colorIndex = idx,
                ready = true,
                host = idx == 0,
                avatarId = idx,
                isBot = !(idx == 0 && humanFirst),
                botDifficulty = diff.name,
            )
        }

    private fun setupCapitalsIfNeeded(initial: com.example.games.risk.model.RiskGameState, seed: Int): com.example.games.risk.model.RiskGameState {
        var s = initial
        val rng = Random(seed)
        var guard = 0
        while (s.phaseEnum() == RiskPhase.SETUP_CAPITALS && guard < 12) {
            val act = RiskBotAi.chooseNextAction(s, rng)!!
            s = RiskEngine.applyAction(s, act, rng).state
            guard++
        }
        return s
    }

    @Test
    fun combatConquestProbabilityRespectsArmyRatiosAndRevisedModifiers() {
        val p2v1 = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 3, defendersArmies = 1)
        val p3v1 = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 4, defendersArmies = 1)
        val p1v1 = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 2, defendersArmies = 1)
        assertTrue(p3v1 > p2v1 && p2v1 > p1v1)

        val even = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 6, defendersArmies = 5)
        val strong = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 11, defendersArmies = 5)
        val weak = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 4, defendersArmies = 5)
        assertTrue(strong > even && even > weak)

        // Attack bonuses increase odds; Capital 3-die & Airfield defense decrease odds
        val base = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 7, defendersArmies = 5)
        val atkBonus = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 7, defendersArmies = 5, atkBonusDie = true)
        val atkAir = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 7, defendersArmies = 5, atkAirfield = true)
        val capDef = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 7, defendersArmies = 5, isCapital3d = true)
        val defAir = RiskBotAi.estimateConquestProbability(attackersTotalArmies = 7, defendersArmies = 5, defAirfield = true)

        assertTrue(atkBonus > base)
        assertTrue(atkAir > base)
        assertTrue(capDef < base)
        assertTrue(defAir < base)
    }

    @Test
    fun difficultyScalingChangesRiskTakingOnMatchWinningAndObjectiveClinches() {
        val base = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Commander", 0, ready = true, host = true, avatarId = 0, isBot = true, botDifficulty = RiskBotDifficulty.HARD.name),
                LobbySeat("p2", "Rival", 1, ready = true, host = false, avatarId = 1, isBot = true, botDifficulty = RiskBotDifficulty.MEDIUM.name),
            ),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(11),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        // 1. 3 vs 2 on Kamchatka (win prob ~0.36):
        // When Kamchatka is P2's LAST territory (MATCH_WINNING), HARD (0.22 gate) and MEDIUM (0.35 gate) strike immediately,
        // while EASY (0.50 gate) plays cautious and passes!
        val lastTerrBoard = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "kamchatka" -> def.id to RiskTerritoryState(def.id, p2.id, 2)
                "alaska" -> def.id to RiskTerritoryState(def.id, p1.id, 3)
                else -> def.id to RiskTerritoryState(def.id, p1.id, 1)
            }
        }
        val hardWinState = base.copy(
            phase = RiskPhase.ATTACK.name,
            territories = lastTerrBoard,
            players = listOf(p1.copy(reinforcementsRemaining = 0, botDifficulty = RiskBotDifficulty.HARD.name), p2.copy(reinforcementsRemaining = 0)),
        )
        val hardWinAction = RiskBotAi.chooseNextAction(hardWinState, Random(1))!!
        assertEquals("HARD must take ~36% match-winning blitz instead of passing", RiskActionTypes.BLITZ, hardWinAction.actionType)
        assertEquals("kamchatka", hardWinAction.toId)

        val medWinState = hardWinState.copy(
            players = listOf(p1.copy(reinforcementsRemaining = 0, botDifficulty = RiskBotDifficulty.MEDIUM.name), p2.copy(reinforcementsRemaining = 0)),
        )
        val medWinAction = RiskBotAi.chooseNextAction(medWinState, Random(1))!!
        assertEquals("MEDIUM must take ~36% match-winning blitz", RiskActionTypes.BLITZ, medWinAction.actionType)

        val easyWinState = hardWinState.copy(
            players = listOf(p1.copy(reinforcementsRemaining = 0, botDifficulty = RiskBotDifficulty.EASY.name), p2.copy(reinforcementsRemaining = 0)),
        )
        val easyWinAction = RiskBotAi.chooseNextAction(easyWinState, Random(1))!!
        assertEquals("EASY stays conservative at ~36% odds", RiskActionTypes.END_ATTACK, easyWinAction.actionType)

        // 2. Identical 3 vs 2 when P2 owns multiple territories & no card grab urgency -> STANDARD_EXPANSION holds even on HARD!
        val nonWinningBoard = lastTerrBoard + mapOf(
            "japan" to RiskTerritoryState("japan", p2.id, 3),
            "irkutsk" to RiskTerritoryState("irkutsk", p2.id, 3),
        )
        val standardHardState = hardWinState.copy(
            territories = nonWinningBoard,
            conqueredTerritoryThisTurn = true,
        )
        val standardAction = RiskBotAi.chooseNextAction(standardHardState, Random(1))!!
        assertEquals("HARD does NOT waste 3v2 on low-stakes standard expansion", RiskActionTypes.END_ATTACK, standardAction.actionType)
    }

    @Test
    fun revisedObjectiveClinchTriggersCalculatedRiskOnMediumAndHard() {
        val base = setupCapitalsIfNeeded(
            RiskEngine.createNewMatch(
                seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.MEDIUM)),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(17),
            ),
            seed = 17,
        )
        val p1 = base.players[0]
        val p2 = base.players[1]
        val homeCap = base.capitals[p1.id]!!
        val objNa = RiskObjectiveCard(
            id = "obj_na",
            tier = RiskObjectiveTier.MINOR.name,
            type = RiskObjectiveType.CONTROL_NORTH_AMERICA.name,
            rewardType = RiskRewardType.EXTRA_TWO_TROOPS.name,
        )
        val naIds = RiskWorldAtlas.territoriesByContinent[RiskContinent.NORTH_AMERICA]!!.map { it.id }.toSet()
        // p1 holds all of North America except Alaska (guarded by 2 p2 armies) and holds 3 armies in NW Territory (prob ~0.36 vs 2 -> too risky for 0.42),
        // give 4 armies in NW Territory vs 2 in Alaska -> prob ~0.64 (> 0.42 HARD & > 0.52 MEDIUM OBJECTIVE_CLINCH, while < 0.66 STANDARD_EXPANSION HARD!)
        val board = RiskWorldAtlas.territories.associate { def ->
            when {
                def.id == "alaska" -> def.id to RiskTerritoryState(def.id, p2.id, 2)
                def.id == "northwest_territory" -> def.id to RiskTerritoryState(def.id, p1.id, 4)
                def.id in naIds -> def.id to RiskTerritoryState(def.id, p1.id, 2)
                def.id == homeCap -> def.id to RiskTerritoryState(def.id, p1.id, 3)
                else -> def.id to RiskTerritoryState(def.id, p2.id, 3)
            }
        }
        val stateWithObj = base.copy(
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            conqueredTerritoryThisTurn = true,
            objectives = listOf(objNa),
            territories = board,
            players = listOf(
                p1.copy(reinforcementsRemaining = 0, claimedObjectiveIds = emptyList(), botDifficulty = RiskBotDifficulty.HARD.name),
                p2.copy(reinforcementsRemaining = 0),
            ),
        )
        val clinchStrike = RiskBotAi.chooseNextAction(stateWithObj, Random(3))!!
        assertEquals(RiskActionTypes.BLITZ, clinchStrike.actionType)
        assertEquals("alaska", clinchStrike.toId)

        // Classic OCCUPY momentum push: when toTerritoryId borders rich follow-up targets and fromTerritoryId is safer/lower followup,
        // HARD advances a decisive forward stack rather than stalling in the rear.
        val classicBase = RiskEngine.createNewMatch(
            seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.MEDIUM)),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(23),
        )
        val cp1 = classicBase.players[0]
        val cp2 = classicBase.players[1]
        val occupyBoard = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "alberta" -> def.id to RiskTerritoryState(def.id, cp1.id, 10)
                "ontario" -> def.id to RiskTerritoryState(def.id, cp1.id, 0)
                "alaska", "northwest_territory", "western_united_states" ->
                    def.id to RiskTerritoryState(def.id, cp1.id, 2)
                else -> def.id to RiskTerritoryState(def.id, cp2.id, 1)
            }
        }
        val pendingOccupyState = classicBase.copy(
            phase = RiskPhase.OCCUPY.name,
            activePlayerIndex = 0,
            territories = occupyBoard,
            pendingOccupy = com.example.games.risk.model.RiskPendingOccupy("alberta", "ontario", minArmies = 3, maxArmies = 9),
            players = listOf(cp1.copy(reinforcementsRemaining = 0), cp2.copy(reinforcementsRemaining = 0)),
        )
        val occAction = RiskBotAi.chooseNextAction(pendingOccupyState, Random(3))!!
        assertEquals(RiskActionTypes.OCCUPY, occAction.actionType)
        assertEquals("Should push full movable stack forward when origin has zero threat", 9, occAction.count)
    }

    @Test
    fun twoWeakBotsFormTacitCoalitionAgainstStrongLeaderAndNotWhenBalanced() {
        val base = RiskEngine.createNewMatch(
            seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.HARD, RiskBotDifficulty.HARD, RiskBotDifficulty.MEDIUM)),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(33),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]
        val p3 = base.players[2]
        val p4 = base.players[3]

        // 1. Balanced table -> refreshBotMind forms NO tacit coalitions (no random alliances)
        val balancedTerrs = RiskWorldAtlas.territories.mapIndexed { idx, def ->
            val owner = base.players[idx % 4].id
            def.id to RiskTerritoryState(def.id, owner, 3)
        }.toMap()
        val balancedState = base.copy(
            phase = RiskPhase.REINFORCE.name,
            activePlayerIndex = 1,
            territories = balancedTerrs,
            players = base.players.map { it.copy(reinforcementsRemaining = 3) },
        )
        val balancedMind = RiskBotDiplomacy.refreshBotMind(balancedState, balancedState.players[1])
        assertTrue("Balanced board must NOT form random coalitions", balancedMind.tacitAllyIds.isEmpty())

        // 2. Skewed table: P1 (Runaway Leader) owns North America + South America with heavy stacks;
        // P2 holds Asia + Europe edge bordering P3 in Australia; P3/P4 are fellow underdogs.
        val naSaIds = (RiskWorldAtlas.territoriesByContinent[RiskContinent.NORTH_AMERICA].orEmpty() +
            RiskWorldAtlas.territoriesByContinent[RiskContinent.SOUTH_AMERICA].orEmpty()).map { it.id }.toSet()
        val auIds = RiskWorldAtlas.territoriesByContinent[RiskContinent.AUSTRALIA].orEmpty().map { it.id }.toSet()
        val runawayTerrs = RiskWorldAtlas.territories.associate { def ->
            when {
                def.id == "kamchatka" -> def.id to RiskTerritoryState(def.id, p2.id, 7) // Borders p1 in Alaska & p2 in Asia
                def.id == "alaska" -> def.id to RiskTerritoryState(def.id, p1.id, 4)
                def.id == "china" -> def.id to RiskTerritoryState(def.id, p2.id, 6) // Borders p3's 1-army siam? Keep siam p2 and indonesia p3 so p2 borders p3 across siam->indonesia!
                def.id == "siam" -> def.id to RiskTerritoryState(def.id, p2.id, 6)
                def.id == "indonesia" -> def.id to RiskTerritoryState(def.id, p3.id, 1) // Weak neighbor, but p3 is tacit partner!
                def.id in naSaIds -> def.id to RiskTerritoryState(def.id, p1.id, 6)
                def.id in auIds -> def.id to RiskTerritoryState(def.id, p3.id, 3)
                else -> {
                    val owner = if (def.continent == RiskContinent.AFRICA) p4.id else p3.id
                    def.id to RiskTerritoryState(def.id, owner, 3)
                }
            }
        }
        val runawayState = base.copy(
            turnNumber = 3,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 1,
            territories = runawayTerrs,
            players = base.players.map {
                if (it.id == p1.id) {
                    it.copy(reinforcementsRemaining = 0, cards = List(3) { c -> RiskCard("x$c", null, RiskCardType.INFANTRY.name) })
                } else {
                    it.copy(reinforcementsRemaining = 0)
                }
            },
        )

        val p1Mind = RiskBotDiplomacy.refreshBotMind(runawayState, runawayState.players[0])
        assertTrue("Runaway leader P1 does not seek anti-leader coalitions", p1Mind.tacitAllyIds.isEmpty())

        val p2Mind = RiskBotDiplomacy.refreshBotMind(runawayState, runawayState.players[1])
        assertEquals(RiskBotStrategicPlan.CONTAIN_LEADER, p2Mind.strategicPlan)
        assertEquals(p1.id, p2Mind.focusEnemyId)
        assertTrue("Underdog HARD bot P2 must silently team up with an underdog", p2Mind.tacitAllyIds.isNotEmpty())
        assertTrue("Underdogs P2 & P3 should hold quiet borders when mutually aligned", p3.id in p2Mind.tacitAllyIds)

        // When P2's refreshed mind is stored in state, P2 attacks leader P1 (Alaska) rather than gobbling weak tacit partner P3 (Indonesia 6v1)!
        val attackState = runawayState.copy(botMinds = mapOf(p2.id to p2Mind))
        val p2Attack = RiskBotAi.chooseNextAction(attackState, Random(3))!!
        assertEquals(RiskActionTypes.BLITZ, p2Attack.actionType)
        assertEquals("Should strike common leader P1 instead of backstabbing tacit partner P3", "alaska", p2Attack.toId)
    }

    @Test
    fun coalitionPersistsAcrossTurnsWithHysteresisAndFlipsWhenPartnerBecomesNewLeader() {
        val base = RiskEngine.createNewMatch(
            seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.HARD, RiskBotDifficulty.HARD)),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(39),
        )
        val p1 = base.players[0]
        val p2 = base.players[1] // Our HARD strategist Bot A
        val p3 = base.players[2] // Fellow underdog Bot B

        // Turn 2: P1 is #1 leader (~50% share); P2 & P3 align against P1.
        // Turn 3: P1 lost a chunk (now ~36%, still #1 above average); P2's mind must HOLD coalition via hysteresis!
        val turn3Terrs = RiskWorldAtlas.territories.associate { def ->
            when (def.continent) {
                RiskContinent.NORTH_AMERICA, RiskContinent.SOUTH_AMERICA ->
                    def.id to RiskTerritoryState(def.id, p1.id, 4)
                RiskContinent.EUROPE, RiskContinent.AUSTRALIA ->
                    def.id to RiskTerritoryState(def.id, p3.id, 3)
                RiskContinent.AFRICA, RiskContinent.ASIA ->
                    def.id to RiskTerritoryState(def.id, p2.id, 3)
            }
        }
        val initialMind = RiskBotMindState(
            botId = p2.id,
            strategicPlan = RiskBotStrategicPlan.CONTAIN_LEADER,
            focusEnemyId = p1.id,
            tacitAllyIds = listOf(p3.id),
            alignmentFormedTurn = 2,
            lastEvaluatedTurn = 2,
            trustByPlayer = mapOf(p3.id to 16),
            lastPivotReason = RiskBotPivotReason.TWO_WEAK_VS_STRONG,
        )
        val turn3State = base.copy(
            turnNumber = 3,
            phase = RiskPhase.REINFORCE.name,
            activePlayerIndex = 1,
            territories = turn3Terrs,
            botMinds = mapOf(p2.id to initialMind),
            players = base.players.map { it.copy(reinforcementsRemaining = 3) },
        )
        val mindT3 = RiskBotDiplomacy.refreshBotMind(turn3State, turn3State.players[1])
        assertTrue("Coalition must persist steadily while leader remains #1 threat", p3.id in mindT3.tacitAllyIds)
        assertEquals(2, mindT3.alignmentFormedTurn)
        assertEquals(p1.id, mindT3.focusEnemyId)
        assertEquals(RiskBotPivotReason.HOLD_COALITION, mindT3.lastPivotReason)
        assertNull(mindT3.betrayalTargetId)

        // Turn 4: Former underdog partner P3 snowballs into #1 runaway leader (~56% share holding NA + SA + EU),
        // while former leader P1 dropped to #3 underdog! P2 betrays P3 and flips to contain P3 with P1!
        val turn4Terrs = RiskWorldAtlas.territories.associate { def ->
            when {
                def.id == "alaska" -> def.id to RiskTerritoryState(def.id, p3.id, 2)
                def.id == "kamchatka" -> def.id to RiskTerritoryState(def.id, p2.id, 8)
                def.continent == RiskContinent.NORTH_AMERICA ||
                    def.continent == RiskContinent.SOUTH_AMERICA ||
                    def.continent == RiskContinent.EUROPE ->
                    def.id to RiskTerritoryState(def.id, p3.id, 5)
                def.continent == RiskContinent.AFRICA || def.continent == RiskContinent.AUSTRALIA ->
                    def.id to RiskTerritoryState(def.id, p1.id, 2)
                else -> def.id to RiskTerritoryState(def.id, p2.id, 3)
            }
        }
        val turn4State = turn3State.copy(
            turnNumber = 4,
            phase = RiskPhase.ATTACK.name,
            territories = turn4Terrs,
            botMinds = mapOf(p2.id to mindT3),
            players = base.players.map { it.copy(reinforcementsRemaining = 0) },
        )
        val mindT4 = RiskBotDiplomacy.refreshBotMind(turn4State, turn4State.players[1])
        assertFalse("Former partner P3 who became #1 leader must be dropped from tacit allies", p3.id in mindT4.tacitAllyIds)
        assertEquals(p3.id, mindT4.betrayalTargetId)
        assertEquals(p3.id, mindT4.focusEnemyId)
        assertEquals(RiskBotPivotReason.ALLY_BECAME_LEADER, mindT4.lastPivotReason)
        assertTrue("P2 should flip and silently align with weakened P1 against new leader P3", p1.id in mindT4.tacitAllyIds)

        val flipAttack = RiskBotAi.chooseNextAction(turn4State.copy(botMinds = mapOf(p2.id to mindT4)), Random(7))!!
        assertEquals(RiskActionTypes.BLITZ, flipAttack.actionType)
        assertEquals("alaska", flipAttack.toId)
    }

    @Test
    fun botReadsHumanPlayToCooperateAgainstLeaderAndRetaliatesIfHumanBreaksTruce() {
        val base = RiskEngine.createNewMatch(
            seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.HARD, RiskBotDifficulty.MEDIUM), humanFirst = true),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(44),
        )
        val human = base.players[0]
        val bot2 = base.players[1]
        val bot3 = base.players[2]

        // Case A: Bot3 is dominant (#1 holding NA + SA + EU), Human holds AF + AU (~22%), Bot2 holds AS (~25%).
        // Recent aggression shows Human hammered Bot3 (broke continent + took 2 territories) while sparing Bot2.
        val coopTerrs = RiskWorldAtlas.territories.associate { def ->
            when {
                def.id == "siam" -> def.id to RiskTerritoryState(def.id, bot2.id, 7)
                def.id == "indonesia" -> def.id to RiskTerritoryState(def.id, human.id, 1) // Exposed border if Bot2 isn't aligned
                def.id == "kamchatka" -> def.id to RiskTerritoryState(def.id, bot2.id, 8)
                def.id == "alaska" -> def.id to RiskTerritoryState(def.id, bot3.id, 3)
                def.continent == RiskContinent.NORTH_AMERICA ||
                    def.continent == RiskContinent.SOUTH_AMERICA ||
                    def.continent == RiskContinent.EUROPE ->
                    def.id to RiskTerritoryState(def.id, bot3.id, 5)
                def.continent == RiskContinent.AFRICA || def.continent == RiskContinent.AUSTRALIA ->
                    def.id to RiskTerritoryState(def.id, human.id, 3)
                else -> def.id to RiskTerritoryState(def.id, bot2.id, 3)
            }
        }
        val stateA = base.copy(
            turnNumber = 3,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 1,
            territories = coopTerrs,
            recentAggression = listOf(
                RiskTurnAggression(
                    attackerId = human.id,
                    defenderId = bot3.id,
                    turn = 2,
                    attacksCount = 3,
                    defenderArmiesLost = 6,
                    territoriesTaken = 2,
                    brokeContinent = true,
                )
            ),
            players = base.players.map { it.copy(reinforcementsRemaining = 0) },
        )
        val bot2CoopMind = RiskBotDiplomacy.refreshBotMind(stateA, stateA.players[1])
        assertTrue("Bot2 reads Human hitting Bot3 cleanly and cooperates with Human", human.id in bot2CoopMind.tacitAllyIds)
        assertTrue((bot2CoopMind.trustByPlayer[human.id] ?: 0) > 15)
        assertEquals(bot3.id, bot2CoopMind.focusEnemyId)
        assertEquals(RiskBotPivotReason.RECIPROCAL_TRUCE, bot2CoopMind.lastPivotReason)

        // Bot2 spares Human's 1-army Indonesia and hits common enemy Bot3 (Alaska)
        val coopAttack = RiskBotAi.chooseNextAction(stateA.copy(botMinds = mapOf(bot2.id to bot2CoopMind)), Random(9))!!
        assertEquals("alaska", coopAttack.toId)

        // Case B: Human backstabs Bot2 by attacking Siam from Indonesia via real RiskEngine.applyAction!
        val humanTurnTerrs = coopTerrs + mapOf(
            "indonesia" to RiskTerritoryState("indonesia", human.id, 10),
            "siam" to RiskTerritoryState("siam", bot2.id, 1),
        )
        val humanAttackState = stateA.copy(
            turnNumber = 4,
            activePlayerIndex = 0,
            territories = humanTurnTerrs,
            botMinds = mapOf(bot2.id to bot2CoopMind),
        )
        val betrayalOutcome = RiskEngine.applyAction(
            humanAttackState,
            RiskAction(
                senderId = human.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "indonesia",
                toId = "siam",
                manualAttackerDice = listOf(6, 6, 5),
                manualDefenderDice = listOf(1),
            ),
        )
        assertTrue(betrayalOutcome.accepted)
        val bot2AfterHit = betrayalOutcome.state.botMinds[bot2.id]!!
        assertFalse("Human attack immediately revokes Bot2's tacit trust", human.id in bot2AfterHit.tacitAllyIds)
        assertTrue((bot2AfterHit.trustByPlayer[human.id] ?: 0) < 0)
        assertTrue((bot2AfterHit.grudgeUntilTurn[human.id] ?: 0) >= 4)

        // When balanced board refreshes Bot2 on Turn 4 with grudge active -> Human stays excluded from coalition
        val minorLeadTerrs = RiskWorldAtlas.territories.associate { def ->
            when (def.continent) {
                RiskContinent.NORTH_AMERICA -> def.id to RiskTerritoryState(def.id, bot3.id, 4)
                RiskContinent.EUROPE, RiskContinent.ASIA -> def.id to RiskTerritoryState(def.id, bot2.id, 3)
                else -> def.id to RiskTerritoryState(def.id, human.id, 3)
            }
        }
        val grudgeRefreshState = betrayalOutcome.state.copy(territories = minorLeadTerrs, activePlayerIndex = 1)
        val grudgeMind = RiskBotDiplomacy.refreshBotMind(grudgeRefreshState, grudgeRefreshState.players[1])
        assertFalse("Bot2 holds grudge against Human who broke truce", human.id in grudgeMind.tacitAllyIds)

        // Case C: Human is initially tacit partner, then pulls ahead into runaway #1 (>50% share) -> Bot2 betrays Human!
        val humanRunawayTerrs = RiskWorldAtlas.territories.associate { def ->
            when {
                def.id == "siam" -> def.id to RiskTerritoryState(def.id, bot2.id, 9)
                def.id == "indonesia" -> def.id to RiskTerritoryState(def.id, human.id, 2)
                def.continent == RiskContinent.NORTH_AMERICA ||
                    def.continent == RiskContinent.SOUTH_AMERICA ||
                    def.continent == RiskContinent.EUROPE ||
                    def.continent == RiskContinent.AFRICA ->
                    def.id to RiskTerritoryState(def.id, human.id, 5)
                def.continent == RiskContinent.AUSTRALIA ->
                    def.id to RiskTerritoryState(def.id, human.id, 2)
                else -> def.id to RiskTerritoryState(def.id, bot3.id, 2)
            }
        }
        val humanSnowballState = stateA.copy(
            turnNumber = 5,
            activePlayerIndex = 1,
            territories = humanRunawayTerrs,
            botMinds = mapOf(bot2.id to bot2CoopMind.copy(lastEvaluatedTurn = 4)),
        )
        val mindVsRunawayHuman = RiskBotDiplomacy.refreshBotMind(humanSnowballState, humanSnowballState.players[1])
        assertFalse(human.id in mindVsRunawayHuman.tacitAllyIds)
        assertEquals(human.id, mindVsRunawayHuman.betrayalTargetId)
        assertEquals(RiskBotPivotReason.ALLY_BECAME_LEADER, mindVsRunawayHuman.lastPivotReason)
    }

    @Test
    fun smartBetrayalTriggersOnWinningStrikeCardPinataSuspiciousBuildupAndThreatNeutralized() {
        val base = setupCapitalsIfNeeded(
            RiskEngine.createNewMatch(
                seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.MEDIUM, RiskBotDifficulty.EASY)),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
                random = Random(61),
            ),
            seed = 61,
        )
        val b1Hard = base.players[0]
        val b2Med = base.players[1]
        val b3Easy = base.players[2]

        // 1. BORDER_BUILDUP: Tacit partner stacks 8 armies next to HARD Bot1's Ukraine chokepoint with 0 other enemies adjacent -> HARD counters!
        val buildupTerrs = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "ukraine" -> def.id to RiskTerritoryState(def.id, b1Hard.id, 12)
                "southern_europe", "middle_east", "afghanistan", "ural" ->
                    def.id to RiskTerritoryState(def.id, b1Hard.id, 4)
                "scandinavia" -> def.id to RiskTerritoryState(def.id, b2Med.id, 8)
                "northern_europe", "western_europe", "great_britain", "iceland" ->
                    def.id to RiskTerritoryState(def.id, b2Med.id, 2)
                else -> def.id to RiskTerritoryState(def.id, b3Easy.id, 3)
            }
        }
        val b1PrevMind = RiskBotMindState(
            botId = b1Hard.id,
            focusEnemyId = b3Easy.id,
            tacitAllyIds = listOf(b2Med.id),
            alignmentFormedTurn = 1,
            lastEvaluatedTurn = 2,
        )
        val buildupState = base.copy(
            turnNumber = 3,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            capitals = mapOf(b1Hard.id to "ukraine", b2Med.id to "western_europe", b3Easy.id to "japan"),
            territories = buildupTerrs,
            botMinds = mapOf(b1Hard.id to b1PrevMind),
            players = base.players.map { it.copy(reinforcementsRemaining = 0) },
        )
        assertTrue(RiskBotDiplomacy.detectSuspiciousBuildup(buildupState, b1Hard.id, b2Med.id))
        val buildupMind = RiskBotDiplomacy.refreshBotMind(buildupState, buildupState.players[0])
        assertFalse("HARD must drop tacit alignment on ally BORDER_BUILDUP", b2Med.id in buildupMind.tacitAllyIds)
        assertEquals(RiskBotPivotReason.BORDER_BUILDUP, buildupMind.lastPivotReason)

        // 2. While 3rd party (B3) is IMMINENTLY WINNING (2 objectives + Home Cap), HARD stays loyal to weaker tacit ally B2
        val pactSafeTerrs = RiskWorldAtlas.territories.associate { def ->
            when {
                def.id == "japan" -> def.id to RiskTerritoryState(def.id, b3Easy.id, 5)
                def.continent == RiskContinent.NORTH_AMERICA || def.continent == RiskContinent.SOUTH_AMERICA ->
                    def.id to RiskTerritoryState(def.id, b1Hard.id, 4)
                def.continent == RiskContinent.AUSTRALIA ->
                    def.id to RiskTerritoryState(def.id, b2Med.id, 2)
                else -> def.id to RiskTerritoryState(def.id, b3Easy.id, 4)
            }
        }
        val imminentThirdState = base.copy(
            turnNumber = 5,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            capitals = mapOf(b1Hard.id to "alaska", b2Med.id to "brazil", b3Easy.id to "japan"),
            territories = pactSafeTerrs,
            botMinds = mapOf(
                b1Hard.id to RiskBotMindState(
                    botId = b1Hard.id,
                    focusEnemyId = b3Easy.id,
                    tacitAllyIds = listOf(b2Med.id),
                    alignmentFormedTurn = 2,
                    lastEvaluatedTurn = 4,
                )
            ),
            players = listOf(
                b1Hard.copy(reinforcementsRemaining = 0),
                b2Med.copy(reinforcementsRemaining = 0, cards = List(4) { RiskCard("c$it", null, RiskCardType.INFANTRY.name, stars = 2) }),
                b3Easy.copy(reinforcementsRemaining = 0, claimedObjectiveIds = listOf("obj_1", "obj_2")),
            ),
        )
        val loyaltyMind = RiskBotDiplomacy.refreshBotMind(imminentThirdState, imminentThirdState.players[0])
        assertTrue("HARD keeps coalition intact while 3rd party is 1 objective from winning", b2Med.id in loyaltyMind.tacitAllyIds)
        assertNull(loyaltyMind.betrayalTargetId)

        // 3. OPPORTUNISTIC_BETRAYAL vs EASY loyalty on crippled 2-territory 4-card tacit ally in Classic
        val classicBase = RiskEngine.createNewMatch(
            seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.EASY, RiskBotDifficulty.MEDIUM)),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(72),
        )
        val c1 = classicBase.players[0]
        val c2 = classicBase.players[1]
        val c3 = classicBase.players[2]
        val classicTerrs = RiskWorldAtlas.territories.mapIndexed { idx, def ->
            when (def.id) {
                "kamchatka", "japan" -> def.id to RiskTerritoryState(def.id, c2.id, 1)
                "alaska" -> def.id to RiskTerritoryState(def.id, c1.id, 8)
                else -> {
                    val owner = if (idx % 2 == 0) c1.id else c3.id
                    def.id to RiskTerritoryState(def.id, owner, 3)
                }
            }
        }.toMap()
        val pinataMind = RiskBotMindState(
            botId = c1.id,
            focusEnemyId = c3.id,
            tacitAllyIds = listOf(c2.id),
            alignmentFormedTurn = 3,
            lastEvaluatedTurn = 5,
        )
        val pinataState = classicBase.copy(
            turnNumber = 6,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            territories = classicTerrs,
            botMinds = mapOf(c1.id to pinataMind),
            players = listOf(
                c1.copy(reinforcementsRemaining = 0, botDifficulty = RiskBotDifficulty.HARD.name),
                c2.copy(reinforcementsRemaining = 0, cards = List(4) { RiskCard("k$it", null, RiskCardType.INFANTRY.name) }),
                c3.copy(reinforcementsRemaining = 0),
            ),
        )
        val refreshedPinataMind = RiskBotDiplomacy.refreshBotMind(pinataState, pinataState.players[0])
        assertEquals(c2.id, refreshedPinataMind.betrayalTargetId)
        assertEquals(RiskBotPivotReason.OPPORTUNISTIC_BETRAYAL, refreshedPinataMind.lastPivotReason)

        // Execute betrayal strike via RiskBotAi -> RiskEngine executes cleanly WITHOUT exposing any DIPLOMACY log
        val refreshedPinataState = pinataState.copy(botMinds = mapOf(c1.id to refreshedPinataMind))
        val attackAct = RiskBotAi.chooseNextAction(refreshedPinataState, Random(5))!!
        assertEquals(RiskActionTypes.BLITZ, attackAct.actionType)
        assertTrue(attackAct.toId in setOf("kamchatka", "japan"))
        val attackOutcome = RiskEngine.applyAction(refreshedPinataState, attackAct, Random(5))
        assertTrue(attackOutcome.accepted)
        assertTrue("Zero DIPLOMACY logs should appear", attackOutcome.state.battleLog.none { it.category == "DIPLOMACY" })

        // EASY stays loyal on same card-pinata scenario
        val easyDecision = RiskBotDiplomacy.evaluateMidTurnBetrayal(
            pinataState,
            pinataState.players[0].copy(botDifficulty = RiskBotDifficulty.EASY.name),
            c2.id,
            RiskBotDifficulty.EASY,
            pinataMind,
        )
        assertEquals(RiskBotDiplomacy.TacitAllyDecision.KeepTacitAlly, easyDecision)
    }

    @Test
    fun botMindsClearAtTwoPlayersAndRoundTripThroughAllCodecs() {
        val base = RiskEngine.createNewMatch(
            seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.MEDIUM, RiskBotDifficulty.EASY)),
            mode = GameMode.ONLINE,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            sessionId = "DIP777",
            random = Random(81),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]
        val p3 = base.players[2]

        val enriched = base.copy(
            phase = RiskPhase.ATTACK.name,
            turnNumber = 4,
            botMinds = mapOf(
                p1.id to RiskBotMindState(
                    botId = p1.id,
                    strategicPlan = RiskBotStrategicPlan.CONTAIN_LEADER,
                    focusEnemyId = p3.id,
                    tacitAllyIds = listOf(p2.id),
                    alignmentFormedTurn = 2,
                    lastEvaluatedTurn = 4,
                    trustByPlayer = mapOf(p2.id to 24, p3.id to -35),
                    betrayalTargetId = null,
                    lastPivotReason = RiskBotPivotReason.RECIPROCAL_TRUCE,
                    grudgeUntilTurn = mapOf(p3.id to 7),
                )
            ),
            recentAggression = listOf(
                RiskTurnAggression(
                    attackerId = p2.id,
                    defenderId = p3.id,
                    turn = 3,
                    attacksCount = 2,
                    defenderArmiesLost = 4,
                    territoriesTaken = 1,
                    brokeContinent = true,
                    hitCapitalOrCity = false,
                )
            ),
            territories = base.territories.mapValues { (tid, t) ->
                when (tid) {
                    "alaska" -> RiskTerritoryState(tid, p1.id, 15)
                    "kamchatka" -> RiskTerritoryState(tid, p3.id, 1) // p3's ONLY territory!
                    else -> RiskTerritoryState(tid, if (t.territoryId == "brazil") p2.id else p1.id, 2)
                }
            },
        )

        // Verify Moshi JSON & Firestore Map codecs round-trip botMinds and recentAggression cleanly
        val fromJson = RiskStateCodec.stateFromJson(RiskStateCodec.stateToJson(enriched))!!
        assertEquals(enriched.botMinds, fromJson.botMinds)
        assertEquals(enriched.recentAggression, fromJson.recentAggression)

        val fromFirestore = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = enriched.sessionId,
            turnNumber = enriched.turnNumber,
            phase = enriched.phase,
            revision = enriched.revision,
            map = RiskStateCodec.encodeStateToFirestoreMap(enriched, redactSecrets = false),
        )!!
        assertEquals(enriched.botMinds, fromFirestore.botMinds)
        assertEquals(enriched.recentAggression, fromFirestore.recentAggression)

        // Eliminating p3 leaves 2 players -> tacit allies & eliminated IDs clear cleanly
        val killP3 = RiskEngine.applyAction(
            enriched,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                manualAttackerDice = listOf(6, 6, 5),
                manualDefenderDice = listOf(1),
            ),
        )
        assertTrue(killP3.accepted)
        val postMind = killP3.state.botMinds[p1.id]!!
        assertTrue("2-player endgame must clear tacit allies", postMind.tacitAllyIds.isEmpty())
        assertNull("Eliminated player must be removed from focusEnemyId", postMind.focusEnemyId)
        assertTrue(killP3.state.battleLog.none { it.category == "DIPLOMACY" })
    }

    @Test
    fun multiBotSimulationsAdvance300StepsInClassicAndRevisedWithoutRejectedActions() {
        for (mode in listOf(RiskVictoryMode.WORLD_DOMINATION, RiskVictoryMode.REVISED_COMMAND_ROOM)) {
            var state = RiskEngine.createNewMatch(
                seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.HARD, RiskBotDifficulty.MEDIUM, RiskBotDifficulty.EASY)),
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = mode,
                random = Random(if (mode == RiskVictoryMode.WORLD_DOMINATION) 901 else 902),
            )
            val rng = Random(909)
            var steps = 0
            while (steps < 300 && state.phaseEnum() != RiskPhase.GAME_OVER) {
                val action = RiskBotAi.chooseNextAction(state, rng)
                assertNotNull("Bot stalled at step $steps (${mode.name} / ${state.phase})", action)
                val outcome = RiskEngine.applyAction(state, action!!, rng)
                assertTrue(
                    "Bot action ${action.actionType} rejected at step $steps (${mode.name}): ${outcome.errorMessage}",
                    outcome.accepted,
                )
                state = outcome.state
                steps++
            }
            assertTrue("Expected multi-turn progression in ${mode.name}", state.turnNumber >= 2 || state.phaseEnum() == RiskPhase.GAME_OVER)
            assertTrue("Expected significant action throughput", state.revision >= 40)
            assertTrue("Expected bots to maintain internal botMinds", state.botMinds.isNotEmpty())
            assertTrue("Expected zero DIPLOMACY entries in visible battleLog", state.battleLog.none { it.category == "DIPLOMACY" })
        }
    }
}
