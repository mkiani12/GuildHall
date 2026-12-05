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
import com.example.games.risk.model.RiskAlliancePact
import com.example.games.risk.model.RiskAllianceProposal
import com.example.games.risk.model.RiskBetrayalRecord
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskDiplomacyReason
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskObjectiveTier
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskRewardType
import com.example.games.risk.model.RiskTerritoryState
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
    fun botsFormSmartAlliancesAgainstRunawayLeaderAndNotWhenBalanced() {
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

        // Balanced table -> deterministic chooseAllianceProposal returns null (no random alliances)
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
        assertNull("Balanced board should NOT trigger needless alliance proposals", RiskBotDiplomacy.chooseAllianceProposal(balancedState, balancedState.players[1], RiskBotDifficulty.HARD))

        // Skewed table: P1 (Runaway Leader) owns North America + South America + heavy stacks; P2/P3/P4 hold smaller shares
        val naSaIds = (RiskWorldAtlas.territoriesByContinent[RiskContinent.NORTH_AMERICA].orEmpty() +
            RiskWorldAtlas.territoriesByContinent[RiskContinent.SOUTH_AMERICA].orEmpty()).map { it.id }.toSet()
        val otherIds = RiskWorldAtlas.territories.map { it.id }.filter { it !in naSaIds }
        val runawayTerrs = RiskWorldAtlas.territories.associate { def ->
            when {
                def.id in naSaIds -> def.id to RiskTerritoryState(def.id, p1.id, 6)
                else -> {
                    val idx = otherIds.indexOf(def.id)
                    val owner = listOf(p2.id, p3.id, p4.id)[idx % 3]
                    def.id to RiskTerritoryState(def.id, owner, 3)
                }
            }
        }
        val runawayState = base.copy(
            turnNumber = 3,
            phase = RiskPhase.REINFORCE.name,
            activePlayerIndex = 1,
            territories = runawayTerrs,
            players = base.players.map { if (it.id == p1.id) it.copy(reinforcementsRemaining = 0, cards = List(3) { c -> RiskCard("x$c", null, RiskCardType.INFANTRY.name) }) else it.copy(reinforcementsRemaining = 3) },
        )

        // Leader P1 never proposes an anti-leader pact
        assertNull(RiskBotDiplomacy.chooseAllianceProposal(runawayState, runawayState.players[0], RiskBotDifficulty.HARD))

        // P2 (HARD) proposes an alliance against P1
        val proposalAction = RiskBotDiplomacy.chooseAllianceProposal(runawayState, runawayState.players[1], RiskBotDifficulty.HARD)
        assertNotNull("Expected underdog HARD bot to propose coalition against runaway leader", proposalAction)
        assertEquals(RiskActionTypes.PROPOSE_ALLIANCE, proposalAction!!.actionType)
        assertEquals(p1.id, proposalAction.targetPlayerId)
        assertEquals(RiskDiplomacyReason.STOP_LEADER, proposalAction.reasonCode)

        val afterPropose = RiskEngine.applyAction(runawayState, proposalAction)
        assertTrue(afterPropose.accepted)
        assertEquals(1, afterPropose.state.allianceProposals.size)

        // Recipient bot deterministically evaluates and accepts the containment pact
        val botReply = RiskBotAi.choosePendingBotDiplomacyAction(afterPropose.state)
        assertNotNull(botReply)
        assertEquals(RiskActionTypes.RESPOND_ALLIANCE, botReply!!.actionType)
        assertTrue("Partner bot should rationally accept anti-leader pact", botReply.accept)

        val afterAccept = RiskEngine.applyAction(afterPropose.state, botReply)
        assertTrue(afterAccept.accepted)
        assertTrue(afterAccept.state.alliances.isNotEmpty())
        assertEquals(p1.id, afterAccept.state.alliances.first().targetPlayerId)
    }

    @Test
    fun botsAcceptBeneficialHumanPactsAndDeclineRunawayOrBetrayerHumans() {
        val base = RiskEngine.createNewMatch(
            seats = seats(listOf(RiskBotDifficulty.HARD, RiskBotDifficulty.HARD, RiskBotDifficulty.MEDIUM), humanFirst = true),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(44),
        )
        val human = base.players[0]
        val bot2 = base.players[1]
        val bot3 = base.players[2]

        // Case A: Bot3 is the runaway leader; Human & Bot2 both border Bot3 -> Human proposes to Bot2 -> Bot2 ACCEPTS
        val b3LeaderTerrs = RiskWorldAtlas.territories.associate { def ->
            when (def.continent) {
                RiskContinent.NORTH_AMERICA, RiskContinent.SOUTH_AMERICA, RiskContinent.EUROPE ->
                    def.id to RiskTerritoryState(def.id, bot3.id, 5)
                RiskContinent.AFRICA, RiskContinent.AUSTRALIA ->
                    def.id to RiskTerritoryState(def.id, human.id, 3)
                RiskContinent.ASIA ->
                    def.id to RiskTerritoryState(def.id, bot2.id, 4)
            }
        }
        val stateA = base.copy(
            turnNumber = 4,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            territories = b3LeaderTerrs,
            players = base.players.map { it.copy(reinforcementsRemaining = 0) },
        )
        val humanOfferA = RiskEngine.applyAction(
            stateA,
            RiskAction(
                senderId = human.id,
                actionType = RiskActionTypes.PROPOSE_ALLIANCE,
                toId = bot2.id,
                targetPlayerId = bot3.id,
                reasonCode = RiskDiplomacyReason.PLAYER_INITIATED,
            ),
        )
        assertTrue(humanOfferA.accepted)
        val replyA = RiskBotAi.choosePendingBotDiplomacyAction(humanOfferA.state)!!
        assertTrue("Bot2 should accept Human's mutual defense pact against dominant Bot3", replyA.accept)

        // Case B: Same board, EXCEPT Human previously betrayed Bot2 (non-imminent third party below 0.48 -> actually Bot3 has high share here; test when Bot3 is merely slightly ahead, not imminent win!)
        val noImminentTerrs = RiskWorldAtlas.territories.associate { def ->
            when (def.continent) {
                RiskContinent.NORTH_AMERICA -> def.id to RiskTerritoryState(def.id, bot3.id, 4)
                RiskContinent.EUROPE, RiskContinent.ASIA -> def.id to RiskTerritoryState(def.id, bot2.id, 3)
                else -> def.id to RiskTerritoryState(def.id, human.id, 3)
            }
        }
        val betrayedState = stateA.copy(
            territories = noImminentTerrs,
            betrayals = listOf(RiskBetrayalRecord(human.id, bot2.id, turn = 2, RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL)),
        )
        val offerFromBetrayer = RiskEngine.applyAction(
            betrayedState,
            RiskAction(
                senderId = human.id,
                actionType = RiskActionTypes.PROPOSE_ALLIANCE,
                toId = bot2.id,
                targetPlayerId = bot3.id,
                reasonCode = RiskDiplomacyReason.PLAYER_INITIATED,
            ),
        )
        val replyB = RiskBotAi.choosePendingBotDiplomacyAction(offerFromBetrayer.state)!!
        assertFalse("HARD Bot2 must reject Human who previously betrayed them", replyB.accept)

        // Case C: Human IS the runaway leader (>48% share) proposing to Bot2 -> Bot2 DECLINES
        val humanRunawayTerrs = RiskWorldAtlas.territories.associate { def ->
            when (def.continent) {
                RiskContinent.NORTH_AMERICA, RiskContinent.SOUTH_AMERICA, RiskContinent.EUROPE, RiskContinent.AFRICA ->
                    def.id to RiskTerritoryState(def.id, human.id, 5)
                RiskContinent.ASIA -> def.id to RiskTerritoryState(def.id, bot2.id, 2)
                RiskContinent.AUSTRALIA -> def.id to RiskTerritoryState(def.id, bot3.id, 2)
            }
        }
        val stateC = stateA.copy(territories = humanRunawayTerrs)
        val offerFromRunaway = RiskEngine.applyAction(
            stateC,
            RiskAction(
                senderId = human.id,
                actionType = RiskActionTypes.PROPOSE_ALLIANCE,
                toId = bot2.id,
                targetPlayerId = bot3.id,
                reasonCode = RiskDiplomacyReason.PLAYER_INITIATED,
            ),
        )
        val replyC = RiskBotAi.choosePendingBotDiplomacyAction(offerFromRunaway.state)!!
        assertFalse("Bot2 must decline pact requested by runaway leader Human", replyC.accept)
    }

    @Test
    fun smartBetrayalTriggersOnStateShiftsAndHonorsOngoingRealThreats() {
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

        // 1. BORDER_BUILDUP: Ally stacks 8 armies next to HARD Bot1's Ukraine chokepoint with 0 other enemies adjacent -> HARD detects buildup & reacts!
        val pact12 = RiskAlliancePact(b1Hard.id, b2Med.id, targetPlayerId = b3Easy.id, formedTurn = 1, reasonCode = RiskDiplomacyReason.STOP_LEADER)
        val buildupTerrs = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "ukraine" -> def.id to RiskTerritoryState(def.id, b1Hard.id, 12)
                "southern_europe", "middle_east", "afghanistan", "ural" ->
                    def.id to RiskTerritoryState(def.id, b1Hard.id, 4)
                // B2 masses 8 armies on Scandinavia/Northern Europe touching Ukraine & only friendly B2 territories!
                "scandinavia" -> def.id to RiskTerritoryState(def.id, b2Med.id, 8)
                "northern_europe", "western_europe", "great_britain", "iceland" ->
                    def.id to RiskTerritoryState(def.id, b2Med.id, 2)
                else -> def.id to RiskTerritoryState(def.id, b3Easy.id, 3)
            }
        }
        val buildupState = base.copy(
            turnNumber = 3,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            alliances = listOf(pact12),
            capitals = mapOf(b1Hard.id to "ukraine", b2Med.id to "western_europe", b3Easy.id to "japan"),
            territories = buildupTerrs,
            players = base.players.map { it.copy(reinforcementsRemaining = 0) },
        )
        assertTrue(RiskBotDiplomacy.detectSuspiciousBuildup(buildupState, b1Hard.id, b2Med.id))
        val buildupDecision = RiskBotDiplomacy.evaluateBetrayalDecision(buildupState, buildupState.players[0], b2Med.id, RiskBotDifficulty.HARD)
        assertTrue("HARD bot must counter ally BORDER_BUILDUP, got $buildupDecision", buildupDecision !is RiskBotDiplomacy.BetrayalDecision.KeepAlliance)

        // 2. While 3rd party (B3) is IMMINENTLY WINNING (2 objectives + Home Cap), HARD stays loyal to ally B2 even if B2 is weaker/exposed
        val pactSafeTerrs = RiskWorldAtlas.territories.associate { def ->
            when (def.continent) {
                RiskContinent.NORTH_AMERICA, RiskContinent.SOUTH_AMERICA ->
                    def.id to RiskTerritoryState(def.id, b1Hard.id, 4)
                RiskContinent.AUSTRALIA ->
                    def.id to RiskTerritoryState(def.id, b2Med.id, 2)
                else -> def.id to RiskTerritoryState(def.id, b3Easy.id, 4)
            }
        }
        val imminentThirdState = base.copy(
            turnNumber = 5,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            alliances = listOf(RiskAlliancePact(b1Hard.id, b2Med.id, targetPlayerId = b3Easy.id, formedTurn = 2)),
            capitals = mapOf(b1Hard.id to "alaska", b2Med.id to "brazil", b3Easy.id to "japan"),
            territories = pactSafeTerrs,
            players = listOf(
                b1Hard.copy(reinforcementsRemaining = 0),
                b2Med.copy(reinforcementsRemaining = 0, cards = List(4) { RiskCard("c$it", null, RiskCardType.INFANTRY.name, stars = 2) }),
                b3Easy.copy(reinforcementsRemaining = 0, claimedObjectiveIds = listOf("obj_1", "obj_2")),
            ),
        )
        // B3 holds "japan" (its Home Cap) -> B3 has 2 objectives + Home Cap! Also make sure B2 isn't adjacent as a non-enemy-free buildup
        val fixedImminentTerrs = imminentThirdState.territories + mapOf("japan" to RiskTerritoryState("japan", b3Easy.id, 5))
        val loyaltyCheck = RiskBotDiplomacy.evaluateBetrayalDecision(
            imminentThirdState.copy(territories = fixedImminentTerrs),
            imminentThirdState.players[0],
            b2Med.id,
            RiskBotDifficulty.HARD,
        )
        assertEquals("HARD must NOT betray ally while 3rd party is 1 objective from winning", RiskBotDiplomacy.BetrayalDecision.KeepAlliance, loyaltyCheck)

        // 3. OPPORTUNISTIC_BETRAYAL vs EASY loyalty when 3rd party is NOT runaway & Ally B2 is a 2-territory crippled 4-card pinata in Classic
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
        val pinataState = classicBase.copy(
            turnNumber = 6,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            alliances = listOf(RiskAlliancePact(c1.id, c2.id, targetPlayerId = c3.id, formedTurn = 3)),
            territories = classicTerrs,
            players = listOf(
                c1.copy(reinforcementsRemaining = 0, botDifficulty = RiskBotDifficulty.HARD.name),
                c2.copy(reinforcementsRemaining = 0, cards = List(4) { RiskCard("k$it", null, RiskCardType.INFANTRY.name) }),
                c3.copy(reinforcementsRemaining = 0),
            ),
        )
        val hardDecision = RiskBotDiplomacy.evaluateBetrayalDecision(pinataState, pinataState.players[0], c2.id, RiskBotDifficulty.HARD)
        assertTrue("HARD betrays crippled 4-card ally in balanced board, got $hardDecision", hardDecision is RiskBotDiplomacy.BetrayalDecision.BetrayNow)

        // EASY stays loyal on the same crippled-ally card pinata scenario
        val easyPinataState = pinataState.copy(
            players = listOf(
                c1.copy(reinforcementsRemaining = 0, botDifficulty = RiskBotDifficulty.EASY.name),
                c2.copy(reinforcementsRemaining = 0, cards = List(4) { RiskCard("k$it", null, RiskCardType.INFANTRY.name) }),
                c3.copy(reinforcementsRemaining = 0),
            ),
        )
        val easyDecision = RiskBotDiplomacy.evaluateBetrayalDecision(easyPinataState, easyPinataState.players[0], c2.id, RiskBotDifficulty.EASY)
        assertEquals("EASY must remain loyal instead of opportunistic card betrayal", RiskBotDiplomacy.BetrayalDecision.KeepAlliance, easyDecision)

        // Execute attack via RiskBotAi -> RiskEngine logs BETRAYAL & emits RiskDiplomacyEvent("BETRAYAL")
        val attackAct = RiskBotAi.chooseNextAction(pinataState, Random(5))!!
        assertEquals(RiskActionTypes.BLITZ, attackAct.actionType)
        assertTrue(attackAct.toId in setOf("kamchatka", "japan"))
        val attackOutcome = RiskEngine.applyAction(pinataState, attackAct, Random(5))
        assertTrue(attackOutcome.accepted)
        assertEquals("BETRAYAL", attackOutcome.diplomacyEvent?.type)
        assertTrue(attackOutcome.state.battleLog.any { it.category == "DIPLOMACY" && it.summary.startsWith("BETRAYAL!") })
        assertTrue(attackOutcome.state.hasBetrayed(c1.id, c2.id))

        // 4. ALLY_BECAME_LEADER: Former ally c2 snowballs into dominant #1 leader (~46% share, holding continents) -> HARD & MEDIUM turn on c2
        val snowballTerrs = RiskWorldAtlas.territories.associate { def ->
            when {
                def.continent == RiskContinent.NORTH_AMERICA || def.continent == RiskContinent.SOUTH_AMERICA || def.continent == RiskContinent.EUROPE ->
                    def.id to RiskTerritoryState(def.id, c2.id, 4)
                def.continent == RiskContinent.ASIA ->
                    def.id to RiskTerritoryState(def.id, c1.id, 4)
                else ->
                    def.id to RiskTerritoryState(def.id, c3.id, 3)
            }
        } + mapOf("alaska" to RiskTerritoryState("alaska", c2.id, 2), "kamchatka" to RiskTerritoryState("kamchatka", c1.id, 8))
        val snowballState = classicBase.copy(
            turnNumber = 6,
            phase = RiskPhase.ATTACK.name,
            activePlayerIndex = 0,
            alliances = listOf(RiskAlliancePact(c1.id, c2.id, targetPlayerId = c3.id, formedTurn = 3)),
            territories = snowballTerrs,
            players = listOf(
                c1.copy(reinforcementsRemaining = 0, botDifficulty = RiskBotDifficulty.HARD.name),
                c2.copy(reinforcementsRemaining = 0),
                c3.copy(reinforcementsRemaining = 0),
            ),
        )
        val snowballHard = RiskBotDiplomacy.evaluateBetrayalDecision(snowballState, snowballState.players[0], c2.id, RiskBotDifficulty.HARD)
        assertTrue(
            "HARD turns on ally who snowballed into runaway leader, got $snowballHard",
            snowballHard is RiskBotDiplomacy.BetrayalDecision.BetrayNow && snowballHard.reasonCode == RiskDiplomacyReason.ALLY_BECAME_LEADER,
        )
    }

    @Test
    fun diplomacyClearsAtTwoPlayersAndRoundTripsThroughAllCodecs() {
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
            alliances = listOf(RiskAlliancePact(p1.id, p2.id, targetPlayerId = p3.id, formedTurn = 3, reasonCode = RiskDiplomacyReason.STOP_LEADER)),
            allianceProposals = listOf(RiskAllianceProposal("prop_1", p3.id, p2.id, targetPlayerId = p1.id, proposedTurn = 4, reasonCode = RiskDiplomacyReason.SECURE_FLANK)),
            betrayals = listOf(RiskBetrayalRecord(p3.id, p1.id, turn = 2, reasonCode = RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL)),
            diplomacyCooldowns = mapOf("${p3.id}->${p1.id}" to 7),
            lastProposalTurnByPlayer = mapOf(p3.id to 4),
            territories = base.territories.mapValues { (tid, t) ->
                when (tid) {
                    "alaska" -> RiskTerritoryState(tid, p1.id, 15)
                    "kamchatka" -> RiskTerritoryState(tid, p3.id, 1) // p3's ONLY territory!
                    else -> RiskTerritoryState(tid, if (t.territoryId == "brazil") p2.id else p1.id, 2)
                }
            },
        )

        // Verify JSON & Firestore codecs preserve every diplomacy state & action field
        val fromJson = RiskStateCodec.stateFromJson(RiskStateCodec.stateToJson(enriched))!!
        assertEquals(enriched.alliances, fromJson.alliances)
        assertEquals(enriched.allianceProposals, fromJson.allianceProposals)
        assertEquals(enriched.betrayals, fromJson.betrayals)
        assertEquals(enriched.diplomacyCooldowns, fromJson.diplomacyCooldowns)
        assertEquals(enriched.lastProposalTurnByPlayer, fromJson.lastProposalTurnByPlayer)

        val fromFirestore = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = enriched.sessionId,
            turnNumber = enriched.turnNumber,
            phase = enriched.phase,
            revision = enriched.revision,
            map = RiskStateCodec.encodeStateToFirestoreMap(enriched),
        )!!
        assertEquals(enriched.alliances, fromFirestore.alliances)
        assertEquals(enriched.allianceProposals, fromFirestore.allianceProposals)
        assertEquals(enriched.betrayals, fromFirestore.betrayals)
        assertEquals(enriched.diplomacyCooldowns, fromFirestore.diplomacyCooldowns)
        assertEquals(enriched.lastProposalTurnByPlayer, fromFirestore.lastProposalTurnByPlayer)

        val proposeAction = RiskAction(
            senderId = p1.id,
            actionType = RiskActionTypes.PROPOSE_ALLIANCE,
            toId = p2.id,
            targetPlayerId = p3.id,
            proposalId = "prop_x",
            accept = false,
            reasonCode = RiskDiplomacyReason.CONTAIN_OBJECTIVES,
        )
        val decodedAction = RiskStateCodec.decodeAction(
            actionId = "act1",
            senderUid = p1.id,
            actionType = RiskActionTypes.PROPOSE_ALLIANCE,
            payload = RiskStateCodec.encodeActionPayload(proposeAction),
        )
        assertEquals(proposeAction.targetPlayerId, decodedAction.targetPlayerId)
        assertEquals(proposeAction.proposalId, decodedAction.proposalId)
        assertEquals(proposeAction.accept, decodedAction.accept)
        assertEquals(proposeAction.reasonCode, decodedAction.reasonCode)

        // Eliminating p3 leaves 2 players -> all pacts dissolve for final showdown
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
        assertTrue("2-player endgame must clear all alliances", killP3.state.alliances.isEmpty())
        assertTrue("2-player endgame must clear all proposals", killP3.state.allianceProposals.isEmpty())
        assertTrue(killP3.state.battleLog.any { it.category == "DIPLOMACY" && it.summary.contains("Final showdown") })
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
        }
    }
}
