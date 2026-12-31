package com.example

import com.example.core.multiplayer.firebase.redactFirestorePathPii
import com.example.core.multiplayer.firebase.sanitizeFirestoreMessagePii
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyEndpointAuthRegistry
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.multiplayer.nearby.NearbySeatReconciler
import com.example.core.multiplayer.nearby.NearbyWirePacket
import com.example.core.preparation.GamePreparationCodec
import com.example.core.preparation.GamePreparationEngine
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowCrossroadsEngine
import com.example.games.deadofwinter.engine.DowCrossroadsTriggerContext
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowNoiseDieRoll
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.model.DowTriggerType
import com.example.games.haftkhabis.engine.HaftKhabisAction
import com.example.games.haftkhabis.engine.HaftKhabisEngine
import com.example.games.haftkhabis.engine.HaftKhabisMoveResult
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
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.MarsTelemetryLogFormatter
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsPendingPrompt
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsPromptKind
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.core.ui.AsyncDrawableBitmapCache
import com.example.games.powergrid.engine.PowerGridMarket
import com.example.games.powergrid.engine.PowerGridMarketWorkspace
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridOwnedPlant
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridPlant
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.model.PowerGridSeatConfig
import com.example.games.powergrid.model.PowerGridStateCodec
import com.example.games.powergrid.viewmodel.PowerGridSessionViewModel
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

        // Pre-match lobby authentication issues a session token for p1 before match lock
        val lobbyClaim = registry.authenticateHello("ep_p1_lobby", "p1", presentedToken = null)
        assertTrue(lobbyClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        val initialToken = (lobbyClaim as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted).sessionToken

        // Lock match seats: p1 and p_unclaimed are human seats; bot_seat is a pure bot seat
        registry.lockMatchSeats(
            allowedHumanPlayerIds = setOf("p1", "p_unclaimed"),
            botPlayerIds = setOf("bot_seat"),
        )
        val pureBotClaim = registry.authenticateHello("ep_bad", "bot_seat", presentedToken = null)
        assertTrue(pureBotClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        val strangerClaim = registry.authenticateHello("ep_stranger", "p_new_999", presentedToken = null)
        assertTrue(strangerClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        // SEC-08: Unclaimed allowed seat without a pre-issued lobby token cannot be blindly claimed after lock
        val blindAllowedClaim = registry.authenticateHello("ep_blind", "p_unclaimed", presentedToken = null)
        assertTrue(blindAllowedClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        // SEC-01: Returning human seat p1 proves possession via SHA-256 challenge-response (no raw token on wire)
        val challenge = "chal_abc123"
        val badProof = NearbyEndpointAuthRegistry.computeTokenProof(
            sessionToken = initialToken,
            challenge = "wrong_challenge",
            gameId = "catan_classic",
            playerId = "p1",
        )
        assertTrue(
            registry.authenticateHello(
                endpointId = "ep_p1",
                claimedPlayerId = "p1",
                presentedToken = null,
                challenge = challenge,
                tokenProof = badProof,
                gameId = "catan_classic",
            ) is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected,
        )
        val validProof = NearbyEndpointAuthRegistry.computeTokenProof(
            sessionToken = initialToken,
            challenge = challenge,
            gameId = "catan_classic",
            playerId = "p1",
            channelBinding = "ukey2:catan_1",
        )
        val validClaim = registry.authenticateHello(
            endpointId = "ep_p1",
            claimedPlayerId = "p1",
            presentedToken = null,
            challenge = challenge,
            tokenProof = validProof,
            gameId = "catan_classic",
            channelBinding = "ukey2:catan_1",
        )
        assertTrue(validClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        val rotatedToken = (validClaim as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted).sessionToken
        assertNotEquals("SEC-01: Reconnect must rotate session token", initialToken, rotatedToken)
        assertEquals(setOf("ep_p1"), registry.authenticatedEndpoints())

        // Replaying the old token after rotation is rejected
        assertTrue(
            registry.authenticateHello("ep_replay", "p1", presentedToken = initialToken)
                is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected,
        )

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

        // GAME-32 (Official Hasbro rule): Unimproved color-group rent STILL doubles even if a sibling is mortgaged
        val mortgagedGroupState = base.copy(
            properties = base.properties +
                (1 to base.properties.getValue(1).copy(ownerId = "p0", mortgaged = false, buildingLevel = 0)) +
                (3 to base.properties.getValue(3).copy(ownerId = "p0", mortgaged = true, buildingLevel = 0)),
        )
        assertEquals(
            "GAME-32: Official Hasbro rule doubles unimproved rent on unmortgaged property even if sibling is mortgaged",
            4,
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

    @Test
    fun nearbyRegistryLockRevokesUnlistedPreIssuedTokenAndHandlesEmptyAllowedSet() {
        val registry = NearbyEndpointAuthRegistry()
        registry.reset(hostPlayerId = "host_p0")
        val preIssued = registry.authenticateHello("ep_early", "p_removed", presentedToken = null)
        assertTrue(preIssued is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        val token = (preIssued as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted).sessionToken

        // Locking match seats revokes unlisted players even if they already received a token
        registry.lockMatchSeats(
            allowedHumanPlayerIds = setOf("p1"),
            botPlayerIds = setOf("bot_2"),
        )
        assertFalse("SEC-06: Unlisted endpoint must be evicted on lockMatchSeats", "ep_early" in registry.authenticatedEndpoints())
        val replay = registry.authenticateHello("ep_early", "p_removed", presentedToken = token)
        assertTrue("SEC-06: Re-auth with pre-issued token for unlisted player must be rejected", replay is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        // Locking with an empty allowed human set (all-bot lobby) must still lock and reject everyone
        val allBotRegistry = NearbyEndpointAuthRegistry()
        allBotRegistry.reset(hostPlayerId = "host_p0")
        allBotRegistry.lockMatchSeats(allowedHumanPlayerIds = emptySet(), botPlayerIds = setOf("bot_1"))
        val stranger = allBotRegistry.authenticateHello("ep_x", "p_any", presentedToken = null)
        assertTrue("SEC-06: Empty allowedHumanPlayerIds must still close lobby", stranger is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
    }

    @Test
    fun preparationNearbySanitizerStripsOnlineUidAndFirestoreScrubsNestedUidPaths() {
        val prepState = GamePreparationEngine.createPreparation(
            gameId = "catan",
            mode = "NEARBY_LOCAL",
            seats = listOf(
                LobbySeat(id = "p0", name = "Alice", colorIndex = 0, host = true, onlineUid = "firebase_uid_secret_123"),
                LobbySeat(id = "p1", name = "Bob", colorIndex = 1, onlineUid = "firebase_uid_secret_456"),
            ),
            prepId = "prep_sec09",
        )
        val rawPrep = GamePreparationCodec.encodeState(prepState)
        assertTrue(rawPrep.contains("firebase_uid_secret_123"))
        val sanitized = GamePreparationCodec.sanitizeStateJsonForNearby(rawPrep)
        assertNotNull(sanitized)
        assertFalse("SEC-09: Nearby preparation JSON must strip onlineUid", sanitized!!.contains("firebase_uid_secret_123"))
        assertFalse("SEC-09: Nearby preparation JSON must strip all onlineUids", sanitized.contains("firebase_uid_secret_456"))

        val nestedErr = "PERMISSION_DENIED on users/aliceUid99/blockedUsers/bobUid77 and callExceptions/carolUid88 and privateVoice/daveUid66/packets/pkt_1"
        val scrubbed = sanitizeFirestoreMessagePii(nestedErr, currentUid = "aliceUid99")
        assertFalse("SEC-12: blockedUsers UID must be redacted", scrubbed.contains("bobUid77"))
        assertFalse("SEC-12: callExceptions UID must be redacted", scrubbed.contains("carolUid88"))
        assertFalse("SEC-12: privateVoice UID must be redacted", scrubbed.contains("daveUid66"))
    }

    @Test
    fun powerGridAuditFixesMapGraphTwoPlayerLimitManualProductionAndStep3Bureaucracy() {
        // GAME-01: Germany multi-hop path exceeds 21 Elektro (no truncation) and applies costDelta per edge
        val germany = PowerGridMapGraph.forMap(PowerGridMap.GERMANY)
        val longPath = germany.shortestPath(setOf("germany_flensburg"), "germany_passau", costDelta = 0)
        assertNotNull(longPath)
        assertTrue("GAME-01: Multi-hop Germany path must exceed 21 Elektro without truncation", longPath!!.cost > 21)
        val taxedPath = germany.shortestPath(setOf("germany_flensburg"), "germany_passau", costDelta = 2)
        assertNotNull(taxedPath)
        assertTrue(
            "GAME-01: costDelta must scale with hop count",
            taxedPath!!.cost >= longPath.cost + (longPath.cityIds.size - 1),
        )

        // GAME-02: 2-player matches allow up to 4 plants per player
        assertEquals(4, PowerGridRules.maxPlantsForPlayerCount(2))
        assertEquals(3, PowerGridRules.maxPlantsForPlayerCount(3))

        // GAME-06: addCheap respects per-slot cap (e.g., 3 units per price slot for Coal/Oil/Garbage)
        val initialSlots = PowerGridMarket.initialResourceSlots(PowerGridMap.GERMANY, emptySet(), null)
        initialSlots.forEach { (res, priceMap) ->
            val maxPerSlot = PowerGridRules.maxFuelPerPriceSlot(res)
            priceMap.forEach { (price, count) ->
                assertTrue("GAME-06: $res slot $price has $count > cap $maxPerSlot", count <= maxPerSlot)
            }
        }

        // GAME-03: ProduceElectricity lets player deliberately choose fewer plants / conserve fuel
        val seats = listOf(
            PowerGridSeatConfig(id = "p0", name = "Alice", avatarId = 0, colorHex = 0xFFE53935, isBot = false),
            PowerGridSeatConfig(id = "p1", name = "Bob", avatarId = 1, colorHex = 0xFF1E88E5, isBot = false),
        )
        val match = PowerGridEngine.createMatch("pg_manual_prod", seed = 42L, map = PowerGridMap.GERMANY, seats = seats)
        val coalPlant = PowerGridPlantCatalog.plantById("P04")!!
        val inBureaucracy = match.copy(
            phase = PowerGridPhase.BUREAUCRACY,
            phasePlayerIndex = 0,
            players = match.players.map { p ->
                if (p.id == match.turnOrder.first()) {
                    p.copy(
                        cities = setOf("berlin", "hamburg"),
                        plants = listOf(PowerGridOwnedPlant(plantId = coalPlant.id, stored = mapOf(PowerGridResource.COAL to 2))),
                    )
                } else p
            },
        )
        val zeroProd = PowerGridEngine.applyAction(
            inBureaucracy,
            PowerGridAction.ProduceElectricity(
                playerId = match.turnOrder.first(),
                activatedPlantIds = emptyList(),
            ),
        )
        assertTrue("GAME-03: Explicit 0-plant production must succeed", zeroProd.ok)
        val updatedP0 = zeroProd.state.playerById(match.turnOrder.first())!!
        assertEquals("GAME-03: Unactivated coal plant must keep stored coal", 2, updatedP0.plants.first().stored[PowerGridResource.COAL] ?: 0)

        // GAME-11: Step 3 Bureaucracy refresh discards lowest current plant (Steps 1-2 cycle highest future under deck)
        val rules = PowerGridMapCatalog.specFor(PowerGridMap.GERMANY).rules
        val wsStep1 = PowerGridMarketWorkspace(
            deck = listOf("P20", PowerGridPlant.STEP3_CARD_ID),
            current = listOf("P03", "P04", "P05", "P06"),
            future = listOf("P07", "P08", "P09", "P10"),
            step = 1,
            pendingStep3 = false,
            rules = rules,
            seed = 7L,
        )
        wsStep1.refreshAtBureaucracyEnd()
        assertEquals("GAME-11: Step 1/2 Bureaucracy must tuck highest future plant below Step 3 card", "P10", wsStep1.deck.last())

        val wsStep3 = PowerGridMarketWorkspace(
            deck = listOf("P35"),
            current = listOf("P11", "P12", "P13", "P14", "P15", "P16"),
            future = emptyList(),
            step = 3,
            pendingStep3 = false,
            rules = rules,
            seed = 7L,
        )
        wsStep3.refreshAtBureaucracyEnd()
        assertFalse("GAME-11: Step 3 Bureaucracy must discard lowest plant from market", "P11" in wsStep3.current)
    }

    @Test
    fun monopolySolventPlayerCannotDeclareBankruptcyAndHostKickedChinatownSeatStaysLocked() {
        // GAME-33: Solvent Monopoly player (even with a payable pendingDebt) cannot voluntarily declare bankruptcy
        val monoBase = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p0", "Alice", 0, false, MonopolyToken.forSeat(0)),
                MonopolySeatSpec("p1", "Bob", 1, false, MonopolyToken.forSeat(1)),
            ),
            matchId = "mono_solvent_guard",
            seed = 9L,
        )
        val solventDebtState = monoBase.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = monoBase.players.map { if (it.id == "p0") it.copy(cash = 500) else it },
            pendingDebt = MonopolyDebtState(
                debtorId = "p0",
                creditorId = "p1",
                amount = 100,
                reasonEn = "Rent",
                reasonFa = "اجاره",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
            ),
        )
        val afterSolventAttempt = MonopolyEngine.declareBankruptcy(solventDebtState, "p0")
        assertFalse("GAME-33: Solvent player who can pay debt must not be allowed to declare bankruptcy", afterSolventAttempt.playerById("p0")!!.bankrupt)

        // GAME-44 & SEC-04: Host-kicked Chinatown player stays bot and cannot be restored as human
        val ctState = ChinatownEngine.createNewGame(
            sessionId = "ct_kick_lock",
            mode = GameMode.ONLINE,
            seats = listOf(
                LobbySeat(id = "p0", name = "Host", colorIndex = 0, isBot = false),
                LobbySeat(id = "p1", name = "Guest", colorIndex = 1, isBot = false),
                LobbySeat(id = "p2", name = "Bot", colorIndex = 2, isBot = true),
            ),
            seed = 12L,
        )
        val kicked = ChinatownEngine.replacePlayerWithBot(ctState, "p1", hostKicked = true)
        assertTrue(kicked.playerById("p1")!!.isBot)
        assertTrue(kicked.playerById("p1")!!.hostKicked)
        val restoreAttempt = ChinatownEngine.restoreHumanPlayer(kicked, "p1")
        assertTrue("SEC-04/GAME-44: Host-kicked Chinatown seat must remain bot on restoreHumanPlayer", restoreAttempt.playerById("p1")!!.isBot)

        // GAME-45: Haft Khabis CatchTakKart rejects out-of-range catcherSeat
        val hkSeats = (0 until 3).map { idx ->
            HaftKhabisSeatDraft(
                seat = idx,
                playerId = "h$idx",
                name = "Player ${idx + 1}",
                avatarId = idx,
                isBot = idx > 0,
                difficulty = HaftKhabisDifficulty.MEDIUM,
            )
        }
        val hkState = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                rules = HaftKhabisRules(playerCount = 3, matchMode = HaftKhabisMatchMode.SINGLE_ROUND),
                seats = hkSeats,
                mode = HaftKhabisPlayMode.PASS_AND_PLAY,
            ),
            seed = 3L,
            sessionId = "hk_bounds",
        )
        val oobResult = HaftKhabisEngine.applyAction(hkState, HaftKhabisAction.CatchTakKart(catcherSeat = 99, targetSeat = 0))
        assertTrue("GAME-45: Out-of-range catcherSeat must be rejected", oobResult is HaftKhabisMoveResult.Rejected)
    }

    @Test
    fun powerGridPass12Step3DrawActiveRegionsDiscardAndCodecRegressions() {
        val rules = PowerGridMapCatalog.specFor(PowerGridMap.GERMANY).rules

        // GAME-01 [P0]: Non-deferred Step-3 draw must NOT draw an extra replacement plant from the deck
        val ws = PowerGridMarketWorkspace(
            deck = listOf(PowerGridPlant.STEP3_CARD_ID, "P25", "P30"),
            current = listOf("P03", "P04", "P05"),
            future = listOf("P07", "P08", "P09", "P10"),
            step = 2,
            pendingStep3 = false,
            rules = rules,
            seed = 19L,
        )
        ws.sortAndFill(deferStep3UntilAuctionEnd = false)
        assertEquals("GAME-01: Step 3 must activate immediately", 3, ws.step)
        assertEquals("GAME-01: Deck must NOT lose P25 after Step 3 card draw", listOf("P25", "P30"), ws.deck)
        assertEquals("GAME-01: Step 3 market must have 6 plants (3+4 minus lowest P03)", 6, ws.current.size)
        assertFalse("GAME-01: Lowest plant P03 must be discarded on Step 3 trigger", "P03" in ws.current)

        // GAME-02: 3-player Germany match activates exactly 3 contiguous regions
        val seats3 = listOf(
            PowerGridSeatConfig(id = "p0", name = "A", isBot = false, colorHex = 0xFFE08A3CL),
            PowerGridSeatConfig(id = "p1", name = "B", isBot = false, colorHex = 0xFF3C9AA3L),
            PowerGridSeatConfig(id = "p2", name = "C", isBot = true, colorHex = 0xFFD94F45L),
        )
        val match3 = PowerGridEngine.createMatch(
            matchId = "pg_regions_test",
            seed = 42L,
            map = PowerGridMap.GERMANY,
            seats = seats3,
        )
        assertEquals("GAME-02: 3P Germany must activate 3 regions", 3, match3.activeRegionIndices.size)
        val germanySpec = PowerGridMapCatalog.specFor(PowerGridMap.GERMANY)
        val activeCity = germanySpec.cities.first { it.regionIndex in match3.activeRegionIndices }
        val inactiveCity = germanySpec.cities.first { it.regionIndex !in match3.activeRegionIndices }
        val buildPhase = match3.copy(
            phase = PowerGridPhase.BUILD_NETWORK,
            turnOrder = listOf("p2", "p1", "p0"),
            phasePlayerIndex = 0,
        )
        val blockedBuild = PowerGridEngine.applyAction(
            buildPhase,
            PowerGridAction.BuildCity(playerId = "p0", cityId = inactiveCity.id),
        )
        assertFalse("GAME-02: Building in an inactive region must be rejected", blockedBuild.ok)
        val allowedBuild = PowerGridEngine.applyAction(
            buildPhase,
            PowerGridAction.BuildCity(playerId = "p0", cityId = activeCity.id),
        )
        assertTrue("GAME-02: Building in an active region must succeed: ${allowedBuild.error}", allowedBuild.ok)

        // GAME-02: Player-chosen plant discard preserves compatible stored fuel on remaining plants
        val ownedCoal1 = PowerGridOwnedPlant(plantId = "P04", stored = mapOf(PowerGridResource.COAL to 2))
        val ownedCoal2 = PowerGridOwnedPlant(plantId = "P08", stored = emptyMap())
        val ownedOil = PowerGridOwnedPlant(plantId = "P03", stored = emptyMap())
        val ownedNew = PowerGridOwnedPlant(plantId = "P10", stored = emptyMap())
        val pendingDiscardState = match3.copy(
            phase = PowerGridPhase.AUCTION,
            pendingDiscardPlayerId = "p0",
            players = match3.players.map { p ->
                if (p.id == "p0") p.copy(plants = listOf(ownedCoal1, ownedCoal2, ownedOil, ownedNew)) else p
            },
        )
        val discarded = PowerGridEngine.applyAction(
            pendingDiscardState,
            PowerGridAction.DiscardPlant(playerId = "p0", plantId = "P04"),
        )
        assertTrue("GAME-02: DiscardPlant must succeed: ${discarded.error}", discarded.ok)
        assertNull("GAME-02: pendingDiscardPlayerId must clear after discard", discarded.state.pendingDiscardPlayerId)
        val p0AfterDiscard = discarded.state.playerById("p0")!!
        assertEquals(3, p0AfterDiscard.plants.size)
        val coalTransferred = p0AfterDiscard.plants.sumOf { it.stored[PowerGridResource.COAL] ?: 0 }
        assertEquals("GAME-02: Discarded plant coal should redistribute to remaining coal plant", 2, coalTransferred)

        // GAME-06: Australia and Indian Subcontinent enforce maxPathConnectionCost == 20
        assertEquals(20, PowerGridMapCatalog.specFor(PowerGridMap.AUSTRALIA).rules.maxPathConnectionCost)
        assertEquals(20, PowerGridMapCatalog.specFor(PowerGridMap.INDIAN_SUBCONTINENT).rules.maxPathConnectionCost)

        // GAME-05 & GAME-08: ProduceElectricity codec round-trip preserves poweredCitiesOverride; lowercase map decodes
        val prodAction = PowerGridAction.ProduceElectricity(
            playerId = "p0",
            activatedPlantIds = listOf("P04"),
            poweredCitiesOverride = 1,
        )
        val decodedAction = PowerGridStateCodec.decodeAction(PowerGridStateCodec.encodeAction(prodAction))
        assertEquals(prodAction, decodedAction)
        val lowerMapJson = PowerGridStateCodec.encodeState(match3).replace("\"GERMANY\"", "\"germany\"")
        val decodedMatch = PowerGridStateCodec.decodeState(lowerMapJson)
        assertNotNull(decodedMatch)
        assertEquals(PowerGridMap.GERMANY, decodedMatch!!.map)
    }

    @Test
    fun deadOfWinterMonopolyRiskAndPrepPass12Regressions() {
        // GAME-11: DoW PLAY_ITEM rejects forged remote locationId where player has no survivor
        val dowBase = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.ONLINE,
            settings = DowGameSettings(randomSeed = 99L, crossroadsEnabled = false),
            sessionId = "dow_pass12",
        )
        val p1 = dowBase.players.first { it.id == "p1" }
        val p1Surv = p1.survivors.first().copy(locationId = DowBoard.COLONY_ID, equippedItemIds = listOf("dead_gear_1"))
        val p1DeadSurv = p1.survivors.last().copy(isDead = true, equippedItemIds = listOf("secret_dead_gear"))
        val dowState = dowBase.copy(
            activePlayerIndex = 0,
            players = dowBase.players.map { player ->
                if (player.id == "p1") {
                    player.copy(
                        survivors = listOf(p1Surv, p1DeadSurv),
                        hand = listOf("molotov"),
                    )
                } else player
            },
            locations = dowBase.locations + (
                DowBoard.HOSPITAL to (dowBase.locations[DowBoard.HOSPITAL] ?: DowLocationState(id = DowBoard.HOSPITAL)).copy(zombies = 2)
                ),
            lastNoiseDieRoll = DowNoiseDieRoll(
                id = "noise_1",
                round = 1,
                locationId = DowBoard.HOSPITAL,
                actorPlayerId = "p1",
                playerName = "Aria",
                keptItemId = "molotov",
                dieValue = 5,
                noiseTokensUsed = 1,
                zombieLured = false,
            ),
        )
        val forgedPlay = DowEngine.applyAction(
            dowState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.PLAY_ITEM,
                itemId = "molotov",
                locationId = DowBoard.HOSPITAL,
            ),
            Random(7L),
        )
        assertFalse("GAME-11: Forged remote locationId must be rejected on PLAY_ITEM", forgedPlay.accepted)

        // GAME-15 & GAME-17: Assert on RAW redacted JSON (not post-parse stateFromJson) so dead-gear stripping is non-vacuous
        val deadGearToken = "dead_gear_secret_rifle"
        val dowStateWithDeadGear = dowState.copy(
            players = dowState.players.map { p ->
                if (p.id == "p1") {
                    p.copy(
                        survivors = p.survivors.map { s ->
                            if (s.isDead) s.copy(equippedItemIds = listOf(deadGearToken)) else s
                        },
                    )
                } else {
                    p
                }
            },
        )
        val rawRedactedForP2 = DowStateCodec.stateToRedactedJson(dowStateWithDeadGear, viewerPlayerId = "p2")
        assertFalse("GAME-17: Raw redacted JSON must strip dead survivor equippedItemIds", rawRedactedForP2.contains(deadGearToken))
        val redactedForP2 = DowStateCodec.stateFromJson(rawRedactedForP2)!!
        assertEquals("GAME-15: Non-actor must not see keptItemId on noise roll", "HIDDEN", redactedForP2.lastNoiseDieRoll?.keptItemId)
        val rawRedactedForActor = DowStateCodec.stateToRedactedJson(dowStateWithDeadGear, viewerPlayerId = "p1")
        val redactedForActor = DowStateCodec.stateFromJson(rawRedactedForActor)!!
        assertEquals("GAME-15: Acting player retains keptItemId on own noise roll", "molotov", redactedForActor.lastNoiseDieRoll?.keptItemId)
        val deadSurvForP2 = redactedForP2.players.first { it.id == "p1" }.survivors.first { it.isDead }
        assertTrue("GAME-17: Dead survivor equippedItemIds must be stripped in redacted JSON", deadSurvForP2.equippedItemIds.isEmpty())

        // GAME-21: Monopoly asset-rich/cash-poor player cannot declare bankruptcy
        val monoBase = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p0", "Alice", 0, false, MonopolyToken.forSeat(0)),
                MonopolySeatSpec("p1", "Bob", 1, false, MonopolyToken.forSeat(1)),
            ),
            matchId = "mono_asset_rich",
            seed = 11L,
        )
        val assetRichDebt = monoBase.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = monoBase.players.map { if (it.id == "p0") it.copy(cash = 10) else it },
            properties = monoBase.properties + (
                39 to com.example.games.monopoly.model.MonopolyPropertyState(
                    spaceIndex = 39,
                    ownerId = "p0",
                    buildingLevel = 0,
                    mortgaged = false,
                )
                ),
            pendingDebt = MonopolyDebtState(
                debtorId = "p0",
                creditorId = "p1",
                amount = 150,
                reasonEn = "Rent",
                reasonFa = "اجاره",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
            ),
        )
        val afterAssetRichAttempt = MonopolyEngine.declareBankruptcy(assetRichDebt, "p0")
        assertFalse("GAME-21: Asset-rich player with mortgage value >= debt cannot declare bankruptcy", afterAssetRichAttempt.playerById("p0")!!.bankrupt)

        // GAME-27: Risk rejects blank senderId
        val riskState = RiskEngine.createNewMatch(
            sessionId = "risk_blank_sender",
            mode = GameMode.ONLINE,
            seats = listOf(
                LobbySeat("p0", "Alice", 0, host = true),
                LobbySeat("p1", "Bob", 1),
            ),
            random = Random(15L),
        )
        val blankOutcome = RiskEngine.applyAction(
            riskState,
            RiskAction(senderId = "   ", actionType = RiskActionTypes.END_TURN),
        )
        assertFalse("GAME-27: Blank senderId must be rejected by RiskEngine", blankOutcome.accepted)

        // SEC-09: Preparation sanitizer fails closed on malformed JSON
        assertNull(
            "SEC-09: Malformed prep state JSON must return null instead of raw JSON",
            GamePreparationCodec.sanitizeStateJsonForNearby("{not_valid_json"),
        )
    }

    @Test
    fun pass13DeadOfWinterReconnectAndRaxxonRegressions() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.ONLINE,
            settings = DowGameSettings(
                randomSeed = 31L,
                modules = listOf(com.example.games.deadofwinter.model.DowModule.RAXXON.name),
            ),
            sessionId = "dow_pass13_reg",
        )

        // GAME-07: Disconnect -> bot takeover -> reclaim restores human seat; HOST_KICKED stays blocked
        val disconnected = DowEngine.markPlayerDisconnected(base, "p2", nowEpochMs = 10_000L)
        assertEquals(10_000L, disconnected.playerById("p2")!!.disconnectedAtEpochMs)
        val heartbeatCleared = DowEngine.markPlayerReconnected(disconnected, "p2")
        assertNull("GAME-07: Heartbeat reconnect clears disconnectedAtEpochMs", heartbeatCleared.playerById("p2")!!.disconnectedAtEpochMs)

        val botTaken = DowEngine.replacePlayerWithBot(disconnected, "p2", "DISCONNECT_TIMEOUT")
        assertTrue(botTaken.playerById("p2")!!.isBot)
        assertTrue(botTaken.playerById("p2")!!.originalHumanSeat)
        val reclaimed = DowEngine.reclaimSeatFromBot(botTaken, "p2")
        val p2Restored = reclaimed.playerById("p2")!!
        assertFalse("GAME-07: Reclaimed seat must return to human control", p2Restored.isBot)
        assertNull(p2Restored.replacedByBotReason)
        assertNull(p2Restored.disconnectedAtEpochMs)

        val hostKicked = DowEngine.replacePlayerWithBot(base, "p2", "HOST_KICKED")
        val blockedReclaim = DowEngine.reclaimSeatFromBot(hostKicked, "p2")
        assertTrue("GAME-07: HOST_KICKED seat must remain bot-controlled", blockedReclaim.playerById("p2")!!.isBot)

        // GAME-08: Positive Raxxon item played from Colony draws from DowBoard.RAXXON deck
        val p1 = base.playerById("p1")!!
        val colonySurv = p1.livingSurvivors().first().copy(locationId = DowBoard.COLONY_ID)
        val raxxonItemId = DowItems.catalog.first {
            it.deck.equals(DowBoard.RAXXON, ignoreCase = true) && it.playEffect == DowPlayEffect.DRAW_ITEM
        }.id
        val drawnItemId = DowItems.catalog.first { it.id != raxxonItemId }.id
        val raxxonState = base.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            activePlayerIndex = 0,
            players = base.players.map { pl ->
                if (pl.id == "p1") {
                    pl.copy(
                        hand = listOf(raxxonItemId),
                        survivors = listOf(colonySurv) + pl.survivors.drop(1),
                    )
                } else {
                    pl
                }
            },
            locations = base.locations + (
                DowBoard.RAXXON to DowLocationState(
                    id = DowBoard.RAXXON,
                    itemDeck = listOf(drawnItemId),
                )
            ),
        )
        val raxxonPlay = DowEngine.applyAction(
            raxxonState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.PLAY_ITEM,
                survivorId = colonySurv.instanceId,
                itemId = raxxonItemId,
                locationId = DowBoard.COLONY_ID,
            ),
            Random(42L),
        )
        assertTrue("GAME-08: Positive Raxxon item played at Colony must succeed: ${raxxonPlay.errorMessage}", raxxonPlay.accepted)
        assertEquals(
            "GAME-08: Raxxon deck must shrink by 1 card when drawing from RAXXON",
            0,
            raxxonPlay.state.locations.getValue(DowBoard.RAXXON).itemDeck.size,
        )
        assertTrue(
            "GAME-08: Drawn card from Raxxon deck must enter player hand",
            raxxonPlay.state.playerById("p1")!!.hand.contains(drawnItemId),
        )
    }

    @Test
    fun pass13PowerGridPathfindingOverrideRedactionAndFallbackRegressions() {
        val seats3 = listOf(
            PowerGridSeatConfig(id = "p0", name = "A", isBot = false, colorHex = 0xFFE08A3CL),
            PowerGridSeatConfig(id = "p1", name = "B", isBot = false, colorHex = 0xFF3C9AA3L),
            PowerGridSeatConfig(id = "p2", name = "C", isBot = true, colorHex = 0xFFD94F45L),
        )
        val match3 = PowerGridEngine.createMatch(
            matchId = "pg_pass13_reg",
            seed = 77L,
            map = PowerGridMap.GERMANY,
            seats = seats3,
        )

        // GAME-02: shortestPath strictly filters inactive regions (never traverses or targets inactive cities)
        val germanyGraph = PowerGridMapGraph.forMap(PowerGridMap.GERMANY)
        val activeRegions = match3.activeRegionIndices
        val activeCities = germanyGraph.cities.filter { it.regionIndex in activeRegions }
        val inactiveCity = germanyGraph.cities.first { it.regionIndex !in activeRegions }
        val srcActive = activeCities.first()
        val dstActive = activeCities.last()
        assertNull(
            "GAME-02: shortestPath must reject targets in inactive regions",
            germanyGraph.shortestPath(setOf(srcActive.id), inactiveCity.id, activeRegionIndices = activeRegions),
        )
        val activePath = germanyGraph.shortestPath(setOf(srcActive.id), dstActive.id, activeRegionIndices = activeRegions)
        assertNotNull("GAME-02: Active regions must remain mutually reachable", activePath)
        assertTrue(
            "GAME-02: Every intermediate city on path must belong to activeRegionIndices",
            activePath!!.cityIds.all { cid -> germanyGraph.cityById[cid]!!.regionIndex in activeRegions },
        )

        // GAME-03: poweredCitiesOverride caps payout to requested cities and rejects out-of-range overrides
        val activeCityIds = activeCities.take(3).map { it.id }.toSet()
        val bureauState = match3.copy(
            phase = PowerGridPhase.BUREAUCRACY,
            turnOrder = listOf("p0", "p1", "p2"),
            phasePlayerIndex = 0,
            players = match3.players.map { pl ->
                if (pl.id == "p0") {
                    pl.copy(
                        money = 50,
                        cities = activeCityIds,
                        plants = listOf(
                            PowerGridOwnedPlant(
                                plantId = "P08", // Coal plant powering 2 cities (burn 3 coal)
                                stored = mapOf(PowerGridResource.COAL to 3),
                            ),
                        ),
                    )
                } else {
                    pl
                }
            },
        )
        val invalidOverride = PowerGridEngine.applyAction(
            bureauState,
            PowerGridAction.ProduceElectricity(
                playerId = "p0",
                activatedPlantIds = listOf("P08"),
                poweredCitiesOverride = 5,
            ),
        )
        assertFalse("GAME-03: poweredCitiesOverride above max powerable must be rejected", invalidOverride.ok)
        val validOverride = PowerGridEngine.applyAction(
            bureauState,
            PowerGridAction.ProduceElectricity(
                playerId = "p0",
                activatedPlantIds = listOf("P08"),
                poweredCitiesOverride = 1,
            ),
        )
        assertTrue("GAME-03: Valid poweredCitiesOverride=1 must succeed: ${validOverride.error}", validOverride.ok)
        val expectedPayout1 = PowerGridRules.payoutForCities(1)
        assertEquals(1, validOverride.state.playerById("p0")!!.lastPoweredCities)
        assertEquals(expectedPayout1, validOverride.state.playerById("p0")!!.lastIncome)
        assertEquals(50 + expectedPayout1, validOverride.state.playerById("p0")!!.money)

        // GAME-04: GAME_OVER redaction still hides plantDeck/pendingStep3; unknown map returns null
        val gameOverState = match3.copy(phase = PowerGridPhase.GAME_OVER, pendingStep3 = true)
        val redactedOver = PowerGridStateCodec.redactState(gameOverState, viewerPlayerId = "p1")
        assertTrue("GAME-04: GAME_OVER redacted state must keep isRedacted=true", PowerGridStateCodec.isRedactedState(redactedOver))
        assertFalse("GAME-04: GAME_OVER redacted state must clear pendingStep3", redactedOver.pendingStep3)
        assertTrue("GAME-04: GAME_OVER redacted plantDeck must mask real IDs", redactedOver.plantDeck.all { it.startsWith("hidden_") })
        val unknownMapJson = PowerGridStateCodec.encodeState(match3).replace("\"GERMANY\"", "\"UNKNOWN_MAP_XYZ\"")
        assertNull("GAME-04: Unknown map name must fail closed to null instead of defaulting to GERMANY", PowerGridStateCodec.decodeState(unknownMapJson))

        // GAME-05: Full auction win at max plants triggers pendingDiscardPlayerId, rejects wrong phase, caps Australia paths at 20
        val auctionFullState = match3.copy(
            phase = PowerGridPhase.AUCTION,
            round = 2,
            turnOrder = listOf("p0", "p1", "p2"),
            phasePlayerIndex = 0,
            marketCurrent = listOf("P10", "P11", "P12", "P13"),
            players = match3.players.map { pl ->
                if (pl.id == "p0") {
                    pl.copy(
                        money = 80,
                        plants = listOf(
                            PowerGridOwnedPlant("P04", mapOf(PowerGridResource.COAL to 2)),
                            PowerGridOwnedPlant("P08", emptyMap()),
                            PowerGridOwnedPlant("P03", emptyMap()),
                        ),
                    )
                } else {
                    pl
                }
            },
        )
        val started = PowerGridEngine.applyAction(auctionFullState, PowerGridAction.StartAuction("p0", "P10"))
        assertTrue(started.ok)
        val pass1 = PowerGridEngine.applyAction(started.state, PowerGridAction.PassBid("p1"))
        assertTrue(pass1.ok)
        val pass2 = PowerGridEngine.applyAction(pass1.state, PowerGridAction.PassBid("p2"))
        assertTrue(pass2.ok)
        assertEquals("GAME-05: Winning a 4th plant must set pendingDiscardPlayerId", "p0", pass2.state.pendingDiscardPlayerId)
        val wrongPhaseDiscard = PowerGridEngine.applyAction(
            pass2.state.copy(phase = PowerGridPhase.BUILD_NETWORK),
            PowerGridAction.DiscardPlant("p0", "P04"),
        )
        assertFalse("GAME-05: DiscardPlant outside AUCTION phase must be rejected", wrongPhaseDiscard.ok)
        val okDiscard = PowerGridEngine.applyAction(pass2.state, PowerGridAction.DiscardPlant("p0", "P04"))
        assertTrue("GAME-05: DiscardPlant in AUCTION must succeed: ${okDiscard.error}", okDiscard.ok)
        assertEquals(2, okDiscard.state.playerById("p0")!!.totalStored(PowerGridResource.COAL))

        val ausGraph = PowerGridMapGraph.forMap(PowerGridMap.AUSTRALIA)
        val ausNet0 = ausGraph.cities.filter { it.networkId == ausGraph.cities.first().networkId }
        val cappedPath = ausGraph.shortestPath(setOf(ausNet0.first().id), ausNet0.last().id)
        assertNotNull(cappedPath)
        assertTrue("GAME-05: Australia shortestPath connection cost must be capped at 20", cappedPath!!.cost <= 20)

        // GAME-06: Round-1 bot fallback returns legal StartAuction instead of illegal PassAuction
        val round1Bot = match3.playerById("p2")!!.copy(plants = emptyList(), money = 50)
        val round1State = match3.copy(
            phase = PowerGridPhase.AUCTION,
            round = 1,
            auction = null,
            turnOrder = listOf("p2", "p0", "p1"),
            phasePlayerIndex = 0,
            players = match3.players.map { if (it.id == "p2") round1Bot else it },
        )
        val fallback = PowerGridSessionViewModel.computeSafeFallbackBotAction(round1State, round1Bot)
        assertTrue("GAME-06: Round-1 no-plant fallback must be StartAuction", fallback is PowerGridAction.StartAuction)
        val appliedFallback = PowerGridEngine.applyAction(round1State, fallback!!)
        assertTrue("GAME-06: Round-1 fallback StartAuction must be accepted by engine: ${appliedFallback.error}", appliedFallback.ok)
    }

    @Test
    fun pass13NearbyChannelBindingGameIdAndMarsCorpLogRegressions() {
        // SEC-01: Disconnect keeps seat protected against hijack; channel-bound v2 proof blocks
        // cross-channel relay and rotates the session token on reconnect.
        val registry = NearbyEndpointAuthRegistry()
        registry.reset(hostPlayerId = "host_0")
        val lobbyAccepted = registry.authenticateHello("ep_1", "p1", presentedToken = null)
        assertTrue(lobbyAccepted is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        val token1 = (lobbyAccepted as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted).sessionToken

        // Disconnect preserves seat token so an unauthenticated attacker cannot hijack p1
        registry.onEndpointDisconnected("ep_1")
        val hijackAttempt = registry.authenticateHello("ep_attacker", "p1", presentedToken = null)
        assertTrue("SEC-01: Unauthenticated endpoint must not hijack disconnected seat", hijackAttempt is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        // Lock match seats and test channel-bound v2 proof anti-relay + token rotation on reconnect
        registry.lockMatchSeats(allowedHumanPlayerIds = setOf("p1"), botPlayerIds = emptySet())
        val challenge = "nonce_abc_123"
        val legitProof = NearbyEndpointAuthRegistry.computeTokenProof(
            sessionToken = token1,
            challenge = challenge,
            gameId = "powergrid",
            playerId = "p1",
            channelBinding = "ukey2_channel_A",
        )
        val relayedAttempt = registry.authenticateHello(
            endpointId = "ep_mitm",
            claimedPlayerId = "p1",
            presentedToken = null,
            challenge = challenge,
            tokenProof = legitProof,
            gameId = "powergrid",
            channelBinding = "ukey2_channel_B",
        )
        assertTrue("SEC-01: Proof computed for channel A must be rejected on channel B", relayedAttempt is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        val validAttempt = registry.authenticateHello(
            endpointId = "ep_3",
            claimedPlayerId = "p1",
            presentedToken = null,
            challenge = challenge,
            tokenProof = legitProof,
            gameId = "powergrid",
            channelBinding = "ukey2_channel_A",
        )
        assertTrue("SEC-01: Matching UKEY2 channel-bound proof must succeed", validAttempt is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        val rotatedToken = (validAttempt as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted).sessionToken
        assertNotEquals("SEC-01: Successful reconnect must rotate session token", token1, rotatedToken)

        // SEC-05: filterAuthenticatedIncomingPacket rejects blank and mismatched gameId when activeGameId is set
        val blankGamePacket = NearbyWirePacket(type = "PLAYER_ACTION", gameId = "", senderPlayerId = "spoof", actionJson = "{}")
        assertNull(
            "SEC-05: Blank gameId packet must be dropped when activeGameId is set",
            NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
                role = NearbyRole.HOST,
                hostEndpointId = null,
                endpointId = "ep_3",
                authenticatedPlayerId = "p1",
                packet = blankGamePacket,
                activeGameId = "powergrid",
            ),
        )
        val wrongGamePacket = blankGamePacket.copy(gameId = "catan")
        assertNull(
            "SEC-05: Cross-game packet must be dropped when activeGameId is set",
            NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
                role = NearbyRole.HOST,
                hostEndpointId = null,
                endpointId = "ep_3",
                authenticatedPlayerId = "p1",
                packet = wrongGamePacket,
                activeGameId = "powergrid",
            ),
        )
        val validGamePacket = blankGamePacket.copy(gameId = "powergrid")
        val filtered = NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
            role = NearbyRole.HOST,
            hostEndpointId = null,
            endpointId = "ep_3",
            authenticatedPlayerId = "p1",
            packet = validGamePacket,
            activeGameId = "powergrid",
        )
        assertNotNull(filtered)
        assertEquals("p1", filtered!!.senderPlayerId)

        // GAME-13: Mars CHOOSE_CARD_FOR_RESOURCE & telemetry delta formatter resolve Arklight/Recyclon corp names & resource types
        val marsBase = MarsRulesEngine.createMatch(
            matchId = "mars_corp_log",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig(id = "p1", name = "Aria", isBot = false),
                MarsSeatConfig(id = "p2", name = "Bram", isBot = true),
            ),
            seed = 17L,
        )
        val arklightState = marsBase.copy(
            phase = MarsPhase.MARS_ACTION,
            activePlayerIndex = 0,
            players = listOf(
                marsBase.players[0].copy(
                    corporationId = MarsCorpCatalog.ARKLIGHT,
                    cardResources = emptyMap(),
                ),
                marsBase.players[1],
            ),
            pendingPrompt = MarsPendingPrompt(
                kind = MarsPromptKind.CHOOSE_CARD_FOR_RESOURCE,
                playerId = "p1",
                sourceCardId = "c091_large_convoy",
                targetAmount = 2,
                candidateCardIds = listOf(MarsCorpCatalog.ARKLIGHT),
                titleEn = "Choose animal target",
                titleFa = "هدف حیوان را انتخاب کنید",
            ),
        )
        val afterArklight = MarsRulesEngine.applyAction(
            arklightState,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_CARD_PROMPT, playerId = "p1", cardId = MarsCorpCatalog.ARKLIGHT),
        ).getOrThrow()
        val lastLog = afterArklight.structuredLog.last()
        assertTrue("GAME-13: Arklight log must include 'Arklight', got: ${lastLog.detailEn}", lastLog.detailEn.contains("Arklight"))
        assertFalse("GAME-13: Arklight log must not leak raw corp ID", lastLog.detailEn.contains(MarsCorpCatalog.ARKLIGHT))
        assertTrue("GAME-13: Arklight log must use Animal resource type, got: ${lastLog.titleEn}", lastLog.titleEn.contains("Animal"))
        assertFalse("GAME-13: Arklight log must not fall back to Token", lastLog.titleEn.contains("Token"))

        val deltaEn = MarsTelemetryLogFormatter.summarizeStateDiff(arklightState, afterArklight, "p1", isPersian = false)
        assertTrue("GAME-13: Telemetry delta must format Arklight Animal gain, got: $deltaEn", deltaEn.contains("Animal") && deltaEn.contains("Arklight"))

        val recyclonBefore = marsBase.copy(
            players = listOf(
                marsBase.players[0].copy(corporationId = MarsCorpCatalog.RECYCLON, cardResources = emptyMap()),
                marsBase.players[1],
            ),
        )
        val recyclonAfter = recyclonBefore.copy(
            players = listOf(
                recyclonBefore.players[0].copy(cardResources = mapOf(MarsCorpCatalog.RECYCLON to 1)),
                recyclonBefore.players[1],
            ),
        )
        val recyclonDeltaEn = MarsTelemetryLogFormatter.summarizeStateDiff(recyclonBefore, recyclonAfter, "p1", isPersian = false)
        assertTrue("GAME-13: Telemetry delta must format Recyclon Microbe gain, got: $recyclonDeltaEn", recyclonDeltaEn.contains("Microbe") && recyclonDeltaEn.contains("Recyclon"))
        val arklightDeltaFa = MarsTelemetryLogFormatter.summarizeStateDiff(arklightState, afterArklight, "p1", isPersian = true)
        assertTrue(
            "GAME-05: Persian Arklight delta must strictly localize corp and animal resource, got: $arklightDeltaFa",
            arklightDeltaFa.contains("آرک‌لایت") && arklightDeltaFa.contains("حیوان"),
        )
        val recyclonDeltaFa = MarsTelemetryLogFormatter.summarizeStateDiff(recyclonBefore, recyclonAfter, "p1", isPersian = true)
        assertTrue(
            "GAME-05: Persian Recyclon delta must localize corp and microbe resource, got: $recyclonDeltaFa",
            recyclonDeltaFa.contains("ریسایکلون") && recyclonDeltaFa.contains("میکروب"),
        )
    }

    @Test
    fun pass14AuditRegressions() {
        // SEC-03: Strict wire mode rejects raw bearer token replay AND blank channelBinding downgrade
        val reg = NearbyEndpointAuthRegistry()
        reg.reset(hostPlayerId = "host_p0")
        val firstHello = reg.authenticateHello("ep_1", "p1", presentedToken = null)
        assertTrue(firstHello is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        val token = (firstHello as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted).sessionToken
        reg.lockMatchSeats(allowedHumanPlayerIds = setOf("p1"), botPlayerIds = emptySet())

        val directBlocked = reg.authenticateHello(
            endpointId = "ep_2",
            claimedPlayerId = "p1",
            presentedToken = token,
            allowDirectToken = false,
            requireChannelBinding = true,
        )
        assertTrue("SEC-03: Raw bearer token must be rejected when allowDirectToken=false", directBlocked is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        val v1Proof = NearbyEndpointAuthRegistry.computeTokenProof(
            sessionToken = token,
            challenge = "chal_14",
            gameId = "powergrid",
            playerId = "p1",
            channelBinding = "",
        )
        val blankChannelBlocked = reg.authenticateHello(
            endpointId = "ep_2",
            claimedPlayerId = "p1",
            presentedToken = null,
            challenge = "chal_14",
            tokenProof = v1Proof,
            gameId = "powergrid",
            channelBinding = "",
            allowDirectToken = false,
            requireChannelBinding = true,
        )
        assertTrue("SEC-03: Blank channelBinding downgrade must fail closed when requireChannelBinding=true", blankChannelBlocked is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        val v2Proof = NearbyEndpointAuthRegistry.computeTokenProof(
            sessionToken = token,
            challenge = "chal_14",
            gameId = "powergrid",
            playerId = "p1",
            channelBinding = "ukey2:bound-14",
        )
        val boundAccepted = reg.authenticateHello(
            endpointId = "ep_2",
            claimedPlayerId = "p1",
            presentedToken = null,
            challenge = "chal_14",
            tokenProof = v2Proof,
            gameId = "powergrid",
            channelBinding = "ukey2:bound-14",
            allowDirectToken = false,
            requireChannelBinding = true,
        )
        assertTrue("SEC-03: Valid channel-bound proof must succeed", boundAccepted is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)

        // GAME-01: Power Grid poweredCitiesOverride=0 skips plant activation and burns zero fuel
        val pgMatch = PowerGridEngine.createMatch(
            matchId = "pg_pass14_zero_override",
            seed = 77L,
            map = PowerGridMap.GERMANY,
            seats = listOf(
                PowerGridSeatConfig(id = "p0", name = "Alice", isBot = false, colorHex = 0xFFE08A3CL),
                PowerGridSeatConfig(id = "p1", name = "Bob", isBot = true, colorHex = 0xFF3C9AA3L),
                PowerGridSeatConfig(id = "p2", name = "Carol", isBot = true, colorHex = 0xFFD94F45L),
            ),
        )
        val p0Id = pgMatch.players.first().id
        val coalPlant = PowerGridOwnedPlant(plantId = "P04", stored = mapOf(PowerGridResource.COAL to 2))
        val p0Before = pgMatch.players.first().copy(
            cities = setOf("germany_hamburg", "germany_bremen"),
            plants = listOf(coalPlant),
        )
        val (zeroPlan, zeroErr) = PowerGridNetwork.validateCustomPowerPlan(
            player = p0Before,
            activatedPlantIds = listOf("P04"),
            poweredCitiesOverride = 0,
        )
        assertNull("GAME-01: override=0 must be accepted: $zeroErr", zeroErr)
        assertNotNull(zeroPlan)
        assertTrue("GAME-01: override=0 must not activate plants", zeroPlan!!.activatedPlantIds.isEmpty())
        assertTrue("GAME-01: override=0 must not burn fuel", zeroPlan.resourcesToBurn.isEmpty())
        val p0After = PowerGridNetwork.applyPowerPlan(p0Before, zeroPlan, emptySet())
        assertEquals("GAME-01: Coal stored must remain untouched when powering 0 cities", 2, p0After.plants.first().stored[PowerGridResource.COAL])
        assertEquals("GAME-01: Payout for 0 cities must be base 10 Elektro", PowerGridRules.payoutForCities(0), p0After.lastIncome)

        // GAME-02: Active regions across 2..6 players on Germany are exact official counts AND contiguous via region graph BFS
        val germanyGraph = PowerGridMapGraph.forMap(PowerGridMap.GERMANY)
        val regionAdj = mutableMapOf<Int, MutableSet<Int>>()
        germanyGraph.edges.forEach { edge ->
            val ra = germanyGraph.cityById[edge.a]?.regionIndex ?: return@forEach
            val rb = germanyGraph.cityById[edge.b]?.regionIndex ?: return@forEach
            if (ra != rb) {
                regionAdj.getOrPut(ra) { mutableSetOf() }.add(rb)
                regionAdj.getOrPut(rb) { mutableSetOf() }.add(ra)
            }
        }
        val expectedCounts = mapOf(2 to 3, 3 to 3, 4 to 4, 5 to 5, 6 to 5)
        for ((pc, expected) in expectedCounts) {
            val m = PowerGridEngine.createMatch(
                matchId = "pg_pass14_reg_$pc",
                seed = 100L + pc,
                map = PowerGridMap.GERMANY,
                seats = (1..pc).map { idx ->
                    PowerGridSeatConfig(
                        id = "p$idx",
                        name = "P$idx",
                        isBot = idx > 1,
                        colorHex = 0xFFE08A3CL + idx,
                    )
                },
            )
            assertEquals("GAME-02: Germany $pc-player active regions must be $expected", expected, m.activeRegionIndices.size)
            val visited = mutableSetOf<Int>()
            val queue = ArrayDeque<Int>()
            val startRegion = m.activeRegionIndices.first()
            visited += startRegion
            queue.addLast(startRegion)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                for (nbr in regionAdj[cur].orEmpty()) {
                    if (nbr in m.activeRegionIndices && visited.add(nbr)) {
                        queue.addLast(nbr)
                    }
                }
            }
            assertEquals("GAME-02: Germany $pc-player active regions must form one contiguous component", m.activeRegionIndices, visited)
        }

        // GAME-02: Round-1 passAuction enforces minBidFor(cheapest) and allows pass when player cannot afford cheapest plant
        val starterId = pgMatch.turnOrder.first()
        val cheapestPlant = pgMatch.marketCurrent.mapNotNull { PowerGridPlantCatalog.plantById(it) }
            .minBy { PowerGridEngine.minBidFor(pgMatch, it) }
        val cheapestMinBid = PowerGridEngine.minBidFor(pgMatch, cheapestPlant)
        val exactFundsState = pgMatch.copy(
            phase = PowerGridPhase.AUCTION,
            round = 1,
            phasePlayerIndex = 0,
            players = pgMatch.players.map { if (it.id == starterId) it.copy(money = cheapestMinBid, plants = emptyList()) else it },
        )
        assertFalse(
            "GAME-02: Player who can afford cheapest plant (minBid=$cheapestMinBid) cannot pass in Round 1",
            PowerGridEngine.applyAction(exactFundsState, PowerGridAction.PassAuction(starterId)).ok,
        )
        val shortFundsState = exactFundsState.copy(
            players = exactFundsState.players.map { if (it.id == starterId) it.copy(money = (cheapestMinBid - 1).coerceAtLeast(0)) else it },
        )
        assertTrue(
            "GAME-02: Player below cheapest plant minBid must be allowed to pass in Round 1 instead of deadlocking",
            PowerGridEngine.applyAction(shortFundsState, PowerGridAction.PassAuction(starterId)).ok,
        )

        // GAME-04: Omitted "map" JSON field must fail closed (return null) instead of defaulting to USA
        val missingMapJson = """{"revision":1,"matchId":"m1","seed":5,"players":[],"turnOrder":[]}"""
        assertNull("GAME-04: Codec must reject JSON omitting map field", PowerGridStateCodec.decodeState(missingMapJson))

        // GAME-05: Stale pendingDiscardPlayerId rejected when player is at/below maxAllowed
        val staleDiscardState = pgMatch.copy(
            phase = PowerGridPhase.AUCTION,
            pendingDiscardPlayerId = p0Id,
            players = pgMatch.players.map { if (it.id == p0Id) p0Before else it },
        )
        val staleDiscardRes = PowerGridEngine.applyAction(staleDiscardState, PowerGridAction.DiscardPlant(p0Id, "P04"))
        assertFalse("GAME-05: Discard must be rejected when player does not exceed plant cap", staleDiscardRes.ok)

        // GAME-06: Playing Raxxon Experimental Pill draws a Raxxon item AND rolls exposure die
        val dowMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Alice", 0, host = true),
                LobbySeat("p2", "Bob", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                randomSeed = 31L,
                modules = listOf(com.example.games.deadofwinter.model.DowModule.RAXXON.name),
            ),
            sessionId = "dow_raxxon_pill_test",
        )
        val pillItemId = com.example.games.deadofwinter.data.DowItems.catalog
            .first { it.id.startsWith("raxxon_pill_") }
            .id
        val dowActive = dowMatch.players.first()
        val withPill = dowMatch.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            activePlayerIndex = 0,
            players = dowMatch.players.map { p ->
                if (p.id == dowActive.id) p.copy(hand = p.hand + pillItemId) else p
            },
        )
        val pillOutcome = DowEngine.applyAction(
            withPill,
            DowAction(
                senderId = dowActive.id,
                actionType = DowActionTypes.PLAY_ITEM,
                itemId = pillItemId,
                survivorId = dowActive.livingSurvivors().first().instanceId,
            ),
            random = Random(99L),
        )
        assertTrue(
            "GAME-06: Playing raxxon_pill must succeed: ${pillOutcome.errorMessage}",
            pillOutcome.accepted,
        )
        assertTrue("GAME-06: Playing raxxon_pill must roll exposure die", pillOutcome.rolls.isNotEmpty())

        // UI-02 / UI-03: Pure JVM bitmap subsampling, bucketing, dynamic RFC 9649 WebP alpha detection, and RGB_565 policy
        assertEquals(256, AsyncDrawableBitmapCache.bucketPx(200))
        assertEquals(128, AsyncDrawableBitmapCache.bucketPx(10))
        assertEquals(1088, AsyncDrawableBitmapCache.bucketPx(4096))
        assertEquals(4, AsyncDrawableBitmapCache.computeInSampleSize(1024, 1024, 256, 256))
        assertEquals(8, AsyncDrawableBitmapCache.computeInSampleSize(2048, 2048, 256, 256))
        assertEquals(2, AsyncDrawableBitmapCache.computeInSampleSize(600, 600, 256, 256))
        assertEquals(1, AsyncDrawableBitmapCache.computeInSampleSize(200, 200, 256, 256))
        assertTrue("UI-02: Opaque JPEG must use RGB_565", AsyncDrawableBitmapCache.shouldUseRgb565("image/jpeg", hasAlpha = false))
        assertTrue("UI-02: Opaque WebP must use RGB_565", AsyncDrawableBitmapCache.shouldUseRgb565("image/webp", hasAlpha = false))
        assertFalse("UI-02: Alpha WebP must stay ARGB_8888", AsyncDrawableBitmapCache.shouldUseRgb565("image/webp", hasAlpha = true))
        assertFalse("UI-02: PNG must stay ARGB_8888", AsyncDrawableBitmapCache.shouldUseRgb565("image/png", hasAlpha = false))

        fun riffWebp(fourCc: String, extraSize: Int = 16): ByteArray {
            val buf = ByteArray(16 + extraSize)
            "RIFF".toByteArray().copyInto(buf, 0)
            "WEBP".toByteArray().copyInto(buf, 8)
            fourCc.toByteArray().copyInto(buf, 12)
            return buf
        }
        assertFalse("UI-02: Lossy VP8 chunk has no alpha", AsyncDrawableBitmapCache.webpHeaderHasAlpha(riffWebp("VP8 ")))
        val vp8xNoAlpha = riffWebp("VP8X").also { it[20] = 0x00 }
        val vp8xAlpha = riffWebp("VP8X").also { it[20] = 0x10 }
        assertFalse("UI-02: VP8X without alpha bit must report false", AsyncDrawableBitmapCache.webpHeaderHasAlpha(vp8xNoAlpha))
        assertTrue("UI-02: VP8X with alpha bit (0x10) must report true", AsyncDrawableBitmapCache.webpHeaderHasAlpha(vp8xAlpha))
        val vp8lNoAlpha = riffWebp("VP8L").also { it[20] = 0x2F; it[24] = 0x00 }
        val vp8lAlpha = riffWebp("VP8L").also { it[20] = 0x2F; it[24] = 0x10 }
        assertFalse("UI-02: VP8L with alpha_is_used=0 must report false", AsyncDrawableBitmapCache.webpHeaderHasAlpha(vp8lNoAlpha))
        assertTrue("UI-02: VP8L with alpha_is_used=1 must report true", AsyncDrawableBitmapCache.webpHeaderHasAlpha(vp8lAlpha))
        assertTrue("UI-02: Truncated header must fail safe to alpha=true", AsyncDrawableBitmapCache.webpHeaderHasAlpha(ByteArray(10)))

        // SEC-02: Default authenticateHello rejects raw bearer token and blank channel binding
        assertTrue(
            "SEC-02: Default authenticateHello must reject raw direct token",
            reg.authenticateHello("ep_default_raw", "p1", presentedToken = token) is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected,
        )
        assertTrue(
            "SEC-02: Default authenticateHello must reject blank channelBinding proof",
            reg.authenticateHello(
                endpointId = "ep_default_blank",
                claimedPlayerId = "p1",
                presentedToken = null,
                challenge = "chal_14",
                tokenProof = v1Proof,
                gameId = "powergrid",
                channelBinding = "",
            ) is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected,
        )

        // GAME-03: Dead of Winter UI-shaped PLAY_ITEM (survivorId=null, targetSurvivorId=secondSurvivor) rolls exposure on that exact survivor
        val secondSurvivor = dowActive.livingSurvivors().last()
        assertNotEquals("Test requires at least two distinct living survivors", dowActive.livingSurvivors().first().instanceId, secondSurvivor.instanceId)
        val uiShapedPillOutcome = DowEngine.applyAction(
            withPill,
            DowAction(
                senderId = dowActive.id,
                actionType = DowActionTypes.PLAY_ITEM,
                itemId = pillItemId,
                survivorId = null,
                targetSurvivorId = secondSurvivor.instanceId,
            ),
            random = Random(101L),
        )
        assertTrue("GAME-03: UI-shaped raxxon_pill play must succeed: ${uiShapedPillOutcome.errorMessage}", uiShapedPillOutcome.accepted)
        assertTrue("GAME-03: UI-shaped raxxon_pill play must roll exposure die", uiShapedPillOutcome.rolls.isNotEmpty())
        assertEquals(
            "GAME-03: Exposure roll must target the exact selected targetSurvivorId",
            secondSurvivor.instanceId,
            uiShapedPillOutcome.rolls.first().survivorId,
        )

        // GAME-04: Dead of Winter RESPOND_CARD_REQUEST giving a Raxxon pill draws from Raxxon deck AND rolls exposure
        val giver = dowMatch.players[1]
        val requesterSurvivor = dowActive.livingSurvivors().first()
        val pendingReqState = dowMatch.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            activePlayerIndex = 0,
            players = dowMatch.players.map { p ->
                if (p.id == giver.id) p.copy(hand = p.hand + pillItemId) else p
            },
            pendingCardRequest = com.example.games.deadofwinter.model.DowPendingCardRequest(
                requesterId = dowActive.id,
                requesterSurvivorId = requesterSurvivor.instanceId,
                targetPlayerId = giver.id,
                locationId = requesterSurvivor.locationId,
            ),
        )
        val raxxonDeckBefore = pendingReqState.locations[DowBoard.RAXXON]?.itemDeck?.size ?: 0
        val reqPillOutcome = DowEngine.applyAction(
            pendingReqState,
            DowAction(
                senderId = giver.id,
                actionType = DowActionTypes.RESPOND_CARD_REQUEST,
                itemId = pillItemId,
            ),
            random = Random(102L),
        )
        assertTrue("GAME-04: Requested raxxon_pill transfer must succeed: ${reqPillOutcome.errorMessage}", reqPillOutcome.accepted)
        val raxxonDeckAfter = reqPillOutcome.state.locations[DowBoard.RAXXON]?.itemDeck?.size ?: 0
        assertEquals("GAME-04: Requested raxxon_pill must draw 1 card from Raxxon deck", raxxonDeckBefore - 1, raxxonDeckAfter)
        assertTrue("GAME-04: Requested raxxon_pill must return exposure roll in outcome", reqPillOutcome.rolls.isNotEmpty())
        assertEquals(
            "GAME-04: Requested raxxon_pill exposure must target requester survivor",
            requesterSurvivor.instanceId,
            reqPillOutcome.rolls.first().survivorId,
        )

        // GAME-06: DowSessionViewModel.OnlineReclaimThrottle cooldown, room switch, and failure retry reset
        val throttle = com.example.games.deadofwinter.viewmodel.DowSessionViewModel.OnlineReclaimThrottle(cooldownMs = 3_000L)
        assertTrue("GAME-06: Initial reclaim must acquire", throttle.tryAcquire("ROOM1", 10_000L))
        assertFalse("GAME-06: Repeat within 3s cooldown must be blocked", throttle.tryAcquire("ROOM1", 12_500L))
        assertTrue("GAME-06: Acquire after 3s cooldown must succeed", throttle.tryAcquire("ROOM1", 13_000L))
        assertTrue("GAME-06: Switching rooms must acquire immediately", throttle.tryAcquire("ROOM2", 13_500L))
        throttle.onSubmitFailure("ROOM2")
        assertTrue("GAME-06: Failed submit must reset cooldown for immediate retry", throttle.tryAcquire("ROOM2", 13_600L))

        // Pass 16 GAME-03: DowItemActionSheet must require explicit survivor selection for Raxxon pills
        val pillDef = com.example.games.deadofwinter.data.DowItems.catalog.first { it.id.startsWith("raxxon_pill_") }
        val pillCopy = com.example.games.deadofwinter.ui.components.dowItemUseCopy(
            item = pillDef,
            strings = com.example.games.deadofwinter.ui.DowStrings(isPersian = false),
        )
        assertNotNull("Pass 16 GAME-03: raxxon_pill must have use copy", pillCopy)
        assertTrue("Pass 16 GAME-03: raxxon_pill must require survivor selection", pillCopy!!.needsSurvivor)

        // Pass 16 GAME-04: Bot auto-response to REQUEST_CARD giving a Raxxon pill must propagate exposure roll
        val botPlayer = dowMatch.players[1]
        assertTrue("Test setup requires second player to be a bot", botPlayer.isBot)
        val botPillReqState = dowMatch.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            activePlayerIndex = 0,
            players = dowMatch.players.map { p ->
                if (p.id == botPlayer.id) p.copy(hand = listOf(pillItemId, pillItemId)) else p
            },
        )
        val botReqDeckBefore = botPillReqState.locations[DowBoard.RAXXON]?.itemDeck?.size ?: 0
        val botReqOutcome = DowEngine.applyAction(
            botPillReqState,
            DowAction(
                senderId = dowActive.id,
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = requesterSurvivor.instanceId,
                targetPlayerId = botPlayer.id,
            ),
            random = Random(103L),
        )
        assertTrue("Pass 16 GAME-04: Bot auto-response REQUEST_CARD must succeed: ${botReqOutcome.errorMessage}", botReqOutcome.accepted)
        val botReqDeckAfter = botReqOutcome.state.locations[DowBoard.RAXXON]?.itemDeck?.size ?: 0
        assertEquals("Pass 16 GAME-04: Bot-gifted raxxon_pill must draw 1 card from Raxxon deck", botReqDeckBefore - 1, botReqDeckAfter)
        assertTrue("Pass 16 GAME-04: Bot-gifted raxxon_pill must return exposure roll in outcome", botReqOutcome.rolls.isNotEmpty())
        assertEquals(
            "Pass 16 GAME-04: Bot-gifted raxxon_pill exposure roll must target requester survivor",
            requesterSurvivor.instanceId,
            botReqOutcome.rolls.first().survivorId,
        )

        // Pass 16 GAME-02: Power Grid multi-map active-region contiguity across USA & Germany (2..6P)
        for (pgMap in listOf(
            com.example.games.powergrid.model.PowerGridMap.USA,
            com.example.games.powergrid.model.PowerGridMap.GERMANY,
            com.example.games.powergrid.model.PowerGridMap.FRANCE,
        )) {
            val graph = com.example.games.powergrid.engine.PowerGridMapGraph.forMap(pgMap)
            val adj = mutableMapOf<Int, MutableSet<Int>>()
            graph.edges.forEach { e ->
                val ra = graph.cityById[e.a]?.regionIndex ?: return@forEach
                val rb = graph.cityById[e.b]?.regionIndex ?: return@forEach
                if (ra != rb) {
                    adj.getOrPut(ra) { linkedSetOf() }.add(rb)
                    adj.getOrPut(rb) { linkedSetOf() }.add(ra)
                }
            }
            for (pc in 2..6) {
                val seats = (1..pc).map { idx ->
                    PowerGridSeatConfig(
                        id = "pg_$idx",
                        name = "P$idx",
                        isBot = idx > 1,
                        colorHex = 0xFFE08A3CL + idx,
                    )
                }
                val st = PowerGridEngine.createMatch(
                    matchId = "pg_pass16_${pgMap.name}_$pc",
                    seed = 100L + pc,
                    map = pgMap,
                    seats = seats,
                )
                val active = st.activeRegionIndices
                assertTrue("Pass 16 GAME-02: Active regions must be non-empty on $pgMap ($pc P)", active.isNotEmpty())
                val visited = mutableSetOf<Int>()
                val queue = ArrayDeque<Int>()
                val start = active.first()
                visited.add(start)
                queue.addLast(start)
                while (queue.isNotEmpty()) {
                    val cur = queue.removeFirst()
                    for (nbr in adj[cur].orEmpty()) {
                        if (nbr in active && visited.add(nbr)) queue.addLast(nbr)
                    }
                }
                assertEquals(
                    "Pass 16 GAME-02: Active regions $active must form 1 connected component on $pgMap ($pc P)",
                    active.size,
                    visited.size,
                )
            }
        }

        // Pass 16/17 GAME-02: Direct computeSafeFallbackBotAction test honoring nuclearAuctionDiscount + Fabled auctionDiscount
        val franceMatch = PowerGridEngine.createMatch(
            matchId = "pg_pass16_france_fallback",
            seed = 77L,
            map = com.example.games.powergrid.model.PowerGridMap.FRANCE,
            modules = setOf(com.example.games.powergrid.model.PowerGridModule.FABLED),
            seats = listOf(
                PowerGridSeatConfig("f0", "Alice", isBot = false, colorHex = 0xFFE08A3CL),
                PowerGridSeatConfig("f1", "Bot", isBot = true, colorHex = 0xFF3A7CA5L),
            ),
            fabledCardId = "auction_fever",
        )
        val franceBot = franceMatch.players.first { it.id == "f1" }
        // On France (nuclearAuctionDiscount=1) + FABLED module auction_fever (auctionDiscount=1), P11 (URANIUM, cost 11) has minBid = 9.
        val discountedStateExact = franceMatch.copy(
            round = 1,
            phase = PowerGridPhase.AUCTION,
            turnOrder = listOf(franceBot.id, "f0"),
            phasePlayerIndex = 0,
            auction = null,
            marketCurrent = listOf("P12", "P11"),
            players = franceMatch.players.map { if (it.id == franceBot.id) it.copy(money = 9, plants = emptyList()) else it },
        )
        val fallbackExact = com.example.games.powergrid.viewmodel.PowerGridSessionViewModel.computeSafeFallbackBotAction(
            state = discountedStateExact,
            actor = discountedStateExact.players.first { it.id == franceBot.id },
        )
        assertEquals(
            "Pass 16/17 GAME-02: Fallback must pick discounted nuclear plant P11 at minBid=9 when cash=9",
            PowerGridAction.StartAuction(franceBot.id, "P11"),
            fallbackExact,
        )
        assertTrue(
            "Pass 17 GAME-02: Engine must accept fallback action when FABLED module is enabled",
            PowerGridEngine.applyAction(discountedStateExact, fallbackExact!!).ok,
        )
        val discountedStateShort = discountedStateExact.copy(
            players = discountedStateExact.players.map { if (it.id == franceBot.id) it.copy(money = 8) else it },
        )
        val fallbackShort = com.example.games.powergrid.viewmodel.PowerGridSessionViewModel.computeSafeFallbackBotAction(
            state = discountedStateShort,
            actor = discountedStateShort.players.first { it.id == franceBot.id },
        )
        assertEquals(
            "Pass 16/17 GAME-02: Fallback must return PassAuction when cash (8) < discounted minBid (9)",
            PowerGridAction.PassAuction(franceBot.id),
            fallbackShort,
        )

        // Pass 17 GAME-02: When FABLED module is disabled, a lingering fabledCardId must have zero effect on bids, edges, or payouts
        val p11 = PowerGridPlantCatalog.plantById("P11")!!
        val disabledFabledAuction = discountedStateExact.copy(modules = emptySet(), fabledCardId = "auction_fever")
        assertEquals(
            "Pass 17 GAME-02: Disabled FABLED module must ignore auction_fever (only France -1 nuclear discount applies -> 10)",
            10,
            PowerGridEngine.minBidFor(disabledFabledAuction, p11),
        )
        val disabledFabledEdge = discountedStateExact.copy(modules = emptySet(), fabledCardId = "copper_boom")
        assertEquals(
            "Pass 17 GAME-02: Disabled FABLED module must ignore copper_boom edgeCostDelta",
            0,
            PowerGridNetwork.edgeCostDelta(disabledFabledEdge),
        )
        val enabledFabledEdge = disabledFabledEdge.copy(modules = setOf(com.example.games.powergrid.model.PowerGridModule.FABLED))
        assertNotEquals(
            "Pass 17 GAME-02: Enabled FABLED module must apply copper_boom edgeCostDelta",
            0,
            PowerGridNetwork.edgeCostDelta(enabledFabledEdge),
        )
        val disabledAuctionFever = franceMatch.copy(
            modules = emptySet(),
            fabledCardId = "auction_fever",
            phase = PowerGridPhase.AUCTION,
            turnOrder = listOf("f0", "f1"),
            phasePlayerIndex = 0,
            marketCurrent = listOf("P03", "P04", "P05", "P06"),
            players = franceMatch.players.map { p -> if (p.id == "f0") p.copy(money = 50) else p },
        )
        val disabledBidRes = PowerGridEngine.applyAction(
            disabledAuctionFever,
            PowerGridAction.StartAuction("f0", "P03"),
        )
        assertTrue(disabledBidRes.error ?: "disabled StartAuction failed", disabledBidRes.ok)
        assertEquals(
            "Pass 17 GAME-02: Disabled FABLED module must ignore auction_fever (-1 min bid) and open P03 at 3 Elektro",
            3,
            disabledBidRes.state.auction?.highBid,
        )
        val enabledBidRes = PowerGridEngine.applyAction(
            disabledAuctionFever.copy(modules = setOf(com.example.games.powergrid.model.PowerGridModule.FABLED)),
            PowerGridAction.StartAuction("f0", "P03"),
        )
        assertTrue(enabledBidRes.error ?: "enabled StartAuction failed", enabledBidRes.ok)
        assertEquals(
            "Pass 17 GAME-02: Enabled FABLED module with auction_fever must open P03 at 2 Elektro",
            2,
            enabledBidRes.state.auction?.highBid,
        )
    }

    @Test
    fun pass17Sec01ThreeWayCanonicalMissionCatalogParity() {
        val repoRoot = java.io.File(System.getProperty("user.dir")!!).let { dir ->
            if (java.io.File(dir, "firestore.rules").exists()) dir else dir.parentFile
        }
        val rulesFile = java.io.File(repoRoot, "firestore.rules")
        val testJsFile = java.io.File(repoRoot, "firestore.test.js")
        assertTrue("Expected firestore.rules at ${rulesFile.absolutePath}", rulesFile.exists())
        assertTrue("Expected firestore.test.js at ${testJsFile.absolutePath}", testJsFile.exists())

        // 1. Kotlin canonical catalog
        val kotlinTuples = com.example.core.missions.DailyMissionCatalog.all
            .map { "${it.id}|${it.gameId}|${it.objectiveType.name}|${it.target}|${it.coinReward}" }
            .toSet()
        assertEquals("Expected 35 canonical Kotlin mission templates", 35, kotlinTuples.size)

        // 2. firestore.rules isCanonicalMissionSlotMeta regex
        val rulesText = rulesFile.readText()
        val rulesMatch = Regex(
            """function isCanonicalMissionSlotMeta\(s\)\s*\{[\s\S]*?\.matches\(\s*'\^\(([^']+)\)\$'\s*\)""",
        ).find(rulesText)
        assertNotNull("Could not locate isCanonicalMissionSlotMeta regex in firestore.rules", rulesMatch)
        val rawAlternation = rulesMatch!!.groupValues[1]
        val rulesTuples = rawAlternation
            .replace("""\\|""", "\u0000")
            .split("|")
            .map { it.replace("\u0000", "|").trim() }
            .toSet()

        // 3. firestore.test.js ALL_35_TEMPLATES table (balanced bracket + string/comment aware extractor, SEC-01)
        val testJsText = testJsFile.readText()
        val arrayBody = extractJsArrayLiteralBody(testJsText, "ALL_35_TEMPLATES")
        assertNotNull("Could not locate const ALL_35_TEMPLATES = [...]; block in firestore.test.js", arrayBody)
        val jsEntryRegex = Regex(
            """\{\s*templateId:\s*"([^"]+)",\s*gameId:\s*"([^"]+)",\s*objectiveType:\s*"([^"]+)",\s*target:\s*(\d+),\s*coinReward:\s*(\d+)\s*,?\s*\}""",
            setOf(RegexOption.DOT_MATCHES_ALL),
        )
        val jsTuples = jsEntryRegex.findAll(arrayBody!!)
            .map { m -> "${m.groupValues[1]}|${m.groupValues[2]}|${m.groupValues[3]}|${m.groupValues[4]}|${m.groupValues[5]}" }
            .toSet()

        assertEquals("SEC-01: firestore.rules mission catalog must match Kotlin DailyMissionCatalog 100%", kotlinTuples, rulesTuples)
        assertEquals("SEC-01: firestore.test.js ALL_35_TEMPLATES must match Kotlin DailyMissionCatalog 100%", kotlinTuples, jsTuples)

        // SEC-01 lexer self-test: ignore commented-out fake declaration and regex literals containing ']'
        val syntheticJs = """
            // const ALL_35_TEMPLATES = [{ fake: 1 }];
            /* const ALL_35_TEMPLATES = [{ fake: 2 }]; */
            const decoys = "const ALL_35_TEMPLATES = [fake];";
            const ALL_35_TEMPLATES = [
                { re: /foo]bar/, label: "ok]" },
            ];
        """.trimIndent()
        val extracted = extractJsArrayLiteralBody(syntheticJs, "ALL_35_TEMPLATES")
        assertNotNull("SEC-01: Lexer must skip comments/strings before matching declaration", extracted)
        assertTrue("SEC-01: Lexer must skip ']' inside JS regex literals and strings", extracted!!.contains("""label: "ok]""""))
        assertFalse("SEC-01: Lexer must not match commented-out declarations", extracted.contains("fake"))
    }

    private fun extractJsArrayLiteralBody(source: String, declarationName: String): String? {
        val declRegex = Regex("""const\s+$declarationName\s*=\s*\[""")
        val regexLeadKeywords = setOf(
            "return", "case", "throw", "in", "of", "typeof", "void", "delete", "new", "else", "do", "yield", "await",
        )
        var i = 0
        var prevNonWsChar: Char? = null
        var prevWord = ""
        var openBracket = -1

        fun canStartRegex(): Boolean {
            if (prevWord in regexLeadKeywords) return true
            val p = prevNonWsChar ?: return true
            return p in "([{:;,=!?&|^~+-*%<>"
        }

        fun skipRegexLiteral(startIndex: Int): Int {
            var j = startIndex + 1
            var inCharClass = false
            while (j < source.length) {
                val ch = source[j]
                if (ch == '\\') {
                    j += 2
                    continue
                }
                if (ch == '[') {
                    inCharClass = true
                } else if (ch == ']') {
                    inCharClass = false
                } else if (ch == '/' && !inCharClass) {
                    j++
                    while (j < source.length && source[j].isLetter()) j++
                    return j
                } else if (ch == '\n') {
                    return startIndex + 1
                }
                j++
            }
            return j
        }

        fun skipStringLiteral(startIndex: Int, quoteChar: Char): Int {
            var j = startIndex + 1
            while (j < source.length) {
                val ch = source[j]
                if (ch == '\\') {
                    j += 2
                    continue
                }
                if (ch == quoteChar) {
                    return j + 1
                }
                j++
            }
            return j
        }

        // Phase 1: locate `const <declarationName> = [` outside comments, strings, and regex literals.
        while (i < source.length) {
            val c = source[i]
            val next = source.getOrNull(i + 1)
            if (c == '/' && next == '/') {
                i += 2
                while (i < source.length && source[i] != '\n') i++
                continue
            }
            if (c == '/' && next == '*') {
                i += 2
                while (i + 1 < source.length && !(source[i] == '*' && source[i + 1] == '/')) i++
                i += 2
                continue
            }
            if (c == '\'' || c == '"' || c == '`') {
                i = skipStringLiteral(i, c)
                prevNonWsChar = c
                prevWord = ""
                continue
            }
            if (c == '/' && canStartRegex()) {
                i = skipRegexLiteral(i)
                prevNonWsChar = '/'
                prevWord = ""
                continue
            }
            if (c == 'c' && (i == 0 || !source[i - 1].isLetterOrDigit() && source[i - 1] != '_' && source[i - 1] != '$')) {
                val match = declRegex.matchAt(source, i)
                if (match != null) {
                    openBracket = match.range.last
                    break
                }
            }
            if (c.isLetterOrDigit() || c == '_' || c == '$') {
                val start = i
                while (i < source.length && (source[i].isLetterOrDigit() || source[i] == '_' || source[i] == '$')) i++
                prevWord = source.substring(start, i)
                prevNonWsChar = source[i - 1]
                continue
            }
            if (!c.isWhitespace()) {
                prevNonWsChar = c
                prevWord = ""
            }
            i++
        }
        if (openBracket < 0) return null

        // Phase 2: scan balanced `[` .. `]` while skipping comments, strings, and regex literals.
        var depth = 0
        i = openBracket
        prevNonWsChar = null
        prevWord = ""
        while (i < source.length) {
            val c = source[i]
            val next = source.getOrNull(i + 1)
            if (c == '/' && next == '/') {
                i += 2
                while (i < source.length && source[i] != '\n') i++
                continue
            }
            if (c == '/' && next == '*') {
                i += 2
                while (i + 1 < source.length && !(source[i] == '*' && source[i + 1] == '/')) i++
                i += 2
                continue
            }
            if (c == '\'' || c == '"' || c == '`') {
                i = skipStringLiteral(i, c)
                prevNonWsChar = c
                prevWord = ""
                continue
            }
            if (c == '/' && canStartRegex()) {
                i = skipRegexLiteral(i)
                prevNonWsChar = '/'
                prevWord = ""
                continue
            }
            when (c) {
                '[' -> {
                    depth++
                    prevNonWsChar = '['
                    prevWord = ""
                    i++
                }
                ']' -> {
                    depth--
                    if (depth == 0) {
                        return source.substring(openBracket + 1, i)
                    }
                    prevNonWsChar = ']'
                    prevWord = ""
                    i++
                }
                else -> {
                    if (c.isLetterOrDigit() || c == '_' || c == '$') {
                        val start = i
                        while (i < source.length && (source[i].isLetterOrDigit() || source[i] == '_' || source[i] == '$')) i++
                        prevWord = source.substring(start, i)
                        prevNonWsChar = source[i - 1]
                    } else {
                        if (!c.isWhitespace()) {
                            prevNonWsChar = c
                            prevWord = ""
                        }
                        i++
                    }
                }
            }
        }
        return null
    }

    @Test
    fun pass17Game04And05DowAntidoteTargetingAndRaxxonCopy() {
        val antidote = DowItems.catalog.first { it.playEffect == DowPlayEffect.REMOVE_DESPAIR }
        val medicine = DowItems.catalog.first { it.playEffect == DowPlayEffect.HEAL_WOUND && it.effectValue == 1 }
        val serum = DowItems.catalog.first { it.id.startsWith("serum_") && it.playEffect == DowPlayEffect.HEAL_WOUND }
        val raxxonLog = DowItems.catalog.first { it.id.startsWith("raxxon_log_") }

        val stringsEn = com.example.games.deadofwinter.ui.DowStrings(isPersian = false)
        val stringsFa = com.example.games.deadofwinter.ui.DowStrings(isPersian = true)

        // GAME-04 / GAME-06 UI metadata: REMOVE_DESPAIR & HEAL_WOUND require explicit survivor selection and align card text
        val antidoteCopyEn = com.example.games.deadofwinter.ui.components.dowItemUseCopy(antidote, stringsEn)
        assertNotNull(antidoteCopyEn)
        assertTrue("GAME-04: REMOVE_DESPAIR must require survivor selection", antidoteCopyEn!!.needsSurvivor)
        assertTrue(antidoteCopyEn.explanation.contains("despair", ignoreCase = true))
        assertTrue("GAME-06: Antidote description must align with any of your survivors", antidote.text.contains("one of your survivors", ignoreCase = true))
        assertTrue("GAME-06: Medicine description must align with any of your survivors", medicine.text.contains("one of your survivors", ignoreCase = true))

        // GAME-02 (Pass 19): Every HEAL_WOUND / REMOVE_DESPAIR catalog item (including Trauma Field Pack) aligns EN/FA copy and frostbite-aware use-sheet titles
        val allAfflictionItems = DowItems.catalog.filter {
            it.playEffect == DowPlayEffect.HEAL_WOUND || it.playEffect == DowPlayEffect.REMOVE_DESPAIR
        }
        assertTrue("Expected at least 5 affliction-healing item copies in catalog", allAfflictionItems.size >= 5)
        for (item in allAfflictionItems) {
            assertTrue("GAME-02: ${item.id} EN text must target one of your survivors", item.text.contains("one of your survivors", ignoreCase = true))
            assertFalse("GAME-02: ${item.id} EN text must not claim 'at your location'", item.text.contains("at your location", ignoreCase = true))
            assertTrue("GAME-02: ${item.id} FA text must target یکی از بازمانده‌های خود", item.textFa.contains("یکی از بازمانده‌های خود"))
            if (item.playEffect == DowPlayEffect.HEAL_WOUND) {
                val enCopy = com.example.games.deadofwinter.ui.components.dowItemUseCopy(item, stringsEn)!!
                val faCopy = com.example.games.deadofwinter.ui.components.dowItemUseCopy(item, stringsFa)!!
                assertTrue("GAME-02: ${item.id} EN sheet title must mention frostbite", enCopy.title.contains("frostbite", ignoreCase = true))
                assertTrue("GAME-02: ${item.id} FA sheet title must mention سرمازدگی", faCopy.title.contains("سرمازدگی"))
            }
        }

        // GAME-03 UI metadata: Raxxon Serum (effectValue = 2) communicates up to 2 wounds/frostbite
        assertEquals(2, serum.effectValue)
        val serumCopyEn = com.example.games.deadofwinter.ui.components.dowItemUseCopy(serum, stringsEn)
        val serumCopyFa = com.example.games.deadofwinter.ui.components.dowItemUseCopy(serum, stringsFa)
        assertNotNull(serumCopyEn)
        assertNotNull(serumCopyFa)
        assertTrue("GAME-03: Serum EN copy must mention 2 wounds/frostbite", serumCopyEn!!.explanation.contains("2"))
        assertTrue("GAME-03: Serum FA copy must mention 2 wounds/frostbite", serumCopyFa!!.explanation.contains("۲"))

        // GAME-05 / GAME-06 UI copy: raxxon_log explicitly states it draws from the Raxxon deck in EN and unified FA spelling (راکسون)
        val raxxonCopyEn = com.example.games.deadofwinter.ui.components.dowItemUseCopy(raxxonLog, stringsEn)
        val raxxonCopyFa = com.example.games.deadofwinter.ui.components.dowItemUseCopy(raxxonLog, stringsFa)
        assertNotNull(raxxonCopyEn)
        assertNotNull(raxxonCopyFa)
        assertTrue("GAME-05: EN copy must mention Raxxon deck", raxxonCopyEn!!.explanation.contains("Raxxon", ignoreCase = true))
        assertTrue("GAME-06: FA copy must use canonical راکسون spelling", raxxonCopyFa!!.explanation.contains("راکسون"))

        // GAME-03 / GAME-04 Engine: pre-validation rejects all-healthy play without wasting card; explicit targeting & Serum multi-heal work
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 707L, crossroadsEnabled = false),
            sessionId = "dow_pass17_game04",
        )
        val p1 = base.players.first()
        val extraHealthy = p1.survivors.drop(2).map { it.copy(despair = 0, wounds = 0, frostbite = 0, isDead = false) }
        val allHealthyState = base.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            activePlayerIndex = 0,
            colony = base.colony.copy(waste = emptyList()),
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = p.survivors.map { it.copy(despair = 0, wounds = 0, frostbite = 0, isDead = false) },
                        hand = listOf(antidote.id, medicine.id),
                    )
                } else {
                    p
                }
            },
        )
        val wastedAntidote = DowEngine.applyAction(
            allHealthyState,
            DowAction(senderId = p1.id, actionType = DowActionTypes.PLAY_ITEM, itemId = antidote.id),
            Random(9L),
        )
        assertFalse("GAME-04: Antidote must be rejected when no survivor has despair", wastedAntidote.accepted)
        assertTrue("GAME-04: Rejected Antidote must remain in hand", antidote.id in wastedAntidote.state.players.first().hand)
        assertEquals("GAME-04: Rejected Antidote must not add waste", 0, wastedAntidote.state.colony.waste.size)

        val wastedMedicine = DowEngine.applyAction(
            allHealthyState,
            DowAction(senderId = p1.id, actionType = DowActionTypes.PLAY_ITEM, itemId = medicine.id),
            Random(10L),
        )
        assertFalse("GAME-04: Medicine must be rejected when no survivor has wounds/frostbite", wastedMedicine.accepted)
        assertTrue("GAME-04: Rejected Medicine must remain in hand", medicine.id in wastedMedicine.state.players.first().hand)
        assertEquals("GAME-04: Rejected Medicine must not add waste", 0, wastedMedicine.state.colony.waste.size)

        // Setup 3 living survivors: s0 healthy, s1 afflicted (1 despair, 1 wound), s2 afflicted (2 despair, 1 frostbite + 1 wound)
        val s0 = p1.survivors[0].copy(despair = 0, wounds = 0, frostbite = 0, isDead = false)
        val s1 = p1.survivors[1].copy(despair = 1, wounds = 1, frostbite = 0, isDead = false)
        val s2 = (extraHealthy.firstOrNull() ?: s1.copy(instanceId = "surv_extra_s2"))
            .copy(despair = 2, wounds = 1, frostbite = 1, isDead = false)
        val setupState = base.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            activePlayerIndex = 0,
            players = base.players.map { p ->
                if (p.id == p1.id) {
                    p.copy(
                        survivors = listOf(s0, s1, s2) + extraHealthy.drop(1),
                        hand = listOf(antidote.id, antidote.id, medicine.id, serum.id),
                    )
                } else {
                    p
                }
            },
        )

        // 1. Explicit afflicted targetSurvivorId (s2) removes despair from s2 and leaves s1 untouched
        val explicitAntidote = DowEngine.applyAction(
            setupState,
            DowAction(senderId = p1.id, actionType = DowActionTypes.PLAY_ITEM, itemId = antidote.id, targetSurvivorId = s2.instanceId),
            Random(11L),
        )
        assertTrue(explicitAntidote.errorMessage, explicitAntidote.accepted)
        assertEquals(1, explicitAntidote.state.players.first().survivors.first { it.instanceId == s1.instanceId }.despair)
        assertEquals(1, explicitAntidote.state.players.first().survivors.first { it.instanceId == s2.instanceId }.despair)

        // 2. Passing unaffected s0 as targetSurvivorId falls back past s0 to first afflicted living survivor (s1)
        val fallbackAntidote = DowEngine.applyAction(
            explicitAntidote.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.PLAY_ITEM, itemId = antidote.id, targetSurvivorId = s0.instanceId),
            Random(12L),
        )
        assertTrue(fallbackAntidote.errorMessage, fallbackAntidote.accepted)
        assertEquals(0, fallbackAntidote.state.players.first().survivors.first { it.instanceId == s1.instanceId }.despair)

        // 3. Raxxon Serum (effectValue = 2) explicitly targeting s2 heals BOTH frostbite (1) and wound (1) in one play
        val woundsBefore = fallbackAntidote.state.players.first().stats.woundsHealed
        val serumOutcome = DowEngine.applyAction(
            fallbackAntidote.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.PLAY_ITEM, itemId = serum.id, targetSurvivorId = s2.instanceId),
            Random(13L),
        )
        assertTrue(serumOutcome.errorMessage, serumOutcome.accepted)
        val s2AfterSerum = serumOutcome.state.players.first().survivors.first { it.instanceId == s2.instanceId }
        assertEquals("GAME-03: Serum must clear frostbite first", 0, s2AfterSerum.frostbite)
        assertEquals("GAME-03: Serum (value=2) must also clear wound", 0, s2AfterSerum.wounds)
        assertEquals("GAME-03: woundsHealed must increment by exact healed count (2)", woundsBefore + 2, serumOutcome.state.players.first().stats.woundsHealed)

        // 4. Medicine fallback past healthy s0 heals remaining wounded s1
        val medicineOutcome = DowEngine.applyAction(
            serumOutcome.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.PLAY_ITEM, itemId = medicine.id, targetSurvivorId = s0.instanceId),
            Random(14L),
        )
        assertTrue(medicineOutcome.errorMessage, medicineOutcome.accepted)
        assertEquals(0, medicineOutcome.state.players.first().survivors.first { it.instanceId == s1.instanceId }.wounds)
    }

    @Test
    fun pass17Game03PowerGridStep3LogsDisconnectedNetworkAndDiscardGuard() {
        val seats = listOf(
            PowerGridSeatConfig(id = "p0", name = "Alice", avatarId = 0, colorHex = 0xFFE53935, isBot = false),
            PowerGridSeatConfig(id = "p1", name = "Bob", avatarId = 1, colorHex = 0xFF1E88E5, isBot = true),
        )
        val base = PowerGridEngine.createMatch("pg_pass17_game03", seed = 515L, map = PowerGridMap.GERMANY, seats = seats)

        // 1. Step 3 triggered via BuildCity emits a bilingual STEP log entry
        val germanyGraph = PowerGridMapGraph.forMap(PowerGridMap.GERMANY)
        val activeCities = germanyGraph.cities
            .filter { it.regionIndex in base.activeRegionIndices }
            .map { it.id }
        val step2BuildState = base.copy(
            step = 2,
            phase = PowerGridPhase.BUILD_NETWORK,
            // BUILD_NETWORK runs in reverse turn order, so phasePlayerIndex = 0 selects turnOrder.last() ("p0").
            turnOrder = listOf("p1", "p0"),
            phasePlayerIndex = 0,
            marketCurrent = listOf("P03", "P04", "P05", "P06"),
            marketFuture = listOf("P19", "P20", "P21", "P22"),
            plantDeck = listOf(PowerGridPlant.STEP3_CARD_ID),
            players = base.players.map { p ->
                if (p.id == "p0") p.copy(money = 200, cities = activeCities.take(6).toSet()) else p
            },
        )
        val cityToTrigger = activeCities[6]
        val buildOutcome = PowerGridEngine.applyAction(step2BuildState, PowerGridAction.BuildCity("p0", cityToTrigger))
        assertTrue(buildOutcome.error ?: "buildCity failed", buildOutcome.ok)
        assertEquals(3, buildOutcome.state.step)
        assertTrue(
            "GAME-01/03: BuildCity Step 3 transition must append bilingual STEP log entry (EN + FA)",
            buildOutcome.state.log.any {
                it.tone == com.example.games.powergrid.model.PowerGridLogTone.STEP &&
                    it.messageEn.contains("Step 3", ignoreCase = true) &&
                    it.messageFa.contains("مرحله ۳")
            },
        )

        // 2. Step 3 triggered via Bureaucracy deck draw emits a bilingual STEP log entry
        val bureaucracyStep3State = base.copy(
            step = 2,
            phase = PowerGridPhase.BUREAUCRACY,
            turnOrder = listOf("p0", "p1"),
            phasePlayerIndex = 1,
            marketCurrent = listOf("P03", "P04", "P05", "P06"),
            marketFuture = listOf("P07", "P08", "P09", "P10"),
            plantDeck = listOf(PowerGridPlant.STEP3_CARD_ID),
            players = base.players.map { p ->
                if (p.id == "p0") p else p.copy(cities = emptySet(), plants = emptyList())
            },
        )
        val bureauOutcome = PowerGridEngine.applyAction(bureaucracyStep3State, PowerGridAction.ResolveBureaucracy("p1"))
        assertTrue(bureauOutcome.error ?: "bureaucracy Step 3 failed", bureauOutcome.ok)
        assertEquals(3, bureauOutcome.state.step)
        assertTrue(
            "GAME-01/03: Bureaucracy Step 3 draw must append bilingual STEP log entry (EN + FA)",
            bureauOutcome.state.log.any {
                it.tone == com.example.games.powergrid.model.PowerGridLogTone.STEP &&
                    it.messageEn.contains("Step 3", ignoreCase = true) &&
                    it.messageFa.contains("مرحله ۳")
            },
        )

        // 3a. Disconnected active-region fallback & network isolation:
        // On Japan (two disconnected island networks: 0={0,1,2} 12 cities, 1={3,4} 8 cities),
        // 2P region selection bridges components to meet the 17-city end-game minimum, while cross-network building requires startNewNetwork=true.
        val japanMatch = PowerGridEngine.createMatch("pg_pass18_japan", seed = 77L, map = PowerGridMap.JAPAN, seats = seats)
        val japanGraph = PowerGridMapGraph.forMap(PowerGridMap.JAPAN)
        val japanActiveCities = japanGraph.cities.filter { it.regionIndex in japanMatch.activeRegionIndices }
        assertTrue("GAME-01: Japan 2P must bridge disconnected components to reach >= 17 cities", japanActiveCities.size >= 17)
        val net0City = japanGraph.cities.first { it.networkId == 0 && it.regionIndex in japanMatch.activeRegionIndices }
        val net1City = japanGraph.cities.first { it.networkId == 1 && it.regionIndex in japanMatch.activeRegionIndices }
        val japanBuildState = japanMatch.copy(
            phase = PowerGridPhase.BUILD_NETWORK,
            turnOrder = listOf("p1", "p0"),
            phasePlayerIndex = 0,
            players = japanMatch.players.map { p -> if (p.id == "p0") p.copy(money = 100, cities = setOf(net0City.id)) else p },
        )
        val crossNetWithoutFlag = PowerGridEngine.applyAction(japanBuildState, PowerGridAction.BuildCity("p0", net1City.id, startNewNetwork = false))
        assertFalse("GAME-01: Cross-network build without startNewNetwork must be rejected", crossNetWithoutFlag.ok)
        val crossNetWithFlag = PowerGridEngine.applyAction(japanBuildState, PowerGridAction.BuildCity("p0", net1City.id, startNewNetwork = true))
        assertTrue(crossNetWithFlag.error ?: "Japan startNewNetwork failed", crossNetWithFlag.ok)
        assertEquals("GAME-01: Second network must charge 15 base + 10 slot = 25 Elektro", 75, crossNetWithFlag.state.playerById("p0")!!.money)

        // 3b. Disconnected active-region route rejection on single-network map (North=0 + South=5 with middle regions inactive)
        val northCity = germanyGraph.cities.first { it.regionIndex == 0 }
        val southCity = germanyGraph.cities.first { it.regionIndex == 5 }
        val splitGermanyState = step2BuildState.copy(
            activeRegionIndices = setOf(0, 5),
            players = step2BuildState.players.map { p -> if (p.id == "p0") p.copy(cities = setOf(northCity.id)) else p },
        )
        val splitBuild = PowerGridEngine.applyAction(splitGermanyState, PowerGridAction.BuildCity("p0", southCity.id))
        assertFalse("GAME-01: Building across disconnected active regions must be rejected", splitBuild.ok)
        val inactiveCity = germanyGraph.cities.first { it.regionIndex !in base.activeRegionIndices }
        val invalidBuild = PowerGridEngine.applyAction(step2BuildState, PowerGridAction.BuildCity("p0", inactiveCity.id))
        assertFalse("GAME-01/03: Building in inactive region must be rejected", invalidBuild.ok)

        // 4. Pending discard guard blocks StartAuction AND rejects insufficient discards when remaining.size > maxAllowed (e.g., 6 -> 5 in 2P where max is 4)
        val sixPlants = listOf("P03", "P04", "P05", "P06", "P07", "P08").map { PowerGridOwnedPlant(plantId = it) }
        val sixPlantDiscardState = base.copy(
            phase = PowerGridPhase.AUCTION,
            turnOrder = listOf("p0", "p1"),
            phasePlayerIndex = 0,
            auction = null,
            pendingDiscardPlayerId = "p0",
            players = base.players.map { p -> if (p.id == "p0") p.copy(plants = sixPlants) else p },
        )
        val insufficientDiscard = PowerGridEngine.applyAction(sixPlantDiscardState, PowerGridAction.DiscardPlant("p0", "P03"))
        assertFalse("GAME-01: Discard leaving remaining.size (5) > maxAllowed (4) must be rejected", insufficientDiscard.ok)
        assertEquals("p0", insufficientDiscard.state.pendingDiscardPlayerId)

        val fivePlants = listOf("P03", "P04", "P05", "P06", "P07").map { PowerGridOwnedPlant(plantId = it) }
        val pendingDiscardState = sixPlantDiscardState.copy(
            players = base.players.map { p -> if (p.id == "p0") p.copy(plants = fivePlants) else p },
        )
        val blockedAuction = PowerGridEngine.applyAction(
            pendingDiscardState,
            PowerGridAction.StartAuction("p0", pendingDiscardState.marketCurrent.first()),
        )
        assertFalse("GAME-03: StartAuction must be blocked while pendingDiscardPlayerId is active", blockedAuction.ok)
        val discardRes = PowerGridEngine.applyAction(pendingDiscardState, PowerGridAction.DiscardPlant("p0", "P03"))
        assertTrue(discardRes.error ?: "discard failed", discardRes.ok)
        assertNull(discardRes.state.pendingDiscardPlayerId)
        assertEquals(4, discardRes.state.playerById("p0")!!.plants.size)
    }

    @Test
    fun pass19Game06PowerGridBureaucracyFabledReplenishmentGating() {
        val seats = listOf(
            PowerGridSeatConfig(id = "f0", name = "Alice", avatarId = 0, colorHex = 0xFFE53935, isBot = false),
            PowerGridSeatConfig(id = "f1", name = "Bob", avatarId = 1, colorHex = 0xFF1E88E5, isBot = false),
        )
        val base = PowerGridEngine.createMatch(
            matchId = "pg_pass19_fabled_refill",
            seed = 616L,
            map = PowerGridMap.GERMANY,
            modules = emptySet(),
            seats = seats,
        )
        // Drain coal slots so replenishment has full headroom (none capped out).
        val drainedSlots = base.resourceSlots + (
            PowerGridResource.COAL to (base.resourceSlots[PowerGridResource.COAL]?.mapValues { 0 } ?: emptyMap())
        )
        val bureaucracyBase = base.copy(
            step = 1,
            phase = PowerGridPhase.BUREAUCRACY,
            turnOrder = listOf("f0", "f1"),
            phasePlayerIndex = 1,
            resourceSlots = drainedSlots,
            players = base.players.map { it.copy(cities = emptySet(), plants = emptyList()) },
        )

        fun totalCoal(state: com.example.games.powergrid.model.PowerGridMatchState): Int =
            state.resourceSlots[PowerGridResource.COAL]?.values?.sum() ?: 0

        val baselineRes = PowerGridEngine.applyAction(
            bureaucracyBase.copy(modules = emptySet(), fabledCardId = null),
            PowerGridAction.ResolveBureaucracy("f1"),
        )
        assertTrue(baselineRes.error ?: "baseline bureaucracy failed", baselineRes.ok)
        val baselineCoal = totalCoal(baselineRes.state)
        assertTrue("Expected positive baseline Coal replenishment", baselineCoal > 0)

        // Stale coal_windfall with FABLED disabled must have zero effect on Coal replenishment
        val staleDisabledRes = PowerGridEngine.applyAction(
            bureaucracyBase.copy(modules = emptySet(), fabledCardId = "coal_windfall"),
            PowerGridAction.ResolveBureaucracy("f1"),
        )
        assertTrue(staleDisabledRes.error ?: "stale disabled bureaucracy failed", staleDisabledRes.ok)
        assertEquals(
            "GAME-06: Stale fabledCardId must NOT alter Bureaucracy replenishment when FABLED is disabled",
            baselineCoal,
            totalCoal(staleDisabledRes.state),
        )

        // Enabled FABLED with coal_windfall (+1 coal per round) adds exactly 1 extra Coal unit
        val enabledRes = PowerGridEngine.applyAction(
            bureaucracyBase.copy(
                modules = setOf(com.example.games.powergrid.model.PowerGridModule.FABLED),
                fabledCardId = "coal_windfall",
            ),
            PowerGridAction.ResolveBureaucracy("f1"),
        )
        assertTrue(enabledRes.error ?: "enabled bureaucracy failed", enabledRes.ok)
        assertEquals(
            "GAME-06: Enabled FABLED coal_windfall must add +1 Coal during Bureaucracy replenishment",
            baselineCoal + 1,
            totalCoal(enabledRes.state),
        )
    }

    @Test
    fun pass20Game02DowCrossroadsRemoveDespairStrictLocationMatch() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 909L, crossroadsEnabled = true),
            sessionId = "dow_pass20_game02",
        )
        val p1 = base.players.first()
        val sColony = p1.survivors[0].copy(locationId = DowBoard.COLONY_ID, despair = 1, wounds = 0, frostbite = 0, isDead = false)
        val sGrocery = p1.survivors[1].copy(locationId = DowBoard.GROCERY, despair = 1, wounds = 0, frostbite = 0, isDead = false)

        // 1. welcome_home ("at the colony"): when only Grocery survivor has despair, strict location match applies NO removal
        val welcomeNoColonyDespair = base.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activePlayerIndex = 0,
            activeCrossroads = com.example.games.deadofwinter.model.DowActiveCrossroads(
                cardId = "welcome_home",
                playerId = p1.id,
                triggeredByAction = "MOVE",
                triggerLocationId = DowBoard.COLONY_ID,
                triggerSurvivorId = sColony.instanceId,
            ),
            players = base.players.map { p ->
                if (p.id == p1.id) p.copy(survivors = listOf(sColony.copy(despair = 0), sGrocery)) else p
            },
        )
        val welcomeNoMatchRes = DowEngine.applyAction(
            welcomeNoColonyDespair,
            DowAction(senderId = p1.id, actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = 0),
            Random(21L),
        )
        assertTrue(welcomeNoMatchRes.errorMessage, welcomeNoMatchRes.accepted)
        assertEquals(
            "GAME-02: welcome_home must NOT remove despair from a non-Colony survivor when none at Colony has despair",
            1,
            welcomeNoMatchRes.state.players.first().survivors.first { it.instanceId == sGrocery.instanceId }.despair,
        )

        // 2. welcome_home ("at the colony"): when Colony survivor has despair, removes despair from Colony survivor only
        val welcomeColonyMatch = welcomeNoColonyDespair.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) p.copy(survivors = listOf(sColony, sGrocery)) else p
            },
        )
        val welcomeMatchRes = DowEngine.applyAction(
            welcomeColonyMatch,
            DowAction(senderId = p1.id, actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = 0),
            Random(22L),
        )
        assertTrue(welcomeMatchRes.errorMessage, welcomeMatchRes.accepted)
        assertEquals(0, welcomeMatchRes.state.players.first().survivors.first { it.instanceId == sColony.instanceId }.despair)
        assertEquals(1, welcomeMatchRes.state.players.first().survivors.first { it.instanceId == sGrocery.instanceId }.despair)

        // 3. dying_wish ("at your location", option 1): strict match on triggerLocationId (Grocery)
        val dyingWishNoMatch = base.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activePlayerIndex = 0,
            activeCrossroads = com.example.games.deadofwinter.model.DowActiveCrossroads(
                cardId = "dying_wish",
                playerId = p1.id,
                triggeredByAction = "START_TURN",
                triggerLocationId = DowBoard.GROCERY,
                triggerSurvivorId = sGrocery.instanceId,
            ),
            players = base.players.map { p ->
                if (p.id == p1.id) p.copy(survivors = listOf(sColony, sGrocery.copy(despair = 0))) else p
            },
        )
        val dyingNoMatchRes = DowEngine.applyAction(
            dyingWishNoMatch,
            DowAction(senderId = p1.id, actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = 1),
            Random(23L),
        )
        assertTrue(dyingNoMatchRes.errorMessage, dyingNoMatchRes.accepted)
        assertEquals(
            "GAME-02: dying_wish must NOT remove despair from Colony survivor when trigger location is Grocery",
            1,
            dyingNoMatchRes.state.players.first().survivors.first { it.instanceId == sColony.instanceId }.despair,
        )

        val dyingWishMatch = dyingWishNoMatch.copy(
            players = base.players.map { p ->
                if (p.id == p1.id) p.copy(survivors = listOf(sColony, sGrocery)) else p
            },
        )
        val dyingMatchRes = DowEngine.applyAction(
            dyingWishMatch,
            DowAction(senderId = p1.id, actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = 1),
            Random(24L),
        )
        assertTrue(dyingMatchRes.errorMessage, dyingMatchRes.accepted)
        assertEquals(1, dyingMatchRes.state.players.first().survivors.first { it.instanceId == sColony.instanceId }.despair)
        assertEquals(0, dyingMatchRes.state.players.first().survivors.first { it.instanceId == sGrocery.instanceId }.despair)

        // 4. intervention (unscoped "Remove 1 despair", option 0): still removes despair from any location
        val interventionState = base.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activePlayerIndex = 0,
            activeCrossroads = com.example.games.deadofwinter.model.DowActiveCrossroads(
                cardId = "intervention",
                playerId = p1.id,
                triggeredByAction = "START_TURN",
                triggerLocationId = DowBoard.COLONY_ID,
                triggerSurvivorId = sColony.instanceId,
            ),
            players = base.players.map { p ->
                if (p.id == p1.id) p.copy(survivors = listOf(sColony.copy(despair = 0), sGrocery)) else p
            },
        )
        val interventionRes = DowEngine.applyAction(
            interventionState,
            DowAction(senderId = p1.id, actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = 0),
            Random(25L),
        )
        assertTrue(interventionRes.errorMessage, interventionRes.accepted)
        assertEquals(0, interventionRes.state.players.first().survivors.first { it.instanceId == sGrocery.instanceId }.despair)
    }

    @Test
    fun pass20Game03PowerGridAuctionExitEmitsStep3Log() {
        val seats = listOf(
            PowerGridSeatConfig(id = "a0", name = "Alice", avatarId = 0, colorHex = 0xFFE53935, isBot = false),
            PowerGridSeatConfig(id = "a1", name = "Bob", avatarId = 1, colorHex = 0xFF1E88E5, isBot = false),
        )
        val base = PowerGridEngine.createMatch("pg_pass20_auction_step3", seed = 777L, map = PowerGridMap.GERMANY, seats = seats)
        // Auction closes on the last player's pass with pendingStep3 already armed from earlier in the auction.
        val auctionClosingState = base.copy(
            round = 2,
            step = 2,
            pendingStep3 = true,
            phase = PowerGridPhase.AUCTION,
            turnOrder = listOf("a0", "a1"),
            phasePlayerIndex = 1,
            auction = null,
            auctionPassed = setOf("a0"),
            auctionBought = emptySet(),
            marketCurrent = listOf("P03", "P04", "P05", "P06"),
            marketFuture = listOf("P07", "P08", "P09", "P10"),
        )
        val res = PowerGridEngine.applyAction(auctionClosingState, PowerGridAction.PassAuction("a1"))
        assertTrue(res.error ?: "PassAuction failed", res.ok)
        assertEquals(PowerGridPhase.BUY_RESOURCES, res.state.phase)
        assertEquals(3, res.state.step)
        assertFalse(res.state.pendingStep3)
        assertTrue(
            "GAME-03: Step 3 transition on finishAuctionPhase must emit bilingual STEP log entry (EN + FA)",
            res.state.log.any {
                it.tone == com.example.games.powergrid.model.PowerGridLogTone.STEP &&
                    it.messageEn.contains("Step 3", ignoreCase = true) &&
                    it.messageFa.contains("مرحله ۳")
            },
        )
    }
}


