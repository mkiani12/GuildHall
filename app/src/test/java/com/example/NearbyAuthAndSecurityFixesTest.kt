package com.example

import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.firebase.redactFirestorePathPii
import com.example.core.multiplayer.nearby.NearbyEndpointAuthRegistry
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.engine.CatanSeatSpec
import com.example.games.catan.model.CatanAction
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanStateCodec
import com.example.games.risk.engine.RiskStateCodec
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying security & hardening fixes from the c885481 follow-up audit:
 * - NEW-01: Host-side authenticated Nearby endpoint <-> playerId binding & session tokens.
 * - SEC-17: Expanded Firestore path PII/capability redaction.
 * - SEC-20: Network forced/manual dice stripping (preserving Pass-and-Play manual dice).
 * - SEC-21: Cryptographic room code format & entropy sanity.
 */
class NearbyAuthAndSecurityFixesTest {

    @Test
    fun nearbyEndpointAuthRegistryLocksSeatAndPreventsSpoofingAndEviction() {
        val registry = NearbyEndpointAuthRegistry()
        registry.reset(hostPlayerId = "host_p0")

        // 1. First claim of guest seat p1 succeeds and issues a 32-hex 128-bit session token
        val firstClaim = registry.authenticateHello("ep_alice_1", "p1", presentedToken = null)
        assertTrue(firstClaim is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        val aliceAccepted = firstClaim as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted
        assertEquals("p1", aliceAccepted.playerId)
        assertEquals(32, aliceAccepted.sessionToken.length)
        assertTrue(aliceAccepted.sessionToken.matches(Regex("[0-9a-f]{32}")))
        assertNull(aliceAccepted.replacedEndpointId)
        assertEquals("p1", registry.playerForEndpoint("ep_alice_1"))
        assertEquals("ep_alice_1", registry.endpointForPlayer("p1"))

        // 2. Attacker endpoint claiming active p1 without token OR with wrong token is rejected;
        //    victim's endpoint mapping remains untouched.
        val spoofNoToken = registry.authenticateHello("ep_attacker", "p1", presentedToken = null)
        assertTrue(spoofNoToken is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        val spoofWrongToken = registry.authenticateHello("ep_attacker", "p1", presentedToken = "0".repeat(32))
        assertTrue(spoofWrongToken is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        assertNull(registry.playerForEndpoint("ep_attacker"))
        assertEquals("ep_alice_1", registry.endpointForPlayer("p1"))

        // 3. Attacker cannot claim host seat identity
        val hostImpersonate = registry.authenticateHello("ep_attacker", "host_p0", presentedToken = null)
        assertTrue(hostImpersonate is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        // 4. Already-bound endpoint cannot switch its playerId via a second HELLO
        val identitySwitch = registry.authenticateHello("ep_alice_1", "p2", presentedToken = null)
        assertTrue(identitySwitch is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        assertEquals("p1", registry.playerForEndpoint("ep_alice_1"))
        assertNull(registry.endpointForPlayer("p2"))

        // 5. After Alice disconnects, attacker STILL cannot hijack p1 without Alice's session token
        val dc = registry.onEndpointDisconnected("ep_alice_1")
        assertEquals("p1", dc.playerId)
        assertEquals(false, dc.wasStaleReplacedEndpoint)
        assertNull(registry.endpointForPlayer("p1"))

        val hijackAfterDisconnect = registry.authenticateHello("ep_attacker", "p1", presentedToken = null)
        assertTrue(hijackAfterDisconnect is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)
        assertNull(registry.endpointForPlayer("p1"))

        // 6. Secure-by-default rejects raw direct token without channel-bound proof, while
        //    authentic Alice reconnects cleanly using a channel-bound challenge proof.
        val rawDirectRejected = registry.authenticateHello("ep_alice_2", "p1", presentedToken = aliceAccepted.sessionToken)
        assertTrue(rawDirectRejected is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected)

        val reconnectChallenge = "chal_alice_reconnect"
        val reconnectChannel = "ukey2:alice_reconnect"
        val reconnectProof = NearbyEndpointAuthRegistry.computeTokenProof(
            sessionToken = aliceAccepted.sessionToken,
            challenge = reconnectChallenge,
            gameId = "chinatown_1965",
            playerId = "p1",
            channelBinding = reconnectChannel,
        )
        val aliceReconnect = registry.authenticateHello(
            endpointId = "ep_alice_2",
            claimedPlayerId = "p1",
            presentedToken = null,
            challenge = reconnectChallenge,
            tokenProof = reconnectProof,
            gameId = "chinatown_1965",
            channelBinding = reconnectChannel,
        )
        assertTrue(aliceReconnect is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)
        assertEquals("ep_alice_2", registry.endpointForPlayer("p1"))
        assertEquals("p1", registry.playerForEndpoint("ep_alice_2"))
    }

    @Test
    fun nearbyEndpointAuthRegistryVerifySenderIsReadOnlyAndRejectsSpoofedPackets() {
        val registry = NearbyEndpointAuthRegistry()
        registry.reset(hostPlayerId = "host_p0")

        // Unauthenticated endpoint attempting to send PING/PONG/voice frames must be rejected
        // and must NOT mutate endpoint <-> playerId maps
        assertNull(registry.verifyEndpointSender("ep_unmapped", claimedPlayerId = "p1"))
        assertNull(registry.playerForEndpoint("ep_unmapped"))
        assertNull(registry.endpointForPlayer("p1"))

        val accepted = registry.authenticateHello("ep_bob", "p2", null)
            as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted
        assertEquals("p2", registry.verifyEndpointSender("ep_bob", claimedPlayerId = "p2"))
        assertEquals("p2", registry.verifyEndpointSender("ep_bob", claimedPlayerId = null))
        assertNull(registry.verifyEndpointSender("ep_bob", claimedPlayerId = "p1"))

        // Authoritative host rebind onto an unclaimed canonical seat preserves/reuses session token
        val rebound = registry.rebindAuthoritativeSeat(canonicalPlayerId = "seat_bob_uid", endpointId = "ep_bob")
        assertNotNull(rebound)
        assertEquals("seat_bob_uid", rebound!!.playerId)
        assertEquals(accepted.sessionToken, rebound.sessionToken)
        assertEquals("seat_bob_uid", registry.playerForEndpoint("ep_bob"))
        assertNull(registry.endpointForPlayer("p2"))
    }

    @Test
    fun nearbyEndpointAuthRegistryBlocksUnauthenticatedVmRebindHijack() {
        val registry = NearbyEndpointAuthRegistry()
        registry.reset(hostPlayerId = "host_p0")

        // 1. Legitimate player Alice claims seat p1 and receives her 128-bit session token
        val alice = registry.authenticateHello("ep_alice_1", "p1", presentedToken = null)
            as NearbyEndpointAuthRegistry.HelloAuthResult.Accepted

        // 2. Attacker connects on a fresh unclaimed playerId (passing initial HELLO) and triggers
        //    VM-level name/avatar reconciliation targeting Alice's canonical seat p1
        val attackerHello = registry.authenticateHello("ep_attacker", "p_fresh_999", presentedToken = null)
        assertTrue(attackerHello is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted)

        // 3. Rebinding ep_attacker onto token-locked seat p1 WITHOUT Alice's token (or with wrong token)
        //    MUST be rejected even while Alice is active, leaving Alice's binding untouched
        assertNull(registry.rebindAuthoritativeSeat("p1", "ep_attacker", presentedToken = null))
        assertNull(registry.rebindAuthoritativeSeat("p1", "ep_attacker", presentedToken = "0".repeat(32)))
        assertEquals("ep_alice_1", registry.endpointForPlayer("p1"))
        assertEquals("p1", registry.playerForEndpoint("ep_alice_1"))

        // 4. Rebinding onto host seat identity is always rejected
        assertNull(registry.rebindAuthoritativeSeat("host_p0", "ep_attacker", presentedToken = alice.sessionToken))

        // 5. After Alice disconnects, attacker STILL cannot hijack p1 via name/avatar VM rebind
        registry.onEndpointDisconnected("ep_alice_1")
        assertNull(registry.rebindAuthoritativeSeat("p1", "ep_attacker", presentedToken = null))
        assertNull(registry.endpointForPlayer("p1"))

        // 6. Authentic Alice returning on a new endpoint with her matching token CAN reclaim p1
        val aliceRebound = registry.rebindAuthoritativeSeat(
            canonicalPlayerId = "p1",
            endpointId = "ep_alice_2",
            presentedToken = alice.sessionToken,
        )
        assertNotNull(aliceRebound)
        assertEquals("p1", aliceRebound!!.playerId)
        assertEquals(alice.sessionToken, aliceRebound.sessionToken)
        assertEquals("ep_alice_2", registry.endpointForPlayer("p1"))
        assertEquals("p1", registry.playerForEndpoint("ep_alice_2"))
    }

    @Test
    fun firestorePathRedactionMasksRoomsCallsInvitesAndUserSubcollections() {
        val uid = "uid_player_alpha"
        assertEquals(
            "onlineRooms/<redacted>/actions/<redacted>",
            redactFirestorePathPii("onlineRooms/K9X2PQ/actions/act_42", uid),
        )
        assertEquals(
            "directCalls/<redacted>/voicePackets/<redacted>",
            redactFirestorePathPii("directCalls/call_uid1_uid2/voicePackets/pkt_9", uid),
        )
        assertEquals(
            "roomInvites/<redacted>",
            redactFirestorePathPii("roomInvites/inv_secret_77", uid),
        )
        assertEquals(
            "users/<redacted>/dailyMissions/<redacted>",
            redactFirestorePathPii("users/$uid/dailyMissions/2026-12-20", uid),
        )
        assertEquals(
            "users/<redacted>/missionRewards/<redacted>",
            redactFirestorePathPii("users/$uid/missionRewards/rew_123", uid),
        )
        assertEquals(
            "users/<redacted>/coinTransactions/<redacted>",
            redactFirestorePathPii("users/$uid/coinTransactions/tx_999", uid),
        )
        assertEquals(
            "users/<redacted>/matchHistory/<redacted>",
            redactFirestorePathPii("users/$uid/matchHistory/match_55", uid),
        )
        assertEquals(
            "users/<redacted>/hokmMatches/<redacted>",
            redactFirestorePathPii("users/$uid/hokmMatches/hokm_88", uid),
        )
        assertEquals(
            "users/<redacted>/onlineMatchReceipts/<redacted>",
            redactFirestorePathPii("users/$uid/onlineMatchReceipts/K9X2PQ", uid),
        )
    }

    @Test
    fun networkActionSanitizersStripForcedDiceWhilePreservingPassAndPlayManualDice() {
        // Catan SEC-20: network sanitizer strips forcedDieA/forcedDieB from RollDice
        val rawCatanRoll = CatanAction.RollDice(actorId = "p1", forcedDieA = 6, forcedDieB = 6)
        val encoded = CatanStateCodec.encodeAction(rawCatanRoll)
        val decoded = CatanStateCodec.decodeAction(encoded) as CatanAction.RollDice
        assertEquals(6, decoded.forcedDieA)
        assertEquals(6, decoded.forcedDieB)

        val sanitizedCatan = CatanStateCodec.sanitizeNetworkAction(decoded) as CatanAction.RollDice
        assertNull(sanitizedCatan.forcedDieA)
        assertNull(sanitizedCatan.forcedDieB)

        // Pass-and-Play engine still honors forced dice when not stripped
        val catanState = CatanEngine.createMatch(
            seats = listOf(
                CatanSeatSpec("p1", "Alice", 0, 0, false),
                CatanSeatSpec("p2", "Bob", 1, 1, false),
                CatanSeatSpec("p3", "Cara", 2, 2, false),
            ),
            matchId = "catan_pnp_dice",
            seed = 13L,
        ).copy(phase = CatanPhase.PRE_ROLL)
        val pnpRolled = CatanEngine.applyAction(catanState, rawCatanRoll).getOrThrow()
        assertEquals(12, pnpRolled.diceRollHistory.last())

        // Risk SEC-20: network sanitizer strips manualAttackerDice/manualDefenderDice and binds senderId
        val rawRiskAction = RiskAction(
            actionId = "act_1",
            senderId = "spoofed_uid",
            actionType = RiskActionTypes.ATTACK,
            fromId = "alaska",
            toId = "kamchatka",
            attackDice = 3,
            manualAttackerDice = listOf(6, 6, 6),
            manualDefenderDice = listOf(1, 1),
        )
        val encodedPayload = RiskStateCodec.encodeActionPayload(rawRiskAction)
        val decodedRisk = RiskStateCodec.decodeAction(
            actionId = rawRiskAction.actionId,
            senderUid = "real_uid",
            actionType = rawRiskAction.actionType,
            payload = encodedPayload,
        )
        assertEquals(listOf(6, 6, 6), decodedRisk.manualAttackerDice)
        assertEquals(listOf(1, 1), decodedRisk.manualDefenderDice)

        val sanitizedRisk = RiskStateCodec.sanitizeNetworkAction(decodedRisk, boundSenderId = "real_uid")
        assertEquals("real_uid", sanitizedRisk.senderId)
        assertTrue(sanitizedRisk.manualAttackerDice.isEmpty())
        assertTrue(sanitizedRisk.manualDefenderDice.isEmpty())
    }

    @Test
    fun generateSecureRoomCodeProducesValidSixCharUnambiguousCodes() {
        val codes = (1..100).map { FirestoreOnlineRepository.generateSecureRoomCode() }
        val allowed = Regex("^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{6}$")
        codes.forEach { code ->
            assertTrue("Room code '$code' did not match expected 6-char alphabet", allowed.matches(code))
        }
        // With 32^6 > 1 billion codes, 100 samples must be distinct
        assertEquals(100, codes.toSet().size)
        assertNotEquals(codes.first(), codes.last())
    }

    @Test
    fun nearbyFilterEnforcesRoleDirectionAndBindsSenderPlayerId() {
        val stateSync = com.example.core.multiplayer.nearby.NearbyWirePacket(
            type = "STATE_SYNC",
            senderPlayerId = "host_p0",
            stateJson = "{}",
        )
        val seatAssigned = com.example.core.multiplayer.nearby.NearbyWirePacket(
            type = "SEAT_ASSIGNED",
            senderPlayerId = "host_p0",
            assignedPlayerId = "p1",
        )
        val playerAction = com.example.core.multiplayer.nearby.NearbyWirePacket(
            type = "PLAYER_ACTION",
            senderPlayerId = "spoofed_victim_id",
            actionJson = "{}",
        )
        val prepAction = com.example.core.multiplayer.nearby.NearbyWirePacket(
            type = "PREP_ACTION",
            senderPlayerId = "spoofed_victim_id",
            prepActionJson = "{}",
        )

        // SEC-01: Host MUST reject guest-bound packets (STATE_SYNC / SEAT_ASSIGNED) from any peer
        assertNull(
            com.example.core.multiplayer.nearby.NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
                role = com.example.core.multiplayer.nearby.NearbyRole.HOST,
                hostEndpointId = null,
                endpointId = "ep_guest",
                authenticatedPlayerId = "p1",
                packet = stateSync,
            ),
        )
        assertNull(
            com.example.core.multiplayer.nearby.NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
                role = com.example.core.multiplayer.nearby.NearbyRole.HOST,
                hostEndpointId = null,
                endpointId = "ep_guest",
                authenticatedPlayerId = "p1",
                packet = seatAssigned,
            ),
        )

        // SEC-01: Guest MUST reject guest-bound packets from non-host endpoints and accept only from hostEndpointId
        assertNull(
            com.example.core.multiplayer.nearby.NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
                role = com.example.core.multiplayer.nearby.NearbyRole.GUEST,
                hostEndpointId = "ep_real_host",
                endpointId = "ep_imposter",
                authenticatedPlayerId = null,
                packet = stateSync,
            ),
        )
        assertNotNull(
            com.example.core.multiplayer.nearby.NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
                role = com.example.core.multiplayer.nearby.NearbyRole.GUEST,
                hostEndpointId = "ep_real_host",
                endpointId = "ep_real_host",
                authenticatedPlayerId = null,
                packet = stateSync,
            ),
        )

        // SEC-01: Guest MUST reject host-bound packets (PLAYER_ACTION / PREP_ACTION)
        assertNull(
            com.example.core.multiplayer.nearby.NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
                role = com.example.core.multiplayer.nearby.NearbyRole.GUEST,
                hostEndpointId = "ep_real_host",
                endpointId = "ep_real_host",
                authenticatedPlayerId = "p1",
                packet = playerAction,
            ),
        )

        // SEC-01 / SEC-02: Host rejects unauthenticated endpoints and rewrites spoofed senderPlayerId to bound seat ID
        assertNull(
            com.example.core.multiplayer.nearby.NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
                role = com.example.core.multiplayer.nearby.NearbyRole.HOST,
                hostEndpointId = null,
                endpointId = "ep_unauth",
                authenticatedPlayerId = null,
                packet = playerAction,
            ),
        )
        val filteredAction = com.example.core.multiplayer.nearby.NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
            role = com.example.core.multiplayer.nearby.NearbyRole.HOST,
            hostEndpointId = null,
            endpointId = "ep_guest",
            authenticatedPlayerId = "p1",
            packet = playerAction,
        )
        assertNotNull(filteredAction)
        assertEquals("p1", filteredAction!!.senderPlayerId)

        val filteredPrep = com.example.core.multiplayer.nearby.NearbyConnectionsManager.filterAuthenticatedIncomingPacket(
            role = com.example.core.multiplayer.nearby.NearbyRole.HOST,
            hostEndpointId = null,
            endpointId = "ep_guest",
            authenticatedPlayerId = "p2",
            packet = prepAction,
        )
        assertNotNull(filteredPrep)
        assertEquals("p2", filteredPrep!!.senderPlayerId)
    }
}
