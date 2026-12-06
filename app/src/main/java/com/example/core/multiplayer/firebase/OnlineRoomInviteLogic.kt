package com.example.core.multiplayer.firebase

import com.example.core.registry.GameCatalog
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Navigation target resolved immediately after accepting a room invite or joining a room.
 */
enum class PostInviteJoinDestination {
    OPEN_LOBBY,
    ENTER_MATCH,
    ROOM_UNAVAILABLE,
}

/**
 * Partition result separating active displayable rooms from zombie or empty rooms ready for deletion.
 */
data class OnlineRoomsCleanupPartition(
    val activeRooms: List<OnlineRoomSummary>,
    val unfinishedActiveRooms: List<OnlineRoomSummary>,
    val roomsToAutoDelete: List<OnlineRoomSummary>,
)

/**
 * Thread-safe single-flight gate preventing duplicate room creation, room joining, match launch,
 * or duplicate room invite dispatches from double-taps or concurrent screen mounts.
 */
class OnlineRoomOperationGate {
    private val roomCreateInFlight = AtomicBoolean(false)
    private val roomJoinInFlight = AtomicBoolean(false)
    private val matchStartInFlight = AtomicBoolean(false)
    private val inviteKeysInFlight = mutableSetOf<String>()

    /** Attempts to acquire the exclusive room-creation slot; returns false if one is active. */
    fun tryBeginRoomCreate(): Boolean = roomCreateInFlight.compareAndSet(false, true)

    /** Releases the room-creation slot after completion or failure. */
    fun endRoomCreate() {
        roomCreateInFlight.set(false)
    }

    /** Attempts to acquire the exclusive room-join slot; returns false if one is active. */
    fun tryBeginRoomJoin(): Boolean = roomJoinInFlight.compareAndSet(false, true)

    /** Releases the room-join slot after completion or failure. */
    fun endRoomJoin() {
        roomJoinInFlight.set(false)
    }

    /** Attempts to acquire the exclusive match-launch slot; returns false if one is active. */
    fun tryBeginMatchStart(): Boolean = matchStartInFlight.compareAndSet(false, true)

    /** Releases the match-launch slot after completion or failure. */
    fun endMatchStart() {
        matchStartInFlight.set(false)
    }

    /** Attempts to mark an invite dispatch for `(roomCode, recipientUid)` as in-flight. */
    fun tryBeginInvite(roomCode: String, recipientUid: String): Boolean {
        val cleanCode = roomCode.trim().uppercase()
        val cleanUid = recipientUid.trim()
        if (cleanCode.isEmpty() || cleanUid.isEmpty()) return false
        val key = "$cleanCode:$cleanUid"
        synchronized(inviteKeysInFlight) {
            return inviteKeysInFlight.add(key)
        }
    }

    /** Clears the in-flight invite marker for `(roomCode, recipientUid)`. */
    fun endInvite(roomCode: String, recipientUid: String) {
        val key = "${roomCode.trim().uppercase()}:${recipientUid.trim()}"
        synchronized(inviteKeysInFlight) {
            inviteKeysInFlight.remove(key)
        }
    }
}

/**
 * Pure planning helpers coordinating observer idempotency, invite recipient sanitation,
 * auto-open room triggers, and post-join navigation routing.
 */
object OnlineRoomInvitePlanner {

    /**
     * Returns true only when online Firestore listeners must be restarted.
     * Avoids tearing down an active room/lobby stream when an already signed-in screen mounts.
     */
    fun shouldRestartOnlineObservers(
        observedUid: String?,
        targetUid: String,
        isAlreadySignedIn: Boolean,
        isRoomsJobActive: Boolean,
        forceRestart: Boolean = false,
    ): Boolean {
        if (targetUid.isBlank()) return false
        if (forceRestart) return true
        return !(observedUid == targetUid && isAlreadySignedIn && isRoomsJobActive)
    }

    /** Maximum number of friends a host can invite in addition to themselves for [gameId]. */
    fun maxInviteesForGame(gameId: String): Int {
        val maxPlayers = GameCatalog.gameById(gameId)?.maxPlayers ?: 5
        return (maxPlayers - 1).coerceAtLeast(0)
    }

    /**
     * Filters blank UIDs, host UID, existing room members, and duplicates while clamping
     * recipients to the game's remaining non-host player capacity.
     */
    fun sanitizeInviteRecipients(
        gameId: String,
        hostUid: String,
        recipients: List<Pair<String, String>>,
        existingMemberUids: Collection<String> = emptyList(),
    ): List<Pair<String, String>> {
        val capacity = maxInviteesForGame(gameId)
        if (capacity <= 0) return emptyList()
        val excluded = existingMemberUids.toHashSet().apply { add(hostUid) }
        val seen = HashSet<String>()
        val result = ArrayList<Pair<String, String>>(minOf(capacity, recipients.size))
        for ((uid, name) in recipients) {
            val cleanUid = uid.trim()
            if (cleanUid.isEmpty() || cleanUid in excluded || !seen.add(cleanUid)) continue
            result.add(cleanUid to name.trim().ifBlank { "Guild Player" })
            if (result.size >= capacity) break
        }
        return result
    }

    /** Returns true when an active PENDING invite from [senderUid] to [recipientUid] for [roomCode] exists. */
    fun hasPendingOutgoingInvite(
        roomInvites: List<RoomInviteRecord>,
        senderUid: String,
        recipientUid: String,
        roomCode: String,
    ): Boolean {
        val cleanCode = roomCode.trim().uppercase()
        if (cleanCode.isEmpty() || senderUid.isBlank() || recipientUid.isBlank()) return false
        return roomInvites.any { invite ->
            invite.status == "PENDING" &&
                invite.senderUid == senderUid &&
                invite.recipientUid == recipientUid &&
                invite.roomCode.trim().uppercase() == cleanCode
        }
    }

    /** Maps a joined room snapshot to the appropriate destination for the invitee/member. */
    fun resolvePostInviteJoinDestination(room: OnlineRoomSummary): PostInviteJoinDestination {
        return when (room.status) {
            "LOBBY" -> PostInviteJoinDestination.OPEN_LOBBY
            "IN_PROGRESS" -> PostInviteJoinDestination.ENTER_MATCH
            else -> PostInviteJoinDestination.ROOM_UNAVAILABLE
        }
    }

    fun partitionRoomsForDisplayAndCleanup(
        rooms: List<OnlineRoomSummary>,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): OnlineRoomsCleanupPartition {
        val roomsToDelete = ArrayList<OnlineRoomSummary>()
        val active = ArrayList<OnlineRoomSummary>(rooms.size)
        for (room in rooms) {
            if (room.isReadyForAutoDestruction(nowEpochMs)) {
                roomsToDelete.add(room)
            } else {
                active.add(room)
            }
        }
        return OnlineRoomsCleanupPartition(
            activeRooms = active,
            unfinishedActiveRooms = active.filter { it.isUnfinished },
            roomsToAutoDelete = roomsToDelete,
        )
    }

    /**
     * Returns true when an invite-accept failure indicates the target room no longer exists
     * or can never be joined via an older lobby invite, so stale invite cards can auto-close.
     */
    fun shouldAutoDismissFailedInvite(error: Throwable?): Boolean {
        val msg = error?.message?.lowercase() ?: return false
        return "not found" in msg ||
            "already started" in msg ||
            "already finished" in msg ||
            "expired" in msg
    }

    /**
     * Determines whether Online Lounge should open [initialRoomCode] upon mounting/auth resolution.
     */
    fun shouldAutoOpenInitialRoom(
        initialRoomCode: String?,
        currentUid: String?,
        authCheckDone: Boolean,
        activeRoomCode: String?,
        loadedRoomCode: String?,
        alreadyTriggeredCode: String?,
    ): Boolean {
        if (!authCheckDone || currentUid.isNullOrBlank()) return false
        val code = initialRoomCode?.trim()?.uppercase()?.takeIf { it.length == 6 } ?: return false
        if (alreadyTriggeredCode == code) return false
        return activeRoomCode != code || loadedRoomCode != code
    }
}
