package com.example.core.multiplayer.nearby

import com.example.core.multiplayer.model.LobbySeat
import com.example.core.profile.PlayerNameUtils

/**
 * Pure, testable seat reconciliation & deduplication rules for Nearby Local multiplayer
 * (both Lobby pre-match seating and Live-Match reconnect reclamation).
 */
object NearbySeatReconciler {

    fun deduplicateLobbySeats(seats: List<LobbySeat>): List<LobbySeat> =
        PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.name },
            fallbackPrefix = "Player",
            updater = { seat, finalName -> seat.copy(name = finalName) },
        )

    data class LiveSeatCandidate(
        val playerId: String,
        val name: String,
        val avatarId: Int,
        val isHost: Boolean,
        val isBot: Boolean,
        val isOriginalHumanSeat: Boolean,
        val isDisconnected: Boolean,
        val isEliminated: Boolean,
    )

    sealed interface LiveReconnectMatch {
        /** Incoming player matched their exact existing seat (by persistent ID or disconnected name fallback). */
        data class Reclaimed(val canonicalPlayerId: String, val reassignedId: Boolean) : LiveReconnectMatch

        /** Incoming player does not own any seat in the live match and must NOT be added as a duplicate. */
        data object RejectedAlreadyInProgress : LiveReconnectMatch
    }

    /**
     * Upserts a guest into the pre-match [currentSeats] roster without ever duplicating a player.
     * Matches by persistent `playerId` first; if an existing non-host disconnected/stale entry
     * shares the exact same ID, it updates name/avatar in-place.
     */
    fun upsertLobbySeat(
        currentSeats: List<LobbySeat>,
        incomingPlayerId: String,
        incomingName: String,
        incomingAvatarId: Int,
        maxPlayers: Int,
        incomingOnlineUid: String? = null,
    ): List<LobbySeat> {
        val cleanName = incomingName.trim().ifBlank { "Player" }.take(24)
        val cleanOnlineUid = incomingOnlineUid?.trim()?.takeIf { it.isNotBlank() }?.take(128)
        val existingIdx = currentSeats.indexOfFirst { it.id == incomingPlayerId }
        if (existingIdx >= 0) {
            val existing = currentSeats[existingIdx]
            return deduplicateLobbySeats(
                currentSeats.toMutableList().apply {
                    this[existingIdx] = existing.copy(
                        name = cleanName,
                        avatarId = incomingAvatarId,
                        ready = true,
                        onlineUid = cleanOnlineUid ?: existing.onlineUid,
                    )
                },
            )
        }
        if (currentSeats.size >= maxPlayers) return deduplicateLobbySeats(currentSeats)
        val usedColors = currentSeats.map { it.colorIndex }.toSet()
        val nextColor = (0 until maxPlayers).firstOrNull { it !in usedColors } ?: (currentSeats.size % maxPlayers)
        return deduplicateLobbySeats(
            currentSeats + LobbySeat(
                id = incomingPlayerId,
                name = cleanName,
                colorIndex = nextColor,
                ready = true,
                host = false,
                avatarId = incomingAvatarId,
                onlineUid = cleanOnlineUid,
            ),
        )
    }

    /**
     * Matches a reconnecting guest's HELLO packet against the active match's existing seats.
     *
     * Priority:
     * 1. Exact persistent `playerId` match (always authoritative; never duplicates).
     * 2. Fallback match (e.g. if guest cleared app data / switched device): matches a non-host,
     *    non-eliminated seat that is currently disconnected or temporarily bot-controlled with the
     *    same case-insensitive display name (preferring exact avatarId match if multiple share a name).
     * 3. Otherwise rejects the late join so strangers can NEVER create duplicate seats mid-match.
     */
    fun resolveLiveMatchReconnect(
        seats: List<LiveSeatCandidate>,
        incomingPlayerId: String,
        incomingName: String,
        incomingAvatarId: Int,
    ): LiveReconnectMatch {
        // 1. Primary: exact persistent device playerId match (never allow claiming a pure bot seat)
        val exact = seats.firstOrNull {
            it.playerId == incomingPlayerId &&
                !it.isHost &&
                (!it.isBot || it.isOriginalHumanSeat)
        }
        if (exact != null) {
            return LiveReconnectMatch.Reclaimed(
                canonicalPlayerId = exact.playerId,
                reassignedId = false,
            )
        }

        // 2. Fallback: disconnected or bot-replaced original-human seat matching normalized name
        val normName = incomingName.trim().lowercase()
        if (normName.isNotEmpty()) {
            val reclaimable = seats.filter { seat ->
                !seat.isHost &&
                    !seat.isEliminated &&
                    (seat.isDisconnected || (seat.isBot && seat.isOriginalHumanSeat)) &&
                    seat.name.trim().lowercase() == normName
            }
            val bestMatch = reclaimable.firstOrNull { it.avatarId == incomingAvatarId }
                ?: reclaimable.singleOrNull()
            if (bestMatch != null) {
                return LiveReconnectMatch.Reclaimed(
                    canonicalPlayerId = bestMatch.playerId,
                    reassignedId = bestMatch.playerId != incomingPlayerId,
                )
            }
        }

        return LiveReconnectMatch.RejectedAlreadyInProgress
    }
}
