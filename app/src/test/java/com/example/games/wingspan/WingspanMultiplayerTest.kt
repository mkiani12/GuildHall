package com.example.games.wingspan

import com.example.core.achievements.AchievementEvaluator
import com.example.core.achievements.AchievementId
import com.example.core.achievements.LocalAchievementState
import com.example.core.multiplayer.DisconnectGraceCore
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.registry.GameCatalog
import com.example.games.wingspan.debug.WingspanDebugScenarios
import com.example.games.wingspan.engine.WingspanBotAi
import com.example.games.wingspan.engine.WingspanDisconnectSupport
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.engine.WingspanSmartBotEngine
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.SeatConfig
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.model.WingspanStateCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WingspanMultiplayerTest {

    @Before
    fun setUp() {
        WingspanDebugScenarios.resetCacheForTests()
    }

    @Test
    fun stateCodecRoundTripsRichMatchAndRedactsOpponentSecrets() {
        val original = WingspanDebugScenarios.build("all_expansions_midgame")!!.state
        val encoded = WingspanStateCodec.encodeState(original, revision = 7)
        val decoded = WingspanStateCodec.decodeEnvelope(encoded)
        assertNotNull(decoded)
        assertEquals(7, decoded!!.revision)
        assertEquals(original, decoded.state)

        val viewerId = original.players.first().id
        val opponent = original.players.first { it.id != viewerId }
        val redactedJson = WingspanStateCodec.encodeRedactedState(
            state = original,
            viewerPlayerId = viewerId,
            revision = 9,
        )
        val redacted = WingspanStateCodec.decodeEnvelope(redactedJson)!!.state
        val viewerAfter = redacted.playerById(viewerId)!!
        val opponentAfter = redacted.playerById(opponent.id)!!
        assertEquals(original.playerById(viewerId)!!.hand, viewerAfter.hand)
        assertEquals(original.playerById(viewerId)!!.bonusCard, viewerAfter.bonusCard)
        assertEquals(opponent.hand.size, opponentAfter.hand.size)
        assertTrue(opponentAfter.hand.all { it.startsWith("hidden_") })
        assertNull(opponentAfter.bonusCard)
        assertTrue(redacted.deck.all { it.startsWith("hidden_") })
        assertEquals(original.players.size, redacted.players.size)

        // Firestore board + private-seat payloads round-trip for host and guest
        val boardMap = WingspanStateCodec.toFirestoreBoardState(original, revision = 12)
        assertEquals("WINGSPAN_V1", boardMap["engine"])
        assertEquals(12, boardMap["revision"])
        val hostPayloads = WingspanStateCodec.encodePrivateSeatPayloads(
            state = original,
            revision = 12,
            memberUids = listOf(viewerId, opponent.id, "bot_missing"),
            hostUid = viewerId,
        )
        assertTrue(viewerId in hostPayloads)
        assertTrue(opponent.id in hostPayloads)
        assertFalse("bot_missing" in hostPayloads)
        val hostDecoded = WingspanStateCodec.fromFirestoreBoardState(hostPayloads[viewerId])!!
        assertEquals(original, hostDecoded.state)
        assertEquals(12, hostDecoded.revision)
        val guestDecoded = WingspanStateCodec.fromFirestoreBoardState(hostPayloads[opponent.id])!!
        val hiddenHostHand = guestDecoded.state.playerById(viewerId)!!.hand
        assertEquals(original.playerById(viewerId)!!.hand.size, hiddenHostHand.size)
        assertTrue(hiddenHostHand.all { it.startsWith("hidden_") })
        assertEquals(original.playerById(opponent.id)!!.hand, guestDecoded.state.playerById(opponent.id)!!.hand)
    }

    @Test
    fun actionCodecRoundTripsAllWingspanActions() {
        val actions = listOf(
            WingspanAction.PlayBird("mallard", Habitat.WETLAND),
            WingspanAction.GainFood(dieIndices = listOf(0, 2), discardCardId = "blue_jay"),
            WingspanAction.LayEggs(allocations = mapOf("pb_1" to 2, "pb_2" to 1), payFoodForExtra = true),
            WingspanAction.DrawCards(trayCardIds = listOf("american_robin"), discardEggForExtra = true),
        )
        actions.forEach { action ->
            val json = WingspanStateCodec.encodeAction(action)
            assertEquals(action, WingspanStateCodec.decodeAction(json))
        }
        assertNull(WingspanStateCodec.decodeAction("not-json"))
        assertNull(WingspanStateCodec.decodeAction("{\"type\":\"PLAY_BIRD\",\"cardId\":\"mallard\",\"habitat\":\"SPACE\"}"))
    }

    @Test
    fun disconnectGraceExpiresAfter90SecondsThenReclaimsHumanSeat() {
        assertEquals(90_000L, WingspanDisconnectSupport.RECONNECT_GRACE_MS)
        assertEquals(DisconnectGraceCore.RECONNECT_GRACE_MS, WingspanDisconnectSupport.RECONNECT_GRACE_MS)
        val state = WingspanEngine.createMatch(
            matchId = "grace_test",
            seed = 42L,
            expansions = emptySet(),
            seats = listOf(
                SeatConfig("alice", "Alice", 0, 0xFF2F7D5BL, isBot = false),
                SeatConfig("bob", "Bob", 1, 0xFFC17A3AL, isBot = false),
                SeatConfig("bot", "Aria", 2, 0xFF3D7EA6L, isBot = true),
            ),
        )
        val records = WingspanDisconnectSupport.markDisconnected(emptyMap(), "bob", nowMs = 1_000L)
        assertEquals(90, WingspanDisconnectSupport.disconnectRemainingSeconds(records, "bob", nowMs = 1_000L))
        val (beforeExpiry, stillDisconnected) = WingspanDisconnectSupport.evaluateTimeouts(
            state = state,
            records = records,
            nowMs = 1_000L + 89_999L,
        )
        assertFalse(beforeExpiry.playerById("bob")!!.isBot)
        assertEquals(1, stillDisconnected.size)
        val (afterExpiry, cleared) = WingspanDisconnectSupport.evaluateTimeouts(
            state = beforeExpiry,
            records = stillDisconnected,
            nowMs = 1_000L + 90_000L,
        )
        assertTrue(afterExpiry.playerById("bob")!!.isBot)
        assertTrue(cleared.isEmpty())
        assertFalse(afterExpiry.playerById("alice")!!.isBot)
        val (reclaimed, empty) = WingspanDisconnectSupport.markReconnected(
            state = afterExpiry,
            records = cleared,
            playerId = "bob",
            restoreHumanSeat = true,
        )
        assertFalse(reclaimed.playerById("bob")!!.isBot)
        assertTrue(empty.isEmpty())
    }

    @Test
    fun wingspanAchievementsEvaluateAllFiveBadges() {
        val first = AchievementEvaluator.evaluateWingspanMatchEnd(
            playerName = "Alice",
            avatarId = 0,
            won = false,
            totalVp = 60,
            playerCount = 2,
            allExpansions = false,
            existingState = LocalAchievementState(),
            nowEpochMs = 1_000L,
        )
        assertEquals(listOf(AchievementId.WINGSPAN_FIRST_EXPEDITION), first.newlyUnlocked.map { it.spec.id })

        val grand = AchievementEvaluator.evaluateWingspanMatchEnd(
            playerName = "Alice",
            avatarId = 0,
            won = true,
            totalVp = 105,
            playerCount = 5,
            allExpansions = true,
            existingState = first.updatedState,
            nowEpochMs = 2_000L,
        )
        val earned = grand.newlyUnlocked.map { it.spec.id }.toSet()
        assertEquals(
            setOf(
                AchievementId.WINGSPAN_GRAND_AVIARY,
                AchievementId.WINGSPAN_ALL_EXPANSIONS,
                AchievementId.WINGSPAN_FULL_TABLE,
                AchievementId.WINGSPAN_MASTER_NATURALIST,
            ),
            earned,
        )
    }

    @Test
    fun nearbyAndOnlineProposalsUseSharedRosterSeatIds() {
        val seats = listOf(
            LobbySeat(id = "alice", name = "Alice", colorIndex = 0, avatarId = 0, host = true),
            LobbySeat(id = "bob", name = "Bob", colorIndex = 1, avatarId = 1),
            LobbySeat(id = "carol", name = "Carol", colorIndex = 2, avatarId = 2),
        )
        val state = WingspanEngine.createMatch(
            matchId = "WS1955",
            seed = 99L,
            expansions = setOf(WingspanExpansion.EUROPEAN),
            seats = seats.mapIndexed { idx, seat ->
                SeatConfig(
                    id = seat.id,
                    name = seat.name,
                    avatarId = seat.avatarId,
                    colorHex = com.example.core.theme.WingspanArtPalette.SEAT_COLOR_HEX[idx % 3],
                    isBot = false,
                )
            },
        )
        assertEquals(3, state.players.size)
        assertEquals("WS1955", state.matchId)
        assertNotNull(state.players.firstOrNull { it.id == "alice" })
        assertNotNull(state.players.firstOrNull { it.id == "bob" })
    }

    @Test
    fun fiveFullAiMatchesCompleteCleanlyAcrossModesAndExpansions() {
        val configs = listOf(
            Triple("base_2p", emptySet<WingspanExpansion>(), 2),
            Triple("all_4p", WingspanExpansion.entries.toSet(), 4),
            Triple("solo_all", WingspanExpansion.entries.toSet(), 1),
            Triple("base_5p", emptySet<WingspanExpansion>(), 5),
            Triple("euro_oceania_3p", setOf(WingspanExpansion.EUROPEAN, WingspanExpansion.OCEANIA), 3),
        )
        configs.forEachIndexed { configIndex, (label, expansions, playerCount) ->
            val seats = List(playerCount) { idx ->
                SeatConfig(
                    id = "p$idx",
                    name = "Player ${idx + 1}",
                    avatarId = (idx * 6) % 30,
                    colorHex = com.example.core.theme.WingspanArtPalette.SEAT_COLOR_HEX[idx % 5],
                    isBot = idx != 0,
                    botLevel = if (idx % 2 == 0) 1 else 2,
                )
            }
            var state = WingspanEngine.createMatch(
                matchId = "full_$label",
                seed = 1000L + configIndex * 37L,
                expansions = expansions,
                seats = seats,
            )
            var steps = 0
            while (state.phase == GamePhase.PLAYING && steps < 1000) {
                val action = WingspanSmartBotEngine.nextAction(state)
                assertNotNull("$label stalled at step $steps round ${state.round}", action)
                val result = WingspanEngine.applyAction(state, action!!)
                assertTrue("$label step $steps rejected: ${result.error}", result.ok)
                state = result.state
                steps += 1
            }
            assertEquals("$label did not finish", GamePhase.GAME_OVER, state.phase)
            assertEquals("$label expected ${playerCount * 26} actions", playerCount * 26, steps)
            assertEquals(4, state.roundGoalResults.size)
            val scores = WingspanEngine.scoreMatch(state)
            assertEquals(playerCount, scores.size)
            assertEquals(1, scores.first().rank)
            assertTrue("$label scores must be ranked descending", scores.zipWithNext().all { (a, b) -> a.total >= b.total })
            assertNotEquals(0, state.actionCounter)
        }
    }
}
