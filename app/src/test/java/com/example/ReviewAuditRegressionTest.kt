package com.example

import com.example.core.multiplayer.firebase.redactFirestorePathPii
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.nearby.NearbyEndpointAuthRegistry
import com.example.core.multiplayer.nearby.NearbySeatReconciler
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowCrossroadsEngine
import com.example.games.deadofwinter.engine.DowCrossroadsTriggerContext
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowNoiseDieRoll
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.model.DowTriggerType
import com.example.games.haftkhabis.engine.HaftKhabisEngine
import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisLobbyConfig
import com.example.games.haftkhabis.model.HaftKhabisMatchMode
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.model.HaftKhabisRules
import com.example.games.haftkhabis.model.HaftKhabisSeatDraft
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.engine.MonopolySeatSpec
import com.example.games.monopoly.model.MonopolyAuctionState
import com.example.games.monopoly.model.MonopolyDebtState
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.model.MonopolyToken
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.engine.CatanSeatSpec
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanStateCodec
import com.example.games.deadofwinter.model.DowActiveCrossroads
import com.example.games.monopoly.model.MonopolyCardDeck
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridPlant
import com.example.games.powergrid.model.PowerGridSeatConfig
import com.example.games.powergrid.model.PowerGridStateCodec
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Targeted regression tests for verified fixes from the DeepSeek v1.8.1 audit pass:
 * - SEC-03: NearbyEndpointAuthRegistry bot-ID rejection & match-seat lock; NearbySeatReconciler pure-bot guard.
 * - SEC-11: Firestore path PII redaction for privateVoice/{uid}/packets/{id}.
 * - GAME-14: Dead of Winter Ruckus Burley (active cost-4 ability) still rolls exposure on ordinary attacks.
 * - GAME-17: Dead of Winter Search honors pre-selected action.noise tokens and draws extra cards.
 * - GAME-18: Dead of Winter Search log hides kept item name publicly and redacts keptItemId for non-owners.
 * - GAME-22: Dead of Winter Crossroads pilot detection ignores non-pilot movement survivors.
 * - GAME-27: Risk Classic END_ATTACK / END_TURN do not soft-lock at troop supply cap with >= 6 cards.
 * - GAME-28: Monopoly CollectFromEachPlayer shortfall chains DEBT_RECOVERY sequentially across debtors.
 * - GAME-29: Monopoly declareBankruptcy is blocked during AUCTION phase.
 * - GAME-30: Haft Khabis 5-player deal always selects a non-special starter discard card.
 */
class ReviewAuditRegressionTest {

    @Test
    fun nearbyRegistryRejectsBotSeatClaimsAndLocksLiveMatchSeats() {
        val registry = NearbyEndpointAuthRegistry()
        registry.reset(hostPlayerId = "host_p0")

        // Reserved bot ID prefixes are rejected in HELLO and authoritative rebind
        val botHello = registry.authenticateHello("ep_bad", "bot_1", presentedToken = null)
        assertTrue(botHello is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        val catanBotHello = registry.authenticateHello("ep_bad", "catan_bot_2", presentedToken = null)
        assertTrue(catanBotHello is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        // Lock match seats: only p1 is a human seat; bot_seat is a pure bot seat
        registry.lockMatchSeats(
            allowedHumanPlayerIds = setOf("p1"),
            botPlayerIds = setOf("bot_seat"),
        )
        val pureBotClaim = registry.authenticateHello("ep_bad", "bot_seat", presentedToken = null)
        assertTrue(pureBotClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        val strangerClaim = registry.authenticateHello("ep_stranger", "p_new_999", presentedToken = null)
        assertTrue(strangerClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        // Legitimate locked human seat p1 is still accepted
        val validClaim = registry.authenticateHello("ep_p1", "p1", presentedToken = null)
        assertTrue(validClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        assertEquals(setOf("ep_p1"), registry.authenticatedEndpoints())

        // Rebind to pure bot seat is rejected even for authenticated endpoint
        assertNull(registry.rebindAuthoritativeSeat("bot_seat", "ep_p1"))
    }

    @Test
    fun nearbySeatReconcilerNeverLetsExactIdClaimPureBotSeat() {
        val seats = listOf(
            NearbySeatReconciler.LiveSeatCandidate(
                playerId = "host_0",
                name = "Host",
                avatarId = 0,
                isHost = true,
                isBot = false,
                isOriginalHumanSeat = true,
                isDisconnected = false,
                isEliminated = false,
            ),
            NearbySeatReconciler.LiveSeatCandidate(
                playerId = "bot_1",
                name = "BotAlpha",
                avatarId = 1,
                isHost = false,
                isBot = true,
                isOriginalHumanSeat = false,
                isDisconnected = false,
                isEliminated = false,
            ),
            NearbySeatReconciler.LiveSeatCandidate(
                playerId = "human_2",
                name = "Nadia",
                avatarId = 2,
                isHost = false,
                isBot = true,
                isOriginalHumanSeat = true,
                isDisconnected = true,
                isEliminated = false,
            ),
        )

        val pureBotAttempt = NearbySeatReconciler.resolveLiveMatchReconnect(
            seats = seats,
            incomingPlayerId = "bot_1",
            incomingName = "BotAlpha",
            incomingAvatarId = 1,
        )
        assertTrue(pureBotAttempt is NearbySeatReconciler.LiveReconnectMatch.RejectedAlreadyInProgress)

        val originalHumanReclaim = NearbySeatReconciler.resolveLiveMatchReconnect(
            seats = seats,
            incomingPlayerId = "human_2",
            incomingName = "Nadia",
            incomingAvatarId = 2,
        )
        assertTrue(originalHumanReclaim is NearbySeatReconciler.LiveReconnectMatch.Reclaimed)
        assertEquals(
            "human_2",
            (originalHumanReclaim as NearbySeatReconciler.LiveReconnectMatch.Reclaimed).canonicalPlayerId,
        )
    }

    @Test
    fun firestorePathRedactionMasksPrivateVoiceInboxAndPacketIds() {
        val redacted = redactFirestorePathPii(
            "onlineRooms/ROOM99/privateVoice/uid_bob_777/packets/pkt_secret_1",
            currentUid = "uid_alice_111",
        )
        assertEquals("onlineRooms/<redacted>/privateVoice/<redacted>/packets/<redacted>", redacted)
    }

    @Test
    fun dowRuckusBurleyOrdinaryAttackStillRollsExposureDie() {
        val ruckusDef = DowContent.survivorById("ruckus_burley")
        assertNotNull("ruckus_burley must exist in DowContent", ruckusDef)
        assertFalse("ruckus_burley ability is active (cost 4), not passive", ruckusDef!!.passive)

        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 77L, crossroadsEnabled = false),
            sessionId = "dow_ruckus_exposure",
        )
        val ruckus = DowSurvivorState(
            instanceId = "surv_ruckus",
            cardId = "ruckus_burley",
            locationId = DowBoard.HOSPITAL,
        )
        val die6 = DowDieInstance(id = "d1", kindId = "standard_d6", faceId = "6", rank = 6, spent = false)
        val state = base.copy(
            activePlayerIndex = 0,
            players = base.players.map { p ->
                if (p.id == "p1") {
                    p.copy(
                        survivors = listOf(ruckus),
                        dice = listOf(die6),
                        unusedDice = listOf(6),
                    )
                } else {
                    p
                }
            },
            locations = base.locations + (
                DowBoard.HOSPITAL to (base.locations[DowBoard.HOSPITAL] ?: DowLocationState(id = DowBoard.HOSPITAL))
                    .copy(zombies = 2)
                ),
        )

        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.ATTACK_ZOMBIE,
                survivorId = "surv_ruckus",
                dieId = "d1",
            ),
            Random(101L),
        )
        assertTrue(outcome.errorMessage, outcome.accepted)
        assertTrue(
            "Ordinary ATTACK_ZOMBIE by Ruckus Burley must roll the exposure die",
            outcome.rolls.any { it.label.contains("Exposure", ignoreCase = true) },
        )
    }

    @Test
    fun dowSearchHonorsPreselectedNoiseAndHidesKeptItemPublicly() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 88L, crossroadsEnabled = false),
            sessionId = "dow_search_noise_and_privacy",
        )
        val survivor = base.players.first().survivors.first().copy(locationId = DowBoard.HOSPITAL)
        val locBefore = (base.locations[DowBoard.HOSPITAL] ?: DowLocationState(id = DowBoard.HOSPITAL))
            .copy(noise = 0)
        assertTrue("Hospital deck must have >= 3 cards", locBefore.itemDeck.size >= 3)
        val die6 = DowDieInstance(id = "d_search", kindId = "standard_d6", faceId = "6", rank = 6, spent = false)

        val state = base.copy(
            activePlayerIndex = 0,
            players = base.players.map { p ->
                if (p.id == "p1") {
                    p.copy(
                        survivors = listOf(survivor),
                        dice = listOf(die6),
                        unusedDice = listOf(6),
                    )
                } else {
                    p
                }
            },
            locations = base.locations + (DowBoard.HOSPITAL to locBefore),
        )

        // GAME-17: Pre-selecting noise = 2 draws 1 base + 2 noise = 3 cards and places 2 noise tokens
        val searchOutcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.SEARCH,
                survivorId = survivor.instanceId,
                dieId = "d_search",
                noise = 2,
            ),
            Random(42L),
        )
        assertTrue(searchOutcome.errorMessage, searchOutcome.accepted)
        val pending = searchOutcome.state.pendingSearch
        assertNotNull(pending)
        assertEquals(2, pending!!.noiseAdded)
        assertTrue("Expected at least 3 drawn cards (1 + 2 noise)", pending.drawnItemIds.size >= 3)
        assertEquals(2, searchOutcome.state.locations[DowBoard.HOSPITAL]?.noise)

        // GAME-18: Resolving search logs only generic public entry + private entry with item name
        val keptId = pending.drawnItemIds.first()
        val keptName = DowContent.itemById(keptId)?.name ?: keptId
        val resolveOutcome = DowEngine.applyAction(
            searchOutcome.state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.RESOLVE_SEARCH,
                keepIndex = 0,
            ),
            Random(42L),
        )
        assertTrue(resolveOutcome.errorMessage, resolveOutcome.accepted)
        val publicSearchLogs = resolveOutcome.state.log.filter { it.category == "SEARCH" && it.privateToPlayerId == null }
        val privateSearchLogs = resolveOutcome.state.log.filter { it.category == "SEARCH" && it.privateToPlayerId == "p1" }
        assertTrue("Public search log must exist", publicSearchLogs.isNotEmpty())
        assertFalse(
            "Public search log must NOT leak the kept item name ($keptName)",
            publicSearchLogs.any { it.summary.contains(keptName) },
        )
        assertTrue(
            "Private search log for searcher must contain kept item name",
            privateSearchLogs.any { it.summary.contains(keptName) },
        )

        // Redaction for non-owner p2 must mask lastNoiseDieRoll.keptItemId
        val withNoiseRoll = resolveOutcome.state.copy(
            lastNoiseDieRoll = DowNoiseDieRoll(
                id = "nr_1",
                round = 1,
                locationId = DowBoard.HOSPITAL,
                playerName = "Aria",
                keptItemId = keptId,
                dieValue = 5,
                noiseTokensUsed = 2,
                zombieLured = false,
            ),
        )
        val redactedJson = DowStateCodec.stateToRedactedJson(withNoiseRoll, viewerPlayerId = "p2")
        val redactedForP2 = DowStateCodec.stateFromJson(redactedJson)
        assertNotNull(redactedForP2)
        assertEquals("HIDDEN", redactedForP2!!.lastNoiseDieRoll?.keptItemId)
        assertFalse(redactedForP2.log.any { it.privateToPlayerId == "p1" })
    }

    @Test
    fun dowCrossroadsPilotCheckIgnoresNonPilotMoveSpecialists() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 99L, crossroadsEnabled = true),
            sessionId = "dow_pilot_check",
        )
        val nonPilotMover = DowContent.survivors.firstOrNull { def ->
            def.abilityKind.name.contains("MOVE") &&
                !def.role.contains("pilot", ignoreCase = true) &&
                def.tags.none { it.contains("pilot", ignoreCase = true) || it.contains("travel", ignoreCase = true) }
        }
        val pilotCard = DowContent.crossroads.firstOrNull { card ->
            DowCrossroadsEngine.criteriaFor(card).requiresPilotInPlay
        }
        if (nonPilotMover != null && pilotCard != null) {
            val stateWithOnlyNonPilotMover = base.copy(
                players = base.players.mapIndexed { idx, p ->
                    p.copy(
                        survivors = if (idx == 0) {
                            listOf(DowSurvivorState(instanceId = "s_mv", cardId = nonPilotMover.id, locationId = DowBoard.COLONY_ID))
                        } else {
                            emptyList()
                        },
                    )
                },
            )
            val eval = DowCrossroadsEngine.evaluateActionTrigger(
                state = stateWithOnlyNonPilotMover,
                card = pilotCard,
                context = DowCrossroadsTriggerContext(
                    triggerType = DowTriggerType.MOVE,
                    actionType = DowActionTypes.MOVE,
                    locationId = DowBoard.HOSPITAL,
                ),
            )
            val pilotCheck = eval.checks.first { it.labelEn.contains("Pilot", ignoreCase = true) }
            assertFalse(
                "Non-pilot MOVE survivor ${nonPilotMover.name} must NOT satisfy pilot Crossroads criterion",
                pilotCheck.met,
            )
        }
    }

    @Test
    fun riskClassicDoesNotSoftLockEndAttackOrEndTurnAtTroopSupplyCap() {
        val base = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat(id = "p0", name = "Alice", colorIndex = 0, host = true),
                LobbySeat(id = "p1", name = "Bob", colorIndex = 1),
                LobbySeat(id = "p2", name = "Cara", colorIndex = 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            sessionId = "RISK_SUPPLY_CAP",
            random = Random(33),
        )
        val activeId = base.players[base.activePlayerIndex].id
        val sixCards = (1..6).map { i ->
            RiskCard(id = "c_$i", territoryId = "alaska", type = RiskCardType.INFANTRY.name)
        }
        val cap = 35
        val activeTerritories = base.territories.filterValues { it.ownerId == activeId }
        val firstTid = activeTerritories.keys.first()
        val saturatedTerritories = base.territories.mapValues { (tid, t) ->
            when {
                t.ownerId != activeId -> t
                tid == firstTid -> t.copy(armies = cap)
                else -> t.copy(armies = 0)
            }
        }
        val atCapAttack = base.copy(
            victoryMode = RiskVictoryMode.WORLD_DOMINATION.name,
            phase = RiskPhase.ATTACK.name,
            troopLimitPerPlayer = cap,
            territories = saturatedTerritories,
            players = base.players.map { p ->
                if (p.id == activeId) p.copy(cards = sixCards, reinforcementsRemaining = 0) else p
            },
        )
        assertEquals(0, atCapAttack.remainingTroopSupplyForDraft(activeId))

        val endAttack = RiskEngine.applyAction(
            atCapAttack,
            RiskAction(actionId = "ea1", senderId = activeId, actionType = RiskActionTypes.END_ATTACK),
            Random(1),
        )
        assertTrue("END_ATTACK must succeed when troop supply cap prevents trading cards", endAttack.accepted)

        val endTurn = RiskEngine.applyAction(
            atCapAttack.copy(phase = RiskPhase.FORTIFY.name),
            RiskAction(actionId = "et1", senderId = activeId, actionType = RiskActionTypes.END_TURN),
            Random(1),
        )
        assertTrue("END_TURN must succeed when troop supply cap prevents trading cards", endTurn.accepted)
    }

    @Test
    fun monopolyChainsCollectFromEachDebtAndBlocksBankruptcyDuringAuction() {
        val base = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p0", "Alice", 0, false, MonopolyToken.forSeat(0)),
                MonopolySeatSpec("p1", "Bob", 1, false, MonopolyToken.forSeat(1)),
                MonopolySeatSpec("p2", "Cara", 2, false, MonopolyToken.forSeat(2)),
            ),
            matchId = "mono_collect_and_auction",
            seed = 19L,
        )

        // GAME-28: Sequential DEBT_RECOVERY chaining across remainingCollectDebtorIds
        val chainedState = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = base.players.map { p ->
                when (p.id) {
                    "p0" -> p.copy(cash = 100)
                    "p1" -> p.copy(cash = 50)
                    else -> p.copy(cash = 10)
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = "p0",
                amount = 50,
                reasonEn = "Grand Opera Opening ($50)",
                reasonFa = "افتتاحیه اپرا",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                remainingCollectDebtorIds = listOf("p2"),
            ),
        )
        val afterP1Paid = MonopolyEngine.settlePendingDebt(chainedState, "p1")
        assertEquals(MonopolyPhase.DEBT_RECOVERY.name, afterP1Paid.phase)
        assertEquals("p2", afterP1Paid.pendingDebt?.debtorId)
        assertEquals("p0", afterP1Paid.pendingDebt?.creditorId)
        assertEquals(150, afterP1Paid.playerById("p0")!!.cash)
        assertEquals(0, afterP1Paid.playerById("p1")!!.cash)

        // GAME-29: declareBankruptcy during AUCTION must be ignored
        val auctionState = base.copy(
            phase = MonopolyPhase.AUCTION.name,
            activePlayerIndex = 0,
            activeAuction = MonopolyAuctionState(
                spaceIndex = 1,
                highestBid = 20,
                highestBidderId = "p1",
                activeBidderIds = listOf("p0", "p1", "p2"),
                currentTurnBidderId = "p0",
            ),
        )
        val afterBankruptAttempt = MonopolyEngine.declareBankruptcy(auctionState, "p0")
        assertEquals(auctionState, afterBankruptAttempt)
        assertFalse(afterBankruptAttempt.playerById("p0")!!.bankrupt)
    }

    @Test
    fun haftKhabisFivePlayerDealAlwaysStartsWithNonSpecialDiscard() {
        val seats = (0 until 5).map { idx ->
            HaftKhabisSeatDraft(
                seat = idx,
                playerId = "p$idx",
                name = "Player ${idx + 1}",
                avatarId = idx,
                isBot = idx > 0,
                difficulty = HaftKhabisDifficulty.MEDIUM,
            )
        }
        for (seed in 1L..30L) {
            val state = HaftKhabisEngine.createMatch(
                config = HaftKhabisLobbyConfig(
                    mode = HaftKhabisPlayMode.PASS_AND_PLAY,
                    rules = HaftKhabisRules(playerCount = 5, matchMode = HaftKhabisMatchMode.SINGLE_ROUND),
                    seats = seats,
                ),
                seed = seed,
                sessionId = "hk_5p_$seed",
            )
            assertEquals(5, state.seatCount)
            assertTrue(state.players.all { it.hand.size == 7 })
            assertNotNull(state.topDiscard)
            assertFalse("Seed $seed produced a special starter discard card", state.topDiscard!!.isSpecial)
        }
    }

    @Test
    fun nearbyAuthRevokesKickedSeatAndBlocksAllBotPrefixes() {
        val registry = NearbyEndpointAuthRegistry()
        registry.reset(hostPlayerId = "host_p0")

        // SEC-02: Missing bot prefixes hk_bot_, dow_nearby_bot_, powergrid_robot are blocked
        assertTrue(registry.authenticateHello("ep1", "hk_bot_1", null) is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        assertTrue(registry.authenticateHello("ep2", "dow_nearby_bot_2", null) is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        assertTrue(registry.authenticateHello("ep3", "powergrid_robot", null) is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        // SEC-03: Revoking a kicked player disconnects token and blocks reconnect even with old token
        val accepted = registry.authenticateHello("ep_bob", "bob_1", null)
        assertTrue(accepted is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        val oldToken = (accepted as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted).sessionToken
        registry.revokePlayerToken("bob_1")
        assertFalse("Revoked endpoint must no longer be authenticated", "ep_bob" in registry.authenticatedEndpoints())
        val reconnect = registry.authenticateHello("ep_bob_2", "bob_1", oldToken)
        assertTrue("Kicked player must be rejected on reconnect", reconnect is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
    }

    @Test
    fun firestorePathRedactionMasksActionsMessagesAndVoicePacketIds() {
        assertEquals(
            "onlineRooms/<redacted>/actions/<redacted>",
            redactFirestorePathPii("onlineRooms/ABCD12/actions/act_99", null),
        )
        assertEquals(
            "onlineRooms/<redacted>/messages/<redacted>",
            redactFirestorePathPii("onlineRooms/ABCD12/messages/msg_77", null),
        )
        assertEquals(
            "onlineRooms/<redacted>/voicePackets/<redacted>",
            redactFirestorePathPii("onlineRooms/ABCD12/voicePackets/vp_42", null),
        )
    }

    @Test
    fun dowVotingCrossroadsIsVisibleToNonTriggeringVotersAndHostKickedCannotReclaim() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 77L, crossroadsEnabled = true),
            sessionId = "dow_vote_redaction",
        )
        val votingCard = DowContent.crossroads.first { it.vote }
        val withVote = base.copy(
            activeCrossroads = DowActiveCrossroads(
                cardId = votingCard.id,
                playerId = "p1",
                triggeredByAction = DowActionTypes.MOVE,
                waitingFor = listOf("p1", "p2"),
                triggerSurvivorId = base.players.first().survivors.firstOrNull()?.instanceId,
                triggerLocationId = DowBoard.COLONY_ID,
            ),
        )
        val guestJson = DowStateCodec.stateToRedactedJson(withVote, viewerPlayerId = "p2")
        val guestView = DowStateCodec.stateFromJson(guestJson)
        assertNotNull(guestView)
        assertEquals(
            "GAME-17: Non-triggering guest voter must receive voting activeCrossroads",
            votingCard.id,
            guestView!!.activeCrossroads?.cardId,
        )

        // SEC-03: Host-kicked seat cannot reclaim
        val kicked = DowEngine.replacePlayerWithBot(base, "p2", reason = "HOST_KICKED")
        val reclaimed = DowEngine.reclaimSeatFromBot(kicked, "p2")
        assertTrue(
            "SEC-03: HOST_KICKED player in DoW must remain bot-controlled",
            reclaimed.players.first { it.id == "p2" }.isBot,
        )
    }

    @Test
    fun monopolyNonActiveBankruptcyMortgageRentCreditorFeeAndVoluntaryGuard() {
        val base = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p0", "Alice", 0, false, MonopolyToken.forSeat(0)),
                MonopolySeatSpec("p1", "Bob", 1, false, MonopolyToken.forSeat(1)),
                MonopolySeatSpec("p2", "Cara", 2, false, MonopolyToken.forSeat(2)),
            ),
            matchId = "mono_audit_fixes",
            seed = 23L,
        )

        // GAME-47: Voluntary bankruptcy with no pendingDebt is rejected
        val noDebtState = base.copy(phase = MonopolyPhase.MANAGE_TURN.name, pendingDebt = null)
        val afterVoluntary = MonopolyEngine.declareBankruptcy(noDebtState, "p0")
        assertFalse("GAME-47: Cannot declare bankruptcy without active debt", afterVoluntary.playerById("p0")!!.bankrupt)

        // GAME-37: Non-active debtor bankruptcy with drained queue restores returnPhase (no softlock)
        val nonActiveDebtState = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = base.players.map { p -> if (p.id == "p1") p.copy(cash = 0) else p },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = "p0",
                amount = 50,
                reasonEn = "Grand Opera Opening ($50)",
                reasonFa = "افتتاحیه اپرا",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                remainingCollectDebtorIds = emptyList(),
            ),
        )
        val afterNonActiveBankrupt = MonopolyEngine.declareBankruptcy(nonActiveDebtState, "p1")
        assertTrue(afterNonActiveBankrupt.playerById("p1")!!.bankrupt)
        assertNull(afterNonActiveBankrupt.pendingDebt)
        assertEquals(
            "GAME-37: Drained collect queue must restore returnPhase instead of deadlocking in DEBT_RECOVERY",
            MonopolyPhase.MANAGE_TURN.name,
            afterNonActiveBankrupt.phase,
        )

        // GAME-45: Mortgaged color-group sibling prevents doubled unimproved rent (Mediterranean=1, Baltic=3)
        val mortgagedGroupState = base.copy(
            properties = base.properties +
                (1 to base.properties.getValue(1).copy(ownerId = "p0", mortgaged = false, buildingLevel = 0)) +
                (3 to base.properties.getValue(3).copy(ownerId = "p0", mortgaged = true, buildingLevel = 0)),
        )
        assertEquals(
            "GAME-45: Base rent must NOT double when sibling in color group is mortgaged",
            2,
            MonopolyEngine.calculateRent(mortgagedGroupState, 1, diceTotal = 7),
        )

        // GAME-46: Creditor bankruptcy transfers mortgaged property and charges 10% transfer fee
        val creditorFeeState = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 1,
            players = base.players.map { p ->
                when (p.id) {
                    "p0" -> p.copy(cash = 500)
                    "p1" -> p.copy(cash = 0)
                    else -> p
                }
            },
            properties = base.properties +
                (39 to base.properties.getValue(39).copy(ownerId = "p1", mortgaged = true, buildingLevel = 0)),
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = "p0",
                amount = 100,
                reasonEn = "Rent",
                reasonFa = "اجاره",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
            ),
        )
        val afterCreditorTransfer = MonopolyEngine.declareBankruptcy(creditorFeeState, "p1")
        // Boardwalk mortgage value is $200 -> 10% transfer fee = $20; p0 cash: 500 + 0 - 20 = 480
        assertEquals("p0", afterCreditorTransfer.properties.getValue(39).ownerId)
        assertTrue(afterCreditorTransfer.properties.getValue(39).mortgaged)
        assertEquals(480, afterCreditorTransfer.playerById("p0")!!.cash)

        // GAME-53: Jail Free card tracks exact origin deck (Community Chest returns to Community Chest)
        val ccJailState = base.copy(
            phase = MonopolyPhase.ROLL_DICE.name,
            activePlayerIndex = 0,
            players = base.players.map { p ->
                if (p.id == "p0") {
                    p.copy(inJail = true, getOutOfJailCards = 1, jailCardDecks = listOf(MonopolyCardDeck.COMMUNITY_CHEST.name))
                } else {
                    p
                }
            },
            chanceDeck = base.chanceDeck.filterNot { it == "ch_jail_free" },
            communityChestDeck = base.communityChestDeck.filterNot { it == "cc_jail_free" },
        )
        val afterUseJailCard = MonopolyEngine.useJailCard(ccJailState, "p0")
        assertTrue(
            "GAME-53: Community Chest jail card must return to Community Chest deck",
            "cc_jail_free" in afterUseJailCard.communityChestDeck,
        )
        assertFalse(
            "GAME-53: Community Chest jail card must NOT return to Chance deck",
            "ch_jail_free" in afterUseJailCard.chanceDeck,
        )
    }

    @Test
    fun powerGridDeckShufflePublicFutureMarketAndAuctionPassExclusion() {
        val seats = listOf(
            PowerGridSeatConfig(id = "p0", name = "Alice", avatarId = 0, colorHex = 0xFFE53935, isBot = false),
            PowerGridSeatConfig(id = "p1", name = "Bob", avatarId = 1, colorHex = 0xFF1E88E5, isBot = false),
            PowerGridSeatConfig(id = "p2", name = "Cara", avatarId = 2, colorHex = 0xFF43A047, isBot = false),
        )
        val m1 = PowerGridEngine.createMatch("pg1", seed = 101L, map = PowerGridMap.GERMANY, seats = seats)
        val m2 = PowerGridEngine.createMatch("pg2", seed = 202L, map = PowerGridMap.GERMANY, seats = seats)

        // GAME-02: Deck is deterministically shuffled by seed and Step 3 sits at the bottom
        assertNotEquals("GAME-02: Different seeds must shuffle draw deck differently", m1.plantDeck, m2.plantDeck)
        assertEquals(PowerGridPlant.STEP3_CARD_ID, m1.plantDeck.last())

        // GAME-09: Future Market stays public/unredacted for guests while deck/seed stay redacted
        val guestJson = PowerGridStateCodec.encodeRedactedState(m1, viewerPlayerId = "p1")
        val guestState = PowerGridStateCodec.decodeState(guestJson)
        assertNotNull(guestState)
        assertEquals(m1.marketFuture, guestState!!.marketFuture)
        assertTrue(PowerGridStateCodec.isRedactedState(guestState))

        // GAME-08: Player who passed auction phase (round 2+) is skipped and cannot bid in a subsequent auction
        val round2 = m1.copy(round = 2)
        val p0 = round2.turnOrder[0]
        val p1 = round2.turnOrder[1]
        val passed = PowerGridEngine.applyAction(round2, PowerGridAction.PassAuction(p0))
        assertTrue(passed.ok)
        val firstPlantId = passed.state.marketCurrent.first()
        val firstPlantNum = PowerGridPlantCatalog.plantById(firstPlantId)!!.number
        val started = PowerGridEngine.applyAction(
            passed.state,
            PowerGridAction.StartAuction(p1, firstPlantId),
        )
        assertTrue(started.ok)
        assertNotEquals("GAME-08: Passed-out player must be skipped as next bidder", p0, started.state.auction?.currentBidderId)
        val illegalBid = PowerGridEngine.applyAction(
            started.state,
            PowerGridAction.RaiseBid(p0, firstPlantNum + 5),
        )
        assertFalse("GAME-08: Passed-out player must not be allowed to bid", illegalBid.ok)
    }

    @Test
    fun catanGuestBankStockStaysAccurateAfterOpponentHandRedaction() {
        val base = CatanEngine.createMatch(
            seats = listOf(
                CatanSeatSpec(id = "p0", name = "Alice", avatarId = 0, colorIndex = 0, isBot = false),
                CatanSeatSpec(id = "p1", name = "Bob", avatarId = 1, colorIndex = 1, isBot = false),
                CatanSeatSpec(id = "p2", name = "Cara", avatarId = 2, colorIndex = 2, isBot = false),
            ),
            matchId = "catan_bank_redaction",
            seed = 17L,
        )
        val withResources = base.copy(
            players = base.players.map { p ->
                when (p.id) {
                    "p0" -> p.copy(resources = mapOf(CatanResource.ORE to 5))
                    "p1" -> p.copy(resources = mapOf(CatanResource.GRAIN to 4))
                    else -> p.copy(resources = mapOf(CatanResource.BRICK to 3))
                }
            },
        )
        val guestJson = CatanStateCodec.encodeRedactedState(withResources, viewerPlayerId = "p1")
        val guestState = CatanStateCodec.decodeState(guestJson)
        assertNotNull(guestState)
        assertEquals(19, CatanEngine.bankRemaining(guestState!!, CatanResource.LUMBER))
        assertEquals(14, CatanEngine.bankRemaining(guestState, CatanResource.ORE))
        assertEquals(15, CatanEngine.bankRemaining(guestState, CatanResource.GRAIN))
        assertEquals(16, CatanEngine.bankRemaining(guestState, CatanResource.BRICK))
    }

    @Test
    fun shelemFourPlayerTableRejectsGoSolo() {
        val seats = (0 until 4).map { i ->
            ShelemSeatDraft(id = "s$i", name = "Player ${i + 1}", avatarId = i, isBot = i > 0)
        }
        val state = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(playerCount = ShelemPlayerCount.FOUR),
                seats = seats,
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_4p_nosolo",
            random = Random(11),
        )
        val bidderSeat = 0
        val inWidow = state.copy(phase = ShelemPhase.WIDOW_DISCARD, declarerSeat = bidderSeat)
        val res = ShelemEngine.goSolo(inWidow, bidderSeat)
        assertFalse("GAME-33: GoSolo must be rejected on 4-player tables", res.accepted)
    }
}
