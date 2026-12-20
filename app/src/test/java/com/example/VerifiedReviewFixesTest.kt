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
            "users/<redacted>/dailyMissions/current",
            redactFirestorePathPii("users/$uid/dailyMissions/current", uid),
        )
        assertEquals(
            "onlineRooms/ABC123/privateSeats/<redacted>",
            redactFirestorePathPii("onlineRooms/ABC123/privateSeats/seat_uid_other", uid),
        )
        assertEquals(
            "leaderboard/<redacted>",
            redactFirestorePathPii("leaderboard/uid_other_999", uid),
        )
        assertEquals(
            "onlineRooms/ABC123/actions/act_1",
            redactFirestorePathPii("onlineRooms/ABC123/actions/act_1", uid),
        )
        assertEquals(
            "custom/<redacted>/doc",
            redactFirestorePathPii("custom/$uid/doc", uid),
        )
        assertEquals(null, redactFirestorePathPii(null, uid))
    }

    @Test
    fun releaseVersionCodeFormulaOrdersSemverAndPreReleasesMonotonically() {
        val strictTagRegex = Regex("""^v[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$""")

        fun computeReleaseVersionCode(tag: String): Int {
            require(strictTagRegex.matches(tag)) { "Invalid release tag: $tag" }
            val cleanVer = tag.removePrefix("v").removePrefix("V")
            val coreVer = cleanVer.substringBefore('-').substringBefore('+')
            val preRaw = if ('-' in cleanVer) cleanVer.substringAfter('-').substringBefore('+') else ""
            val parts = coreVer.split('.')
            val major = parts[0].toInt()
            val minor = parts[1].toInt()
            val patch = parts[2].toInt()

            val preRank = if (preRaw.isEmpty()) {
                99
            } else {
                val preNum = Regex("""[0-9]+""").findAll(preRaw).lastOrNull()?.value?.toInt() ?: 1
                val preOff = (preNum - 1).coerceAtLeast(0)
                val lower = preRaw.lowercase()
                when {
                    lower.startsWith("rc") -> 60 + preOff.coerceAtMost(38)
                    lower.startsWith("beta") -> 30 + preOff.coerceAtMost(29)
                    else -> preOff.coerceAtMost(29)
                }
            }
            return (major * 1_000_000 + minor * 10_000 + patch * 100 + preRank).coerceAtLeast(1_000_000)
        }

        // Strict semver rejects two-part tags or unprefixed versions
        assertFalse(strictTagRegex.matches("v1.7"))
        assertFalse(strictTagRegex.matches("1.8.0"))
        assertFalse(strictTagRegex.matches("release-1.8.0"))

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
        val codes = orderedTags.map(::computeReleaseVersionCode)

        // All release versionCodes sit strictly above the 100,000+ CI band
        assertTrue(codes.all { it >= 1_000_000 })
        // Strictly monotonic ordering with zero collisions across pre-release and release versions
        for (i in 0 until codes.lastIndex) {
            assertTrue(
                "Expected ${orderedTags[i]} (${codes[i]}) < ${orderedTags[i + 1]} (${codes[i + 1]})",
                codes[i] < codes[i + 1],
            )
        }
        assertEquals(1_080_099, computeReleaseVersionCode("v1.8.0"))
        assertEquals(1_080_060, computeReleaseVersionCode("v1.8.0-rc1"))
        assertEquals(1_080_098, computeReleaseVersionCode("v1.8.0-rc39"))
    }
}
