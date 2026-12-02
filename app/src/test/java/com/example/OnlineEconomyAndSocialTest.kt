package com.example

import com.example.core.missions.DailyCoinClaimRecord
import com.example.core.missions.DailyCoinSchedule
import com.example.core.multiplayer.firebase.FirestoreLeaderboardRepository
import com.example.core.multiplayer.firebase.LeaderboardEntry
import com.example.core.multiplayer.firebase.LeaderboardGameFilter
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.voice.FirestoreWalkieTransport
import com.example.core.voice.VoiceSignalPacket
import com.example.core.voice.WalkieVoiceFrame
import com.google.firebase.Timestamp
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class OnlineEconomyAndSocialTest {

    private fun utcEpochMs(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0, second: Int = 0): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, hour, minute, second)
        }.timeInMillis
    }

    @Test
    fun dailyCoinSchedule_sevenDayEscalatingLadderMatchesExactServerValues() {
        assertEquals(listOf(25, 40, 55, 75, 100, 125, 150), DailyCoinSchedule.REWARDS)
        assertEquals(25, DailyCoinSchedule.rewardForDay(1))
        assertEquals(40, DailyCoinSchedule.rewardForDay(2))
        assertEquals(55, DailyCoinSchedule.rewardForDay(3))
        assertEquals(75, DailyCoinSchedule.rewardForDay(4))
        assertEquals(100, DailyCoinSchedule.rewardForDay(5))
        assertEquals(125, DailyCoinSchedule.rewardForDay(6))
        assertEquals(150, DailyCoinSchedule.rewardForDay(7))
    }

    @Test
    fun dailyCoinSchedule_streakProgressionResetAndWrapAroundUtcDays() {
        val day1Ms = utcEpochMs(2026, 6, 10, 8, 30, 0)
        val day2Ms = utcEpochMs(2026, 6, 11, 0, 5, 0)
        val day4Ms = utcEpochMs(2026, 6, 13, 18, 0, 0)

        // Fresh player with no prior claims starts on Day 1 (25 coins)
        val fresh = DailyCoinSchedule.computeStatus(emptyList(), nowEpochMs = day1Ms)
        assertEquals("2026-06-10", fresh.todayUtcKey)
        assertFalse(fresh.claimedToday)
        assertTrue(fresh.canClaimToday)
        assertEquals(0, fresh.currentStreakDay)
        assertEquals(1, fresh.nextClaimDay)
        assertEquals(25, fresh.nextClaimCoins)

        // After claiming Day 1 today, cannot claim again today; tomorrow will be Day 2 (40 coins)
        val day1Claim = DailyCoinClaimRecord(
            id = "2026-06-10",
            userId = "u1",
            utcDayKey = "2026-06-10",
            streakDay = 1,
            coinsAwarded = 25,
        )
        val afterDay1 = DailyCoinSchedule.computeStatus(listOf(day1Claim), nowEpochMs = day1Ms)
        assertTrue(afterDay1.claimedToday)
        assertFalse(afterDay1.canClaimToday)
        assertEquals(1, afterDay1.currentStreakDay)
        assertEquals(2, afterDay1.nextClaimDay)
        assertEquals(40, afterDay1.nextClaimCoins)

        // Next UTC day: streak continues to Day 2 (40 coins)
        val onDay2 = DailyCoinSchedule.computeStatus(listOf(day1Claim), nowEpochMs = day2Ms)
        assertFalse(onDay2.claimedToday)
        assertTrue(onDay2.canClaimToday)
        assertEquals(1, onDay2.currentStreakDay)
        assertEquals(2, onDay2.nextClaimDay)
        assertEquals(40, onDay2.nextClaimCoins)

        // Missed a UTC day (jumped to June 13): streak resets back to Day 1 (25 coins)
        val missedDay = DailyCoinSchedule.computeStatus(listOf(day1Claim), nowEpochMs = day4Ms)
        assertFalse(missedDay.claimedToday)
        assertEquals(0, missedDay.currentStreakDay)
        assertEquals(1, missedDay.nextClaimDay)
        assertEquals(25, missedDay.nextClaimCoins)

        // Day 7 yesterday wraps cleanly to Day 1 (25 coins) today
        val day7Yesterday = DailyCoinClaimRecord(
            id = "2026-06-10",
            userId = "u1",
            utcDayKey = "2026-06-10",
            streakDay = 7,
            coinsAwarded = 150,
        )
        val wrapped = DailyCoinSchedule.computeStatus(listOf(day7Yesterday), nowEpochMs = day2Ms)
        assertFalse(wrapped.claimedToday)
        assertEquals(7, wrapped.currentStreakDay)
        assertEquals(1, wrapped.nextClaimDay)
        assertEquals(25, wrapped.nextClaimCoins)
    }

    @Test
    fun dailyCoinSchedule_utcMidnightCountdownFormatting() {
        val lateUtcMs = utcEpochMs(2026, 6, 10, 23, 58, 30)
        assertEquals(90L, DailyCoinSchedule.secondsUntilNextUtcMidnight(lateUtcMs))
        assertEquals("00:01:30 UTC", DailyCoinSchedule.formatCountdownToNextUtcDay(lateUtcMs))
        assertEquals("2026-02-28", DailyCoinSchedule.previousUtcDayKey("2026-03-01"))
    }

    @Test
    fun onlineRoomSummary_emptyFor90SecondsAutoDestroyGuard() {
        val nowMs = 1_750_000_000_000L
        val emptyAt89s = Timestamp((nowMs - 89_000L) / 1000L, 0)
        val emptyAt90s = Timestamp((nowMs - 90_000L) / 1000L, 0)
        val emptyAt95s = Timestamp((nowMs - 95_000L) / 1000L, 0)

        // Active player present -> never ready for auto-destroy, no empty countdown
        val activeRoom = OnlineRoomSummary(
            roomCode = "ABC123",
            status = "IN_PROGRESS",
            activeMemberUids = listOf("uid1"),
            emptySince = null,
        )
        assertTrue(activeRoom.isUnfinished)
        assertNull(activeRoom.remainingEmptySeconds(nowMs))
        assertFalse(activeRoom.isReadyForEmptyDestruction(nowMs))

        // Empty for 89s -> 1 second remaining, NOT ready for destruction
        val room89 = activeRoom.copy(activeMemberUids = emptyList(), emptySince = emptyAt89s)
        assertEquals(1L, room89.remainingEmptySeconds(nowMs))
        assertFalse(room89.isReadyForEmptyDestruction(nowMs))

        // Empty for 90s+ -> 0 seconds remaining, READY for automatic destruction
        val room90 = activeRoom.copy(activeMemberUids = emptyList(), emptySince = emptyAt90s)
        assertEquals(0L, room90.remainingEmptySeconds(nowMs))
        assertTrue(room90.isReadyForEmptyDestruction(nowMs))

        val room95 = activeRoom.copy(activeMemberUids = emptyList(), emptySince = emptyAt95s)
        assertTrue(room95.isReadyForEmptyDestruction(nowMs))

        // Finished match is not unfinished
        val finishedRoom = activeRoom.copy(status = "FINISHED")
        assertFalse(finishedRoom.isUnfinished)
    }

    @Test
    fun firestoreWalkieTransport_frameBatchAndSignalRoundTrip() {
        val f1 = WalkieVoiceFrame(
            isPrivate = false,
            senderPlayerId = "uid_alpha",
            targetPlayerId = null,
            sequence = 12,
            predictor = 420,
            stepIndex = 14,
            adpcmPayload = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8),
        )
        val f2 = WalkieVoiceFrame(
            isPrivate = true,
            senderPlayerId = "uid_alpha",
            targetPlayerId = "uid_beta",
            sequence = 13,
            predictor = -310,
            stepIndex = 22,
            adpcmPayload = byteArrayOf(9, 10, 11, 12),
        )

        val encoded = FirestoreWalkieTransport.encodeFrameBatch(listOf(f1, f2))
        val decoded = FirestoreWalkieTransport.decodeFrameBatch(encoded)
        assertEquals(2, decoded.size)
        assertEquals(f1.senderPlayerId, decoded[0].senderPlayerId)
        assertEquals(f1.sequence, decoded[0].sequence)
        assertArrayEquals(f1.adpcmPayload, decoded[0].adpcmPayload)
        assertTrue(decoded[1].isPrivate)
        assertEquals("uid_beta", decoded[1].targetPlayerId)
        assertArrayEquals(f2.adpcmPayload, decoded[1].adpcmPayload)

        val signal = VoiceSignalPacket(
            signalType = "CALL_RING",
            fromPlayerId = "uid_alpha",
            fromName = "Commander",
            fromAvatarId = 7,
            toPlayerId = "uid_beta",
            timestampMs = 123456789L,
        )
        val signalJson = FirestoreWalkieTransport.encodeSignalJson(signal)
        val decodedSignal = FirestoreWalkieTransport.decodeSignalJson(signalJson)
        assertNotNull(decodedSignal)
        assertEquals(signal.signalType, decodedSignal!!.signalType)
        assertEquals(signal.fromPlayerId, decodedSignal.fromPlayerId)
        assertEquals(signal.fromName, decodedSignal.fromName)
        assertEquals(signal.fromAvatarId, decodedSignal.fromAvatarId)
        assertEquals(signal.toPlayerId, decodedSignal.toPlayerId)
        assertEquals(signal.timestampMs, decodedSignal.timestampMs)
    }

    @Test
    fun leaderboardRatingPoints_respectsServerRuleBoundsAndWinRate() {
        for (players in 2..6) {
            val winPts = FirestoreLeaderboardRepository.calculateOnlineRatingPoints(
                won = true,
                playerCount = players,
                rank = 1,
            )
            assertTrue("Win points $winPts must be in 0..150", winPts in 0..150)
            val lossPts = FirestoreLeaderboardRepository.calculateOnlineRatingPoints(
                won = false,
                playerCount = players,
                rank = players,
            )
            assertTrue("Loss points $lossPts must be in 0..150", lossPts in 0..150)
            assertTrue("Winning should award more points than losing", winPts > lossPts)
        }

        val entry = LeaderboardEntry(
            uid = "u1",
            totalOnlineWins = 7,
            totalOnlineMatches = 10,
            ratingPoints = 820,
            riskWins = 4,
            riskMatches = 5,
            riskPoints = 500,
            chinatownWins = 3,
            chinatownMatches = 5,
            chinatownPoints = 320,
        )
        assertEquals(70, entry.winRatePercent(LeaderboardGameFilter.ALL))
        assertEquals(80, entry.winRatePercent(LeaderboardGameFilter.RISK))
        assertEquals(60, entry.winRatePercent(LeaderboardGameFilter.CHINATOWN))
    }
}
