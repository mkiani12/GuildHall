package com.example

import com.example.core.multiplayer.firebase.OnlineRoomInvitePlanner
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.firebase.RoomInviteRecord
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

/**
 * Unit tests verifying 1-hour inactivity expiration for zombie online matches & room invites,
 * safe room partitioning, and coexistence with the 90-second empty-room auto-destruction timer.
 */
class OnlineRoomAutoCleanupTest {

    private fun tsAt(epochMs: Long): Timestamp = Timestamp(Date(epochMs))

    @Test
    fun `roomInactivityExpirationTriggersAtExactlyOneHourWithCreatedAtFallback`() {
        val nowMs = 1_800_000_000_000L
        val oneHourMs = OnlineRoomSummary.INACTIVE_ROOM_AUTO_DESTROY_MS

        // Missing timestamps -> fail-safe false (never prematurely delete freshly initialized local objects)
        val noTimestampRoom = OnlineRoomSummary(roomCode = "ROOM00", status = "IN_PROGRESS")
        assertFalse(noTimestampRoom.isInactiveExpired(nowMs))
        assertFalse(noTimestampRoom.isReadyForAutoDestruction(nowMs))
        assertNull(noTimestampRoom.remainingInactivitySeconds(nowMs))

        // 59m59s idle -> NOT expired yet
        val almostExpired = OnlineRoomSummary(
            roomCode = "ROOM59",
            status = "IN_PROGRESS",
            activeMemberUids = listOf("u1", "u2"),
            updatedAt = tsAt(nowMs - oneHourMs + 1_000L),
        )
        assertFalse(almostExpired.isInactiveExpired(nowMs))
        assertFalse(almostExpired.isReadyForAutoDestruction(nowMs))
        assertEquals(1L, almostExpired.remainingInactivitySeconds(nowMs))

        // Exactly 60m00s idle -> EXPIRED even if ghost activeMemberUids remain
        val exactExpired = almostExpired.copy(
            roomCode = "ROOM60",
            updatedAt = tsAt(nowMs - oneHourMs),
        )
        assertTrue(exactExpired.isInactiveExpired(nowMs))
        assertTrue(exactExpired.isReadyForAutoDestruction(nowMs))
        assertEquals(0L, exactExpired.remainingInactivitySeconds(nowMs))

        // Falls back cleanly to createdAt when updatedAt is null
        val createdAtOnlyZombie = OnlineRoomSummary(
            roomCode = "ZOMBIE",
            status = "LOBBY",
            activeMemberUids = listOf("u1"),
            createdAt = tsAt(nowMs - oneHourMs - 5_000L),
            updatedAt = null,
        )
        assertTrue(createdAtOnlyZombie.isInactiveExpired(nowMs))
        assertTrue(createdAtOnlyZombie.isReadyForAutoDestruction(nowMs))
    }

    @Test
    fun `partitionRoomsForDisplayAndCleanupRemovesZombieAndEmptyRoomsFromActiveLists`() {
        val nowMs = 1_800_000_000_000L
        val activeLobby = OnlineRoomSummary(
            roomCode = "LOBBY1",
            status = "LOBBY",
            activeMemberUids = listOf("u1"),
            updatedAt = tsAt(nowMs - 5 * 60_000L),
        )
        val activeMatch = OnlineRoomSummary(
            roomCode = "LIVE01",
            status = "IN_PROGRESS",
            activeMemberUids = listOf("u1", "u2"),
            updatedAt = tsAt(nowMs - 20 * 60_000L),
        )
        val freshFinished = OnlineRoomSummary(
            roomCode = "DONE01",
            status = "FINISHED",
            activeMemberUids = emptyList(),
            updatedAt = tsAt(nowMs - 10 * 60_000L),
        )
        val emptyExpired = OnlineRoomSummary(
            roomCode = "EMPT90",
            status = "IN_PROGRESS",
            activeMemberUids = emptyList(),
            emptySince = tsAt(nowMs - 95_000L),
            updatedAt = tsAt(nowMs - 95_000L),
        )
        val zombieInProgress = OnlineRoomSummary(
            roomCode = "ZOMB01",
            status = "IN_PROGRESS",
            activeMemberUids = listOf("u1", "u2"),
            updatedAt = tsAt(nowMs - 75 * 60_000L),
        )
        val zombieFinished = OnlineRoomSummary(
            roomCode = "ZOMB02",
            status = "FINISHED",
            activeMemberUids = emptyList(),
            updatedAt = tsAt(nowMs - 90 * 60_000L),
        )

        val partition = OnlineRoomInvitePlanner.partitionRoomsForDisplayAndCleanup(
            rooms = listOf(
                activeLobby,
                activeMatch,
                freshFinished,
                emptyExpired,
                zombieInProgress,
                zombieFinished,
            ),
            nowEpochMs = nowMs,
        )

        assertEquals(listOf("LOBBY1", "LIVE01", "DONE01"), partition.activeRooms.map { it.roomCode })
        assertEquals(listOf("LOBBY1", "LIVE01"), partition.unfinishedActiveRooms.map { it.roomCode })
        assertEquals(listOf("EMPT90", "ZOMB01", "ZOMB02"), partition.roomsToAutoDelete.map { it.roomCode })
    }

    @Test
    fun `roomInviteExpirationAndFailedInviteDismissalHandleOneHourInactivity`() {
        val nowMs = 1_800_000_000_000L
        val oneHourMs = OnlineRoomSummary.INACTIVE_ROOM_AUTO_DESTROY_MS

        val freshInvite = RoomInviteRecord(
            id = "inv_1",
            roomCode = "LIVE01",
            createdAt = tsAt(nowMs - 30 * 60_000L),
        )
        val expiredInvite = RoomInviteRecord(
            id = "inv_2",
            roomCode = "ZOMB01",
            createdAt = tsAt(nowMs - oneHourMs - 1_000L),
        )

        assertFalse(freshInvite.isExpired(nowMs))
        assertTrue(expiredInvite.isExpired(nowMs))
        assertTrue(
            OnlineRoomInvitePlanner.shouldAutoDismissFailedInvite(
                IllegalStateException("Room ZOMB01 expired after 1 hour of inactivity."),
            ),
        )
    }

    @Test
    fun `remainingInactivitySecondsAndEmptyCountdownCoexistCleanly`() {
        val nowMs = 1_800_000_000_000L
        val idleMatch = OnlineRoomSummary(
            roomCode = "IDLE10",
            status = "IN_PROGRESS",
            activeMemberUids = listOf("u1"),
            emptySince = null,
            updatedAt = tsAt(nowMs - 50 * 60_000L),
        )
        assertNull(idleMatch.remainingEmptySeconds(nowMs))
        assertEquals(10 * 60L, idleMatch.remainingInactivitySeconds(nowMs))

        val finishedRoom = idleMatch.copy(status = "FINISHED")
        assertNull(finishedRoom.remainingInactivitySeconds(nowMs))
    }
}
