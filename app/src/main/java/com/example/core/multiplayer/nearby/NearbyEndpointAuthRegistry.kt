package com.example.core.multiplayer.nearby

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

/**
 * Host-side authenticated endpoint <-> playerId binding registry for Nearby Connections.
 *
 * Security invariants enforced:
 * 1. First-claim seat lock + host-issued 128-bit cryptographic session token:
 *    - When a guest claims a previously unseen `playerId` in `HELLO`, the host locks that
 *      `playerId` to a fresh 128-bit [SecureRandom] token and returns it via `SESSION_TOKEN`.
 *    - Any later `HELLO` claiming an already-known `playerId` (whether active or disconnected)
 *      MUST present the matching token (verified via constant-time [MessageDigest.isEqual]),
 *      blocking seat hijacking and unauthorized endpoint eviction.
 * 2. Host impersonation & identity-switching prevention:
 *    - No guest endpoint may claim `hostPlayerId`.
 *    - An already-bound endpoint cannot rebind itself to a different `playerId` via a second `HELLO`.
 * 3. Non-authoritative transport packets (binary PING/PONG, voice frames, VOICE_SIGNAL) may NEVER
 *    mutate endpoint <-> playerId mappings; they are validated strictly against the existing binding.
 */
class NearbyEndpointAuthRegistry(
    private val tokenGenerator: () -> String = ::generateSecureSessionToken,
) {
    sealed class HelloAuthResult {
        data class Accepted(
            val playerId: String,
            val sessionToken: String,
            val replacedEndpointId: String?,
        ) : HelloAuthResult()

        data class Rejected(val reason: String) : HelloAuthResult()
    }

    data class AuthoritativeRebindResult(
        val playerId: String,
        val sessionToken: String,
        val replacedEndpointId: String?,
    )

    data class DisconnectResult(
        val playerId: String?,
        val wasStaleReplacedEndpoint: Boolean,
    )

    private val lock = Any()
    private val endpointToPlayerId = ConcurrentHashMap<String, String>()
    private val playerIdToEndpoint = ConcurrentHashMap<String, String>()
    private val issuedTokensByPlayerId = ConcurrentHashMap<String, String>()
    private val reservedBotPlayerIds = ConcurrentHashMap.newKeySet<String>()
    private val allowedMatchHumanIds = ConcurrentHashMap.newKeySet<String>()
    private val revokedPlayerIds = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var matchSeatLockActive: Boolean = false

    @Volatile
    private var hostPlayerId: String = ""

    fun reset(hostPlayerId: String = "") {
        synchronized(lock) {
            this.hostPlayerId = hostPlayerId.trim()
            endpointToPlayerId.clear()
            playerIdToEndpoint.clear()
            issuedTokensByPlayerId.clear()
            reservedBotPlayerIds.clear()
            allowedMatchHumanIds.clear()
            revokedPlayerIds.clear()
            matchSeatLockActive = false
        }
    }

    /**
     * Locks Nearby authentication to a live match's known human seats and explicitly blocks
     * any bot/CPU seat IDs from being claimed via unauthenticated HELLO packets.
     */
    fun lockMatchSeats(
        allowedHumanPlayerIds: Set<String>,
        botPlayerIds: Set<String>,
    ) {
        synchronized(lock) {
            allowedMatchHumanIds.clear()
            allowedMatchHumanIds.addAll(allowedHumanPlayerIds.map { it.trim() }.filter { it.isNotBlank() })
            reservedBotPlayerIds.clear()
            reservedBotPlayerIds.addAll(botPlayerIds.map { it.trim() }.filter { it.isNotBlank() })
            matchSeatLockActive = true

            // Evict any pre-match bindings or tokens belonging to unlisted or bot players.
            val staleEndpoints = endpointToPlayerId.entries
                .filter { (_, pid) -> pid !in allowedMatchHumanIds }
                .map { it.key to it.value }
            staleEndpoints.forEach { (ep, pid) ->
                endpointToPlayerId.remove(ep, pid)
                playerIdToEndpoint.remove(pid, ep)
            }
            val staleTokenPlayers = issuedTokensByPlayerId.keys
                .filter { pid -> pid !in allowedMatchHumanIds }
            staleTokenPlayers.forEach { pid ->
                issuedTokensByPlayerId.remove(pid)
                playerIdToEndpoint.remove(pid)
            }
        }
    }

    fun clearMatchSeatLock() {
        synchronized(lock) {
            allowedMatchHumanIds.clear()
            reservedBotPlayerIds.clear()
            matchSeatLockActive = false
        }
    }

    fun authenticateHello(
        endpointId: String,
        claimedPlayerId: String,
        presentedToken: String?,
        challenge: String? = null,
        tokenProof: String? = null,
        gameId: String = "",
        channelBinding: String = "",
        allowDirectToken: Boolean = false,
        requireChannelBinding: Boolean = true,
    ): HelloAuthResult {
        val cleanEndpoint = endpointId.trim()
        val cleanPid = claimedPlayerId.trim().take(64)
        if (cleanEndpoint.isBlank() || cleanPid.isBlank()) {
            return HelloAuthResult.Rejected("Missing endpoint or player identity.")
        }
        synchronized(lock) {
            if (hostPlayerId.isNotBlank() && cleanPid == hostPlayerId) {
                return HelloAuthResult.Rejected("Cannot claim host seat identity.")
            }
            if (cleanPid in revokedPlayerIds) {
                return HelloAuthResult.Rejected("Seat was removed by the host.")
            }
            if (isReservedBotSeatId(cleanPid)) {
                return HelloAuthResult.Rejected("Cannot claim bot seat identity.")
            }

            val existingPidForEndpoint = endpointToPlayerId[cleanEndpoint]
            if (existingPidForEndpoint != null && existingPidForEndpoint != cleanPid) {
                return HelloAuthResult.Rejected("Endpoint is already bound to another player.")
            }

            if (matchSeatLockActive && cleanPid !in allowedMatchHumanIds) {
                return HelloAuthResult.Rejected("Match already in progress; unknown seat identity.")
            }

            val requiredToken = issuedTokensByPlayerId[cleanPid]
            if (requiredToken != null) {
                if (requireChannelBinding && channelBinding.isBlank()) {
                    return HelloAuthResult.Rejected("Channel-bound verification required for seat reconnect.")
                }
                val validDirectToken = allowDirectToken && constantTimeEquals(presentedToken, requiredToken)
                val validChallengeProof = !challenge.isNullOrBlank() &&
                    !tokenProof.isNullOrBlank() &&
                    (!requireChannelBinding || channelBinding.isNotBlank()) &&
                    constantTimeEquals(
                        tokenProof,
                        computeTokenProof(
                            sessionToken = requiredToken,
                            challenge = challenge,
                            gameId = gameId,
                            playerId = cleanPid,
                            channelBinding = channelBinding,
                        ),
                    )
                if (!validDirectToken && !validChallengeProof) {
                    return HelloAuthResult.Rejected("Seat identity token mismatch.")
                }
                val previousEndpoint = playerIdToEndpoint.put(cleanPid, cleanEndpoint)
                if (previousEndpoint != null && previousEndpoint != cleanEndpoint) {
                    endpointToPlayerId.remove(previousEndpoint, cleanPid)
                }
                endpointToPlayerId[cleanEndpoint] = cleanPid
                // SEC-01: Rotate session token on every accepted reconnect so captured/previous tokens cannot be replayed.
                val rotatedToken = tokenGenerator()
                issuedTokensByPlayerId[cleanPid] = rotatedToken
                return HelloAuthResult.Accepted(
                    playerId = cleanPid,
                    sessionToken = rotatedToken,
                    replacedEndpointId = previousEndpoint?.takeIf { it != cleanEndpoint },
                )
            }

            // SEC-08: Once a match is locked, an allowed seat without a pre-issued lobby token cannot be first-claimed blindly.
            if (matchSeatLockActive) {
                return HelloAuthResult.Rejected("Match already in progress; seat requires a pre-issued session token.")
            }

            val freshToken = tokenGenerator()
            issuedTokensByPlayerId[cleanPid] = freshToken
            playerIdToEndpoint[cleanPid] = cleanEndpoint
            endpointToPlayerId[cleanEndpoint] = cleanPid
            return HelloAuthResult.Accepted(
                playerId = cleanPid,
                sessionToken = freshToken,
                replacedEndpointId = null,
            )
        }
    }

    /**
     * Authoritative host-VM rebind used when a game lobby/reconciler associates a canonical seat ID
     * with a connected endpoint.
     *
     * Security invariant (NEW-02 / SEC-03):
     * - Never allows rebinding a guest endpoint to `hostPlayerId` or a reserved bot seat.
     * - If [canonicalPlayerId] ALREADY has a host-issued session token and [endpointId] is not
     *   already bound to [canonicalPlayerId], [presentedToken] MUST match that existing token
     *   (constant-time check). This prevents an attacker with a fresh unclaimed `senderPlayerId`
     *   from hijacking a disconnected/active victim's seat and token via display-name/avatar
     *   reconciliation.
     */
    fun rebindAuthoritativeSeat(
        canonicalPlayerId: String,
        endpointId: String,
        presentedToken: String? = null,
    ): AuthoritativeRebindResult? {
        val cleanPid = canonicalPlayerId.trim().take(64)
        val cleanEndpoint = endpointId.trim()
        if (cleanPid.isBlank() || cleanEndpoint.isBlank()) return null

        synchronized(lock) {
            if (hostPlayerId.isNotBlank() && cleanPid == hostPlayerId) {
                return null
            }
            if (cleanPid in revokedPlayerIds) {
                return null
            }
            if (isReservedBotSeatId(cleanPid)) {
                return null
            }

            val previousPidOnEndpoint = endpointToPlayerId[cleanEndpoint]
            val previousEndpointToken = previousPidOnEndpoint?.let { issuedTokensByPlayerId[it] }
            val existingCanonicalToken = issuedTokensByPlayerId[cleanPid]
            val alreadyBoundToCanonical = previousPidOnEndpoint == cleanPid

            if (existingCanonicalToken != null && !alreadyBoundToCanonical) {
                if (!constantTimeEquals(presentedToken, existingCanonicalToken)) {
                    return null
                }
            }

            val previousEndpointForCanonical = playerIdToEndpoint.put(cleanPid, cleanEndpoint)
            endpointToPlayerId[cleanEndpoint] = cleanPid

            if (previousPidOnEndpoint != null && previousPidOnEndpoint != cleanPid) {
                playerIdToEndpoint.remove(previousPidOnEndpoint, cleanEndpoint)
                // Clean up transient token minted for the incoming ephemeral ID before canonicalization
                if (!playerIdToEndpoint.containsKey(previousPidOnEndpoint)) {
                    issuedTokensByPlayerId.remove(previousPidOnEndpoint)
                }
            }
            if (previousEndpointForCanonical != null && previousEndpointForCanonical != cleanEndpoint) {
                endpointToPlayerId.remove(previousEndpointForCanonical, cleanPid)
            }

            val token = existingCanonicalToken
                ?: previousEndpointToken
                ?: tokenGenerator()
            issuedTokensByPlayerId[cleanPid] = token
            return AuthoritativeRebindResult(
                playerId = cleanPid,
                sessionToken = token,
                replacedEndpointId = previousEndpointForCanonical?.takeIf { it != cleanEndpoint },
            )
        }
    }

    /**
     * Verifies that [endpointId] has completed authenticated HELLO and, if [claimedPlayerId]
     * is provided on a voice/ping payload, that it matches the endpoint's bound seat ID.
     * Never mutates any mapping.
     */
    fun verifyEndpointSender(endpointId: String, claimedPlayerId: String?): String? {
        val boundPid = endpointToPlayerId[endpointId] ?: return null
        if (!claimedPlayerId.isNullOrBlank() && claimedPlayerId != boundPid) {
            return null
        }
        return boundPid
    }

    fun playerForEndpoint(endpointId: String): String? = endpointToPlayerId[endpointId]

    fun endpointForPlayer(playerId: String): String? = playerIdToEndpoint[playerId]

    fun authenticatedEndpoints(): Set<String> = endpointToPlayerId.keys.toSet()

    private fun isReservedBotSeatId(playerId: String): Boolean {
        if (playerId in reservedBotPlayerIds) return true
        val lower = playerId.lowercase()
        return BOT_ID_PREFIXES.any { lower.startsWith(it) }
    }

    fun onEndpointDisconnected(endpointId: String): DisconnectResult {
        synchronized(lock) {
            val removedPid = endpointToPlayerId.remove(endpointId)
            val wasStaleReplacedEndpoint = removedPid != null && playerIdToEndpoint[removedPid] != endpointId
            if (removedPid != null && !wasStaleReplacedEndpoint) {
                playerIdToEndpoint.remove(removedPid, endpointId)
                // Keep the issued token on disconnect so an attacker cannot hijack the seat
                // while the player briefly drops; authentic reconnect proves ownership via
                // channel-bound HELLO_CHALLENGE and immediately rotates the token.
                // Explicit host kick revokes the token via revokePlayerToken().
            }
            return DisconnectResult(
                playerId = removedPid,
                wasStaleReplacedEndpoint = wasStaleReplacedEndpoint,
            )
        }
    }

    fun removeEndpoint(endpointId: String): String? {
        synchronized(lock) {
            val removedPid = endpointToPlayerId.remove(endpointId)
            if (removedPid != null) {
                playerIdToEndpoint.remove(removedPid, endpointId)
            }
            return removedPid
        }
    }

    /**
     * Revokes a host-kicked player's session token, unbinds any active endpoint, and blocks
     * the player ID from reclaiming or re-authenticating in this session.
     * Returns the previously bound endpointId if one was connected.
     */
    fun revokePlayerToken(playerId: String): String? {
        val cleanPid = playerId.trim().take(64)
        if (cleanPid.isBlank()) return null
        synchronized(lock) {
            revokedPlayerIds.add(cleanPid)
            allowedMatchHumanIds.remove(cleanPid)
            issuedTokensByPlayerId.remove(cleanPid)
            val endpointId = playerIdToEndpoint.remove(cleanPid)
            if (endpointId != null) {
                endpointToPlayerId.remove(endpointId, cleanPid)
            }
            return endpointId
        }
    }

    companion object {
        private val secureRandom = SecureRandom()
        private val hexChars = "0123456789abcdef".toCharArray()
        private val BOT_ID_PREFIXES = listOf(
            "bot_",
            "catan_bot_",
            "mono_bot_",
            "wingspan_bot_",
            "mars_bot_",
            "risk_bot_",
            "dow_bot_",
            "dow_nearby_bot_",
            "hokm_bot_",
            "shelem_bot_",
            "hearts_bot_",
            "haft_bot_",
            "hk_bot_",
            "powergrid_bot_",
            "powergrid_robot",
        )

        fun generateSecureSessionToken(): String {
            val bytes = ByteArray(16)
            secureRandom.nextBytes(bytes)
            val chars = CharArray(bytes.size * 2)
            for (i in bytes.indices) {
                val v = bytes[i].toInt() and 0xFF
                chars[i * 2] = hexChars[v ushr 4]
                chars[i * 2 + 1] = hexChars[v and 0x0F]
            }
            return String(chars)
        }

        fun computeTokenProof(
            sessionToken: String,
            challenge: String,
            gameId: String,
            playerId: String,
            channelBinding: String = "",
        ): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val cleanBinding = channelBinding.trim()
            val input = if (cleanBinding.isNotEmpty()) {
                "guildhall-nearby-proof-v2|$sessionToken|$challenge|$gameId|$playerId|$cleanBinding"
            } else {
                "guildhall-nearby-proof-v1|$sessionToken|$challenge|$gameId|$playerId"
            }
            val hash = digest.digest(input.toByteArray(StandardCharsets.UTF_8))
            val chars = CharArray(hash.size * 2)
            for (i in hash.indices) {
                val v = hash[i].toInt() and 0xFF
                chars[i * 2] = hexChars[v ushr 4]
                chars[i * 2 + 1] = hexChars[v and 0x0F]
            }
            return String(chars)
        }

        private fun constantTimeEquals(a: String?, b: String?): Boolean {
            if (a.isNullOrEmpty() || b.isNullOrEmpty()) return false
            return MessageDigest.isEqual(
                a.toByteArray(StandardCharsets.UTF_8),
                b.toByteArray(StandardCharsets.UTF_8),
            )
        }
    }
}
