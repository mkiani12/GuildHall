package com.example

import com.example.core.multiplayer.firebase.redactFirestorePathPii
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.engine.CatanSeatSpec
import com.example.games.catan.model.CatanAction
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanResource
import com.example.games.hearts.engine.HeartsDisconnectSupport
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsSeatDraft
import kotlin.random.Random
import com.example.games.monopoly.engine.MonopolyDisconnectSupport
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.engine.MonopolySeatSpec
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyDebtState
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.model.MonopolyPropertyState
import com.example.games.monopoly.model.MonopolyToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Unit tests verifying real bugs identified in REVIEW_REPORT:
 * - GAME-08: Monopoly hotel downgrade proportional refund during bank house shortage.
 * - GAME-09: Monopoly out-of-turn bankruptcy guard & preserving unrelated pendingDebt.
 * - GAME-13: Bounded diceRollHistory in Catan.
 * - GAME-04: MonopolyDisconnectSupport.markReconnected increments revision on reclaim.
 * - NEW-04: HeartsEngine.setSeatDisconnected skips no-op revision churn on connected heartbeats.
 */
class VerifiedReviewFixesTest {

    @Test
    fun monopolyHotelSellRefundsAllLostBuildingLevelsWhenBankShortOnHouses() {
        val base = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Alice", 0, false, MonopolyToken.forSeat(0)),
                MonopolySeatSpec("p2", "Bob", 1, false, MonopolyToken.forSeat(1)),
            ),
            matchId = "mono_hotel_shortage",
            seed = 7L,
        )
        // Brown group is spaces 1 & 3 (houseCost = $50 -> half = $25 per level)
        val houseCost = MonopolyBoardData.space(1).houseCost
        val state = base.copy(
            phase = MonopolyPhase.MANAGE_TURN.name,
            bankHousesRemaining = 2,
            bankHotelsRemaining = 10,
            properties = base.properties + mapOf(
                1 to MonopolyPropertyState(spaceIndex = 1, ownerId = "p1", buildingLevel = 5),
                3 to MonopolyPropertyState(spaceIndex = 3, ownerId = "p1", buildingLevel = 5),
            ),
        )
        val cashBefore = state.playerById("p1")!!.cash
        val after = MonopolyEngine.sellHouse(state, "p1", 1)

        // Bank only had 2 houses, so building dropped from 5 -> 2 (3 levels sold, not 1)
        assertEquals(2, after.properties[1]?.buildingLevel)
        assertEquals(0, after.bankHousesRemaining)
        assertEquals(11, after.bankHotelsRemaining)
        assertEquals(cashBefore + 3 * (houseCost / 2), after.playerById("p1")!!.cash)
    }

    @Test
    fun monopolyDeclareBankruptcyRejectsOutOfTurnPlayerAndPreservesOtherDebt() {
        val base = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Alice", 0, false, MonopolyToken.forSeat(0)),
                MonopolySeatSpec("p2", "Bob", 1, false, MonopolyToken.forSeat(1)),
                MonopolySeatSpec("p3", "Cara", 2, false, MonopolyToken.forSeat(2)),
            ),
            matchId = "mono_bankrupt_guard",
            seed = 9L,
        )
        val debt = MonopolyDebtState(
            debtorId = "p1",
            creditorId = "p2",
            amount = 500,
            reasonEn = "Rent",
            reasonFa = "اجاره",
            returnPhase = MonopolyPhase.MANAGE_TURN.name,
        )
        val state = base.copy(
            activePlayerIndex = 0,
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            players = base.players.map { if (it.id == "p1") it.copy(cash = 100) else it },
            pendingDebt = debt,
        )

        // Non-active player p3 cannot declare bankruptcy out of turn or wipe p1's debt
        val blocked = MonopolyEngine.declareBankruptcy(state, "p3")
        assertEquals(state, blocked)
        assertNotNull(blocked.pendingDebt)
        assertFalse(blocked.playerById("p3")!!.bankrupt)

        // Actual debtor p1 CAN declare bankruptcy and clears their own debt
        val resolved = MonopolyEngine.declareBankruptcy(state, "p1")
        assertTrue(resolved.playerById("p1")!!.bankrupt)
        assertEquals(null, resolved.pendingDebt)
    }

    @Test
    fun monopolyDisconnectSupportIncrementsRevisionWhenReclaimingSeat() {
        val base = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Alice", 0, false, MonopolyToken.forSeat(0)),
                MonopolySeatSpec("p2", "Bob", 1, false, MonopolyToken.forSeat(1)),
            ),
            matchId = "mono_reclaim",
            seed = 11L,
        )
        val takenOver = base.copy(
            players = base.players.map { if (it.id == "p2") it.copy(disconnectedBotTakeover = true) else it },
            revision = 4,
        )
        val (restored, _) = MonopolyDisconnectSupport.markReconnected(takenOver, emptyMap(), "p2")
        assertFalse(restored.playerById("p2")!!.disconnectedBotTakeover)
        assertEquals(5, restored.revision)
    }

    @Test
    fun heartsDisconnectSupportSkipsNoOpRevisionChurnAndReclaimsOnce() {
        val base = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                seats = listOf(
                    HeartsSeatDraft("p1", "Alice", isBot = false),
                    HeartsSeatDraft("p2", "Bob", isBot = false),
                    HeartsSeatDraft("p3", "Cara", isBot = true),
                    HeartsSeatDraft("p4", "Dan", isBot = true),
                ),
            ),
            sessionId = "hearts_reclaim_noop",
            random = Random(17L),
        ).copy(revision = 10)

        // Repeated heartbeats for an already-connected human seat must NOT bump revision
        val (stillConnected, _) = HeartsDisconnectSupport.markReconnected(base, emptyMap(), "p2")
        assertEquals(10, stillConnected.revision)
        assertFalse(stillConnected.players.first { it.id == "p2" }.disconnectedBotTakeover)

        // Bots cannot be toggled into disconnectedBotTakeover
        val (botUntouched, _) = HeartsDisconnectSupport.markReconnected(base, emptyMap(), "p3")
        assertEquals(10, botUntouched.revision)

        // Reclaiming an actually taken-over human seat bumps revision exactly once
        val takenOver = base.copy(
            players = base.players.map { if (it.id == "p2") it.copy(disconnectedBotTakeover = true) else it },
        )
        val (reclaimed, _) = HeartsDisconnectSupport.markReconnected(takenOver, emptyMap(), "p2")
        assertEquals(11, reclaimed.revision)
        assertFalse(reclaimed.players.first { it.id == "p2" }.disconnectedBotTakeover)
    }

    @Test
    fun catanDiceRollHistoryStaysBoundedAt120Rolls() {
        val base = CatanEngine.createMatch(
            seats = listOf(
                CatanSeatSpec("p1", "Alice", 0, 0, false),
                CatanSeatSpec("p2", "Bob", 1, 1, false),
                CatanSeatSpec("p3", "Cara", 2, 2, false),
            ),
            matchId = "catan_history_cap",
            seed = 42L,
        )
        val prefilled = base.copy(
            phase = CatanPhase.PRE_ROLL,
            diceRollHistory = List(120) { 6 },
        )
        val rolled = CatanEngine.applyAction(
            prefilled,
            CatanAction.RollDice(actorId = prefilled.activePlayer.id, forcedDieA = 4, forcedDieB = 4),
        ).getOrThrow()
        assertEquals(120, rolled.diceRollHistory.size)
        assertEquals(8, rolled.diceRollHistory.last())
    }

    @Test
    fun catanGoldHarvestRejectsOverdraftingDepletedResourceInsteadOfUnderGranting() {
        val base = CatanEngine.createMatch(
            seats = listOf(
                CatanSeatSpec("p1", "Alice", 0, 0, false),
                CatanSeatSpec("p2", "Bob", 1, 1, false),
                CatanSeatSpec("p3", "Cara", 2, 2, false),
            ),
            matchId = "catan_gold_shortage",
            seed = 99L,
        )
        // Drain Ore so only 1 Ore remains in the 19-card bank (p2 holds 18 Ore)
        val players = base.players.map { p ->
            if (p.id == "p2") p.copy(resources = p.resources + (CatanResource.ORE to 18)) else p
        }
        val state = base.copy(
            players = players,
            phase = CatanPhase.GOLD_HARVEST_CHOICE,
            pendingGoldPicks = mapOf("p1" to 2),
        )

        // Requesting 2 Ore when bank only has 1 Ore must be rejected rather than silently granting 1
        val overdraft = CatanEngine.applyAction(
            state,
            CatanAction.ClaimGoldResources(
                actorId = "p1",
                chosen = mapOf(CatanResource.ORE to 2),
            ),
        )
        assertTrue(overdraft.isFailure)

        // Picking 1 Ore + 1 Lumber succeeds and grants both resources cleanly
        val valid = CatanEngine.applyAction(
            state,
            CatanAction.ClaimGoldResources(
                actorId = "p1",
                chosen = mapOf(CatanResource.ORE to 1, CatanResource.LUMBER to 1),
            ),
        ).getOrThrow()
        assertEquals(CatanPhase.MAIN_TURN, valid.phase)
        assertEquals(1, valid.playerById("p1")!!.resourceCount(CatanResource.ORE))
        assertEquals(1, valid.playerById("p1")!!.resourceCount(CatanResource.LUMBER))
    }

    @Test
    fun firestoreErrorHandlerRedactsUserScopedPathsAndCurrentUid() {
        val uid = "uid_secret_12345"
        assertEquals(
            "users/<redacted>/dailyMissions/<redacted>",
            redactFirestorePathPii("users/$uid/dailyMissions/current", uid),
        )
        assertEquals(
            "onlineRooms/<redacted>/privateSeats/<redacted>",
            redactFirestorePathPii("onlineRooms/ABC123/privateSeats/seat_uid_other", uid),
        )
        assertEquals(
            "leaderboard/<redacted>",
            redactFirestorePathPii("leaderboard/uid_other_999", uid),
        )
        assertEquals(
            "onlineRooms/<redacted>/actions/<redacted>",
            redactFirestorePathPii("onlineRooms/ABC123/actions/act_1", uid),
        )
        assertEquals(
            "custom/<redacted>/doc",
            redactFirestorePathPii("custom/$uid/doc", uid),
        )
        assertEquals(null, redactFirestorePathPii(null, uid))
    }

    @Test
    fun releaseVersionCodeScriptOrdersSemverAndPreReleasesMonotonically() {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val script = sequenceOf(
            File(cwd, ".github/scripts/compute_release_version.sh"),
            File(cwd.parentFile ?: cwd, ".github/scripts/compute_release_version.sh"),
        ).firstOrNull { it.isFile }
        assertNotNull("Expected .github/scripts/compute_release_version.sh to exist", script)

        fun runScript(tag: String): Pair<Int, String> {
            val proc = ProcessBuilder("bash", script!!.absolutePath, tag)
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader().readText()
            val exitCode = proc.waitFor()
            return exitCode to output
        }

        fun computeReleaseVersionCode(tag: String): Pair<String, Int> {
            val (exitCode, output) = runScript(tag)
            assertEquals("Script failed for tag $tag: $output", 0, exitCode)
            val kv = output.lineSequence()
                .mapNotNull { line ->
                    val idx = line.indexOf('=')
                    if (idx > 0) line.substring(0, idx) to line.substring(idx + 1).trim() else null
                }
                .toMap()
            return kv.getValue("APP_VERSION_NAME") to kv.getValue("APP_VERSION_CODE").toInt()
        }

        // Strict semver rejects two-part tags, unprefixed versions, or out-of-bounds components
        for (invalid in listOf(
            "v1.7",
            "1.8.0",
            "release-1.8.0",
            "v1.8.0 ",
            "v1.100.0",
            "v1.0.100",
            "v2001.0.0",
            "v1.8.0-rc40",
            "v1.8.0-beta31",
            "v1.8.0-alpha31",
            "v1.8.0-rc0",
            "v0.1.0",
            "v1.08.0",
            "v1.8.0-alpha",
            "v1.8.0-rc1.2",
            "v1.8.0-rc01",
            "v1.8.0-foo1",
        )) {
            val (exitCode, _) = runScript(invalid)
            assertTrue("Expected non-zero exit for invalid tag '$invalid'", exitCode != 0)
        }

        val orderedTags = listOf(
            "v1.7.9",
            "v1.8.0-alpha1",
            "v1.8.0-alpha2",
            "v1.8.0-beta1",
            "v1.8.0-beta2",
            "v1.8.0-rc1",
            "v1.8.0-rc2",
            "v1.8.0-rc39",
            "v1.8.0",
            "v1.8.1-alpha1",
            "v1.8.1",
            "v1.9.0",
            "v2.0.0-alpha1",
            "v2.0.0",
        )
        val results = orderedTags.map(::computeReleaseVersionCode)
        val codes = results.map { it.second }

        // All release versionCodes sit strictly above the 100,000+ CI band
        assertTrue(codes.all { it >= 1_000_000 })
        // Strictly monotonic ordering with zero collisions across pre-release and release versions
        for (i in 0 until codes.lastIndex) {
            assertTrue(
                "Expected ${orderedTags[i]} (${codes[i]}) < ${orderedTags[i + 1]} (${codes[i + 1]})",
                codes[i] < codes[i + 1],
            )
        }
        assertEquals("1.8.0" to 1_080_099, computeReleaseVersionCode("v1.8.0"))
        assertEquals("1.8.0-rc1" to 1_080_060, computeReleaseVersionCode("v1.8.0-rc1"))
        assertEquals("1.8.0-rc39" to 1_080_098, computeReleaseVersionCode("v1.8.0-rc39"))
    }

    @Test
    fun catanCatalogSupportsUpToSixOnlinePlayers() {
        val catan = com.example.core.registry.GameCatalog.gameById(com.example.core.registry.GameCatalog.CATAN_ID)
        assertEquals(3, catan?.minPlayers)
        assertEquals(6, catan?.maxPlayers)
    }

    @Test
    fun chinatownUnredactedHostEncodingPreservesFullHistoryAndDeterministicFallbackIds() {
        val base = com.example.games.chinatown.engine.ChinatownEngine.createNewGame(
            sessionId = "ROOMCTH",
            mode = com.example.games.chinatown.model.GameMode.ONLINE,
            seats = listOf(
                com.example.core.multiplayer.model.LobbySeat(id = "u1", name = "Host", colorIndex = 0, host = true),
                com.example.core.multiplayer.model.LobbySeat(id = "u2", name = "Guest", colorIndex = 1),
                com.example.core.multiplayer.model.LobbySeat(id = "u3", name = "Bot", colorIndex = 2, isBot = true),
            ),
            seed = 7L,
        )
        val manyLedger = (1..55).map { idx ->
            com.example.games.chinatown.model.LedgerEvent(
                id = "ev_$idx",
                year = 1,
                summary = "Event $idx",
                category = "INFO",
            )
        }
        val state = base.copy(ledger = manyLedger)
        val hostMap = com.example.core.multiplayer.firebase.FirestoreOnlineRepository.encodeChinatownStateMap(
            state = state,
            viewerUid = "u1",
            redactSecrets = false,
        )
        val publicMap = com.example.core.multiplayer.firebase.FirestoreOnlineRepository.encodeChinatownStateMap(
            state = state,
            viewerUid = null,
            redactSecrets = true,
        )
        assertEquals(55, (hostMap["ledger"] as List<*>).size)
        assertEquals(40, (publicMap["ledger"] as List<*>).size)
    }

    @Test
    fun haftKhabisCatchTakKartRejectedAfterRoundSummary() {
        val state = com.example.games.haftkhabis.engine.HaftKhabisEngine.createMatch(
            config = com.example.games.haftkhabis.model.HaftKhabisLobbyConfig(
                mode = com.example.games.haftkhabis.model.HaftKhabisPlayMode.PASS_AND_PLAY,
                rules = com.example.games.haftkhabis.model.HaftKhabisRules.DEFAULT.copy(playerCount = 3),
                seats = listOf(
                    com.example.games.haftkhabis.model.HaftKhabisSeatDraft(0, "p0", "A"),
                    com.example.games.haftkhabis.model.HaftKhabisSeatDraft(1, "p1", "B"),
                    com.example.games.haftkhabis.model.HaftKhabisSeatDraft(2, "p2", "C"),
                ),
            ),
            seed = 11L,
            sessionId = "HK_CATCH",
        ).let { s ->
            s.copy(
                phase = com.example.games.haftkhabis.model.HaftKhabisPhase.ROUND_SUMMARY,
                players = s.players.mapIndexed { idx, p ->
                    if (idx == 1) p.copy(hand = p.hand.take(1), takKartVulnerable = true, takKartDeclared = false) else p
                },
            )
        }
        val result = com.example.games.haftkhabis.engine.HaftKhabisEngine.applyAction(
            state,
            com.example.games.haftkhabis.engine.HaftKhabisAction.CatchTakKart(catcherSeat = 0, targetSeat = 1),
            kotlin.random.Random(1),
        )
        assertTrue(result is com.example.games.haftkhabis.engine.HaftKhabisMoveResult.Rejected)
    }

    @Test
    fun shelemRedealRequiresUnopenedAuctionAndReclaimClearsDisconnectFlags() {
        val state = com.example.games.shelem.engine.ShelemEngine.createMatch(
            config = com.example.games.shelem.model.ShelemLobbyConfig(
                mode = com.example.games.shelem.model.ShelemPlayMode.ONLINE,
                seats = listOf(
                    com.example.games.shelem.model.ShelemSeatDraft(id = "u0", name = "A"),
                    com.example.games.shelem.model.ShelemSeatDraft(id = "u1", name = "B"),
                    com.example.games.shelem.model.ShelemSeatDraft(id = "u2", name = "C"),
                    com.example.games.shelem.model.ShelemSeatDraft(id = "u3", name = "D"),
                ),
            ),
            sessionId = "SH_EDGE",
            random = kotlin.random.Random(5),
        )
        val opened = state.copy(bidding = state.bidding?.copy(highestBid = 100, highestBidderSeat = 0))
        val redealRes = com.example.games.shelem.engine.ShelemEngine.redeal(opened, random = kotlin.random.Random(6))
        assertFalse(redealRes.accepted)

        val takenOver = state.copy(
            players = state.players.map {
                if (it.seat == 1) it.copy(isBot = true, disconnectedAtEpochMs = 12345L, replacedByBotFromHuman = true) else it
            },
        )
        val reclaimed = com.example.games.shelem.engine.ShelemEngine.reclaimPlayerFromBot(takenOver, seat = 1, name = "B", avatarId = 2)
        val p1 = reclaimed.playerAt(1)!!
        assertFalse(p1.isBot)
        assertEquals(null, p1.disconnectedAtEpochMs)
        assertFalse(p1.replacedByBotFromHuman)
    }

    @Test
    fun marsEnforcesPromptOwnershipPaymentOverrideAndQueuedBonusOcean() {
        val base = com.example.games.mars.engine.MarsRulesEngine.createMatch(
            matchId = "MARS_AUDIT",
            mode = com.example.games.mars.model.MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                com.example.games.mars.model.MarsSeatConfig("p0", "Alice", isBot = false),
                com.example.games.mars.model.MarsSeatConfig("p1", "Bob", isBot = false),
            ),
            seed = 77L,
        )
        val playing = base.copy(
            phase = com.example.games.mars.model.MarsPhase.MARS_ACTION,
            activePlayerIndex = 0,
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) {
                    p.copy(
                        resources = p.resources.copy(mc = 10, plants = 4, steel = 2, heat = 8),
                        handCardIds = listOf("c001_colonizer_training_camp", "c002_asteroid_mining_consortium"),
                        playedCardIds = listOf("c006_inventors_guild"),
                    )
                } else {
                    p
                }
            },
        )

        // GAME-01: ResolveSellPatents rejects wrong prompt kind and non-owner
        val sellPromptState = playing.copy(
            pendingPrompt = com.example.games.mars.model.MarsPendingPrompt(
                kind = com.example.games.mars.model.MarsPromptKind.SELL_PATENTS,
                playerId = "p0",
            ),
        )
        assertTrue(
            com.example.games.mars.engine.MarsRulesEngine.applyAction(
                sellPromptState,
                com.example.games.mars.model.MarsPlayerAction(
                    kind = com.example.games.mars.model.MarsActionKind.RESOLVE_SELL_PATENTS,
                    playerId = "p1",
                    cardIds = listOf("c001_colonizer_training_camp"),
                ),
            ).isFailure,
        )
        assertTrue(
            com.example.games.mars.engine.MarsRulesEngine.applyAction(
                sellPromptState,
                com.example.games.mars.model.MarsPlayerAction(
                    kind = com.example.games.mars.model.MarsActionKind.RESOLVE_ELECTRO_CATAPULT,
                    playerId = "p0",
                    resourceChoice = com.example.games.mars.model.MarsResourceType.PLANTS,
                ),
            ).isFailure,
        )

        // GAME-02: Underpaying paymentOverride on blue action card (c006_inventors_guild costs 3 MC) is rejected
        val underpayRes = com.example.games.mars.engine.MarsRulesEngine.applyAction(
            playing,
            com.example.games.mars.model.MarsPlayerAction(
                kind = com.example.games.mars.model.MarsActionKind.ACTIVATE_CARD_ACTION,
                playerId = "p0",
                cardId = "c006_inventors_guild",
                payment = com.example.games.mars.model.MarsPayment(mc = 1),
            ),
        )
        assertTrue("Expected underpaying blue card action to fail", underpayRes.isFailure)

        val validPayRes = com.example.games.mars.engine.MarsRulesEngine.applyAction(
            playing,
            com.example.games.mars.model.MarsPlayerAction(
                kind = com.example.games.mars.model.MarsActionKind.ACTIVATE_CARD_ACTION,
                playerId = "p0",
                cardId = "c006_inventors_guild",
                payment = com.example.games.mars.model.MarsPayment(mc = 3),
            ),
        )
        assertTrue("Expected full payment blue card action to succeed", validPayRes.isSuccess)
        assertEquals(7, validPayRes.getOrThrow().playerById("p0")!!.resources.mc)

        // GAME-07: Queued 0°C bonus ocean prompt promotes after an existing pendingPrompt resolves
        val oceanHexes = playing.hexes.filter { it.isOceanReserved && it.tileType == null }.map { it.id }
        assertTrue(oceanHexes.isNotEmpty())
        val queuedOcean = com.example.games.mars.model.MarsPendingPrompt(
            kind = com.example.games.mars.model.MarsPromptKind.PLACE_TILE,
            playerId = "p0",
            sourceCardId = "TEMP_0C_BONUS",
            tileType = com.example.games.mars.model.MarsTileType.OCEAN,
            validHexIds = oceanHexes,
        )
        val dualPromptState = sellPromptState.copy(queuedPrompts = listOf(queuedOcean))
        val resolvedFirst = com.example.games.mars.engine.MarsRulesEngine.applyAction(
            dualPromptState,
            com.example.games.mars.model.MarsPlayerAction(
                kind = com.example.games.mars.model.MarsActionKind.RESOLVE_SELL_PATENTS,
                playerId = "p0",
                cardIds = listOf("c001_colonizer_training_camp"),
            ),
        ).getOrThrow()
        assertNotNull("Expected queued 0°C ocean prompt to promote", resolvedFirst.pendingPrompt)
        val promoted = resolvedFirst.pendingPrompt!!
        assertEquals(com.example.games.mars.model.MarsTileType.OCEAN, promoted.tileType)
        assertEquals("TEMP_0C_BONUS", promoted.sourceCardId)
        assertTrue(resolvedFirst.queuedPrompts.isEmpty())
    }

    @Test
    fun monopolyPreservesJailBailMoveDistributesPayEachAndBlocksPostEndMutations() {
        val base = com.example.games.monopoly.engine.MonopolyEngine.createMatch(
            seats = listOf(
                com.example.games.monopoly.engine.MonopolySeatSpec("p0", "Alice", 0, false, com.example.games.monopoly.model.MonopolyToken.forSeat(0)),
                com.example.games.monopoly.engine.MonopolySeatSpec("p1", "Bob", 1, false, com.example.games.monopoly.model.MonopolyToken.forSeat(1)),
                com.example.games.monopoly.engine.MonopolySeatSpec("p2", "Cara", 2, false, com.example.games.monopoly.model.MonopolyToken.forSeat(2)),
            ),
            matchId = "MONO_AUDIT",
            seed = 19L,
        )

        // GAME-03: 3rd failed Jail roll with < $50 preserves dice sum and moves token upon debt settlement
        val inJailShortfall = base.copy(
            phase = com.example.games.monopoly.model.MonopolyPhase.ROLL_DICE.name,
            activePlayerIndex = 0,
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(position = 10, inJail = true, jailTurns = 2, cash = 20) else p
            },
        )
        val afterThirdFail = com.example.games.monopoly.engine.MonopolyEngine.rollDice(
            state = inJailShortfall,
            playerId = "p0",
            forcedDie1 = 2,
            forcedDie2 = 3,
        )
        assertEquals(com.example.games.monopoly.model.MonopolyPhase.DEBT_RECOVERY.name, afterThirdFail.phase)
        assertEquals(5, afterThirdFail.pendingDebt?.pendingMoveSteps)
        assertEquals(10, afterThirdFail.playerById("p0")!!.position)

        // Player raises cash to $50 and settles bail debt -> immediately advances 5 spaces to position 15
        val raisedCash = afterThirdFail.copy(
            players = afterThirdFail.players.map { if (it.id == "p0") it.copy(cash = 60) else it },
        )
        val settledBail = com.example.games.monopoly.engine.MonopolyEngine.settlePendingDebt(raisedCash, "p0")
        assertEquals(15, settledBail.playerById("p0")!!.position)
        assertEquals(10, settledBail.playerById("p0")!!.cash)

        // GAME-04: PayEachPlayer shortfall distributes to each opponent on settlement instead of Free Parking
        val payEachDebt = base.copy(
            phase = com.example.games.monopoly.model.MonopolyPhase.DEBT_RECOVERY.name,
            freeParkingPot = 0,
            players = base.players.map { p ->
                when (p.id) {
                    "p0" -> p.copy(cash = 100)
                    else -> p.copy(cash = 500)
                }
            },
            pendingDebt = com.example.games.monopoly.model.MonopolyDebtState(
                debtorId = "p0",
                creditorId = null,
                amount = 100,
                reasonEn = "Pay each player $50",
                reasonFa = "پرداخت ۵۰ دلار به هر بازیکن",
                payEachOtherAmount = 50,
            ),
        )
        val settledPayEach = com.example.games.monopoly.engine.MonopolyEngine.settlePendingDebt(payEachDebt, "p0")
        assertEquals(0, settledPayEach.playerById("p0")!!.cash)
        assertEquals(550, settledPayEach.playerById("p1")!!.cash)
        assertEquals(550, settledPayEach.playerById("p2")!!.cash)
        assertEquals(0, settledPayEach.freeParkingPot)

        // GAME-05: respondToTrade and canBuildHouse are blocked during GAME_OVER and AUCTION
        val pendingTrade = com.example.games.monopoly.model.MonopolyTradeOffer(
            id = "t1",
            fromPlayerId = "p0",
            toPlayerId = "p1",
            offerCash = 100,
            requestCash = 50,
            status = "PENDING",
        )
        val gameOverWithTrade = base.copy(
            phase = com.example.games.monopoly.model.MonopolyPhase.GAME_OVER.name,
            pendingTrade = pendingTrade,
            properties = base.properties + mapOf(
                1 to com.example.games.monopoly.model.MonopolyPropertyState(spaceIndex = 1, ownerId = "p0"),
                3 to com.example.games.monopoly.model.MonopolyPropertyState(spaceIndex = 3, ownerId = "p0"),
            ),
        )
        assertFalse(com.example.games.monopoly.engine.MonopolyEngine.canBuildHouse(gameOverWithTrade, "p0", 1))
        val unchangedTrade = com.example.games.monopoly.engine.MonopolyEngine.respondToTrade(gameOverWithTrade, "p1", accept = true)
        assertEquals(gameOverWithTrade, unchangedTrade)

        val auctionWithTrade = gameOverWithTrade.copy(phase = com.example.games.monopoly.model.MonopolyPhase.AUCTION.name)
        assertFalse(com.example.games.monopoly.engine.MonopolyEngine.canBuildHouse(auctionWithTrade, "p0", 1))
        assertEquals(auctionWithTrade, com.example.games.monopoly.engine.MonopolyEngine.respondToTrade(auctionWithTrade, "p1", accept = true))
    }

    @Test
    fun catanChecksVictoryAtStartOfTurnAfterEndTurn() {
        val base = com.example.games.catan.engine.CatanEngine.createMatch(
            seats = listOf(
                com.example.games.catan.engine.CatanSeatSpec("p0", "Alice", 0, 0, false),
                com.example.games.catan.engine.CatanSeatSpec("p1", "Bob", 1, 1, false),
                com.example.games.catan.engine.CatanSeatSpec("p2", "Cara", 2, 2, false),
            ),
            matchId = "CATAN_VICTORY_TURN",
            seed = 21L,
        )
        // Give p1 enough Victory Point dev cards to meet targetVictoryPoints while p0 is active
        val vpCards = (1..base.rules.targetVictoryPoints).map { idx ->
            com.example.games.catan.model.CatanDevCard(
                id = "vp_$idx",
                type = com.example.games.catan.model.CatanDevCardType.VICTORY_POINT,
                boughtOnTurn = 1,
            )
        }
        val p0Turn = base.copy(
            phase = com.example.games.catan.model.CatanPhase.MAIN_TURN,
            activePlayerIndex = 0,
            players = base.players.mapIndexed { idx, p ->
                if (idx == 1) p.copy(devCards = vpCards) else p
            },
        )
        val afterEndTurn = com.example.games.catan.engine.CatanEngine.applyAction(
            p0Turn,
            com.example.games.catan.model.CatanAction.EndTurn(actorId = "p0"),
        ).getOrThrow()
        assertEquals(com.example.games.catan.model.CatanPhase.GAME_OVER, afterEndTurn.phase)
        assertEquals("p1", afterEndTurn.winnerId)
    }

    @Test
    fun riskClassicBlocksEndTurnAndSkipFortifyWithSixWarCards() {
        val base = com.example.games.risk.engine.RiskEngine.createNewMatch(
            seats = listOf(
                com.example.core.multiplayer.model.LobbySeat(id = "p0", name = "Alice", colorIndex = 0, host = true),
                com.example.core.multiplayer.model.LobbySeat(id = "p1", name = "Bob", colorIndex = 1),
                com.example.core.multiplayer.model.LobbySeat(id = "p2", name = "Cara", colorIndex = 2, isBot = true),
            ),
            mode = com.example.games.chinatown.model.GameMode.PASS_AND_PLAY,
            victoryMode = com.example.games.risk.model.RiskVictoryMode.WORLD_DOMINATION,
            sessionId = "RISK_6CARDS",
            random = kotlin.random.Random(33),
        )
        val sixCards = (1..6).map { i ->
            com.example.games.risk.model.RiskCard(
                id = "card_$i",
                territoryId = "alaska",
                type = com.example.games.risk.model.RiskCardType.INFANTRY.name,
            )
        }
        val activeId = base.players[base.activePlayerIndex].id
        val classicWithSix = base.copy(
            victoryMode = com.example.games.risk.model.RiskVictoryMode.WORLD_DOMINATION.name,
            phase = com.example.games.risk.model.RiskPhase.FORTIFY.name,
            players = base.players.map { p ->
                if (p.id == activeId) p.copy(cards = sixCards) else p
            },
        )
        val endTurnAttempt = com.example.games.risk.engine.RiskEngine.applyAction(
            classicWithSix,
            com.example.games.risk.model.RiskAction(
                actionId = "a1",
                senderId = activeId,
                actionType = com.example.games.risk.model.RiskActionTypes.END_TURN,
            ),
            kotlin.random.Random(1),
        )
        assertFalse("Classic Risk must reject END_TURN when holding >= 6 cards", endTurnAttempt.accepted)

        val skipFortifyAttempt = com.example.games.risk.engine.RiskEngine.applyAction(
            classicWithSix,
            com.example.games.risk.model.RiskAction(
                actionId = "a2",
                senderId = activeId,
                actionType = com.example.games.risk.model.RiskActionTypes.SKIP_FORTIFY,
            ),
            kotlin.random.Random(1),
        )
        assertFalse("Classic Risk must reject SKIP_FORTIFY when holding >= 6 cards", skipFortifyAttempt.accepted)
    }
}

