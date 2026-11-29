package com.example

import com.example.core.missions.DailyMissionCatalog
import com.example.core.missions.DailyMissionManager
import com.example.core.missions.DailyMissionProgress
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.MissionEvent
import com.example.core.registry.GameCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyMissionsCloudLogicTest {

    @Test
    fun `cross-bundle all_games missions progress from any game in GuildHall`() {
        val dayKey = "2026-11-29"
        val initial = DailyMissionsState(
            dayKey = dayKey,
            missions = listOf(
                DailyMissionProgress("gh_play_any_game", progress = 0, claimed = false),
                DailyMissionProgress("gh_win_any_game", progress = 0, claimed = false),
                DailyMissionProgress("ct_win_1_match", progress = 0, claimed = false),
            ),
        )

        // Simulate finishing & winning a future game in the GuildHall bundle (not Chinatown)
        val afterFutureGameWin = DailyMissionManager.applyEvent(
            state = initial,
            event = MissionEvent.MatchFinished(
                gameId = "future_card_duel",
                won = true,
                completedMonopolies = 0,
            ),
            dayKey = dayKey,
        )

        assertEquals(2, afterFutureGameWin.newlyCompletedTemplates.size)
        assertEquals(1, afterFutureGameWin.updatedState.missions[0].progress) // gh_play_any_game
        assertEquals(1, afterFutureGameWin.updatedState.missions[1].progress) // gh_win_any_game
        assertEquals(0, afterFutureGameWin.updatedState.missions[2].progress) // ct_win_1_match unchanged

        // Finishing Chinatown progresses the Chinatown-specific mission
        val afterChinatownWin = DailyMissionManager.applyEvent(
            state = afterFutureGameWin.updatedState,
            event = MissionEvent.MatchFinished(
                gameId = GameCatalog.CHINATOWN_ID,
                won = true,
                completedMonopolies = 1,
            ),
            dayKey = dayKey,
        )
        assertEquals(1, afterChinatownWin.updatedState.missions[2].progress)
    }

    @Test
    fun `mergeStates combines offline local progress and Firestore remote progress without losing coins or claims`() {
        val dayKey = "2026-11-29"
        val local = DailyMissionsState(
            dayKey = dayKey,
            rerollCount = 1,
            missions = listOf(
                DailyMissionProgress("gh_play_any_game", progress = 1, claimed = true),
                DailyMissionProgress("ct_build_4_shops", progress = 4, claimed = false),
                DailyMissionProgress("ct_win_1_match", progress = 0, claimed = false),
            ),
            guildCoins = 275,
            totalMissionsCompleted = 4,
            dailyBonusClaimed = false,
            streakDays = 2,
            lastCompletedDayKey = "2026-11-28",
        )
        val remote = DailyMissionsState(
            dayKey = dayKey,
            rerollCount = 0,
            missions = listOf(
                DailyMissionProgress("gh_play_any_game", progress = 1, claimed = false),
                DailyMissionProgress("ct_build_4_shops", progress = 2, claimed = false),
                DailyMissionProgress("ct_win_1_match", progress = 1, claimed = true),
            ),
            guildCoins = 360,
            totalMissionsCompleted = 5,
            dailyBonusClaimed = false,
            streakDays = 3,
            lastCompletedDayKey = "2026-11-28",
        )

        val merged = DailyMissionManager.mergeStates(local = local, remote = remote, dayKey = dayKey)
        assertEquals(360, merged.guildCoins)
        assertEquals(5, merged.totalMissionsCompleted)
        assertEquals(3, merged.streakDays)
        assertEquals(1, merged.rerollCount)
        assertTrue(merged.missions.first { it.templateId == "gh_play_any_game" }.claimed)
        assertEquals(4, merged.missions.first { it.templateId == "ct_build_4_shops" }.progress)
        assertTrue(merged.missions.first { it.templateId == "ct_win_1_match" }.claimed)
        assertTrue(DailyMissionCatalog.all.any { it.gameId == DailyMissionCatalog.ANY_GAME_ID })
    }

    @Test
    fun `daily streak tracks consecutive days with at least one completed mission and resets on missed day`() {
        // Calendar boundary checks
        assertEquals("2026-12-31", DailyMissionManager.previousDayKey("2027-01-01"))
        assertEquals("2024-02-29", DailyMissionManager.previousDayKey("2024-03-01"))

        val day1 = "2026-11-29"
        val day2 = "2026-11-30"
        val day4 = "2026-12-02" // skipped 2026-12-01

        val day1Start = DailyMissionsState(
            dayKey = day1,
            missions = listOf(
                DailyMissionProgress("gh_play_any_game", progress = 0, claimed = false),
                DailyMissionProgress("ct_build_4_shops", progress = 0, claimed = false),
                DailyMissionProgress("ct_win_1_match", progress = 0, claimed = false),
            ),
        )

        // Day 1: Completing first mission ignites 1-day streak
        val afterFirstMission = DailyMissionManager.applyEvent(
            state = day1Start,
            event = MissionEvent.MatchFinished(gameId = GameCatalog.CHINATOWN_ID, won = false, completedMonopolies = 0),
            dayKey = day1,
        ).updatedState
        assertEquals(1, afterFirstMission.streakDays)
        assertEquals(day1, afterFirstMission.lastCompletedDayKey)
        assertEquals(1, afterFirstMission.effectiveStreakDays(day1))
        assertTrue(afterFirstMission.isStreakActiveToday(day1))

        // Day 1: Completing a second mission on the same day does not double-count
        val afterSecondMissionSameDay = DailyMissionManager.applyEvent(
            state = afterFirstMission,
            event = MissionEvent.ShopPlaced(count = 4),
            dayKey = day1,
        ).updatedState
        assertEquals(1, afterSecondMissionSameDay.streakDays)
        assertEquals(day1, afterSecondMissionSameDay.lastCompletedDayKey)

        // Day 2 morning (before completing any mission): streak stays alive & marked at-risk
        val day2Morning = DailyMissionManager.ensureDailyMissions(
            state = afterSecondMissionSameDay,
            dayKey = day2,
            seed = 1234L,
        ).copy(
            missions = listOf(
                DailyMissionProgress("gh_play_any_game", progress = 0, claimed = false),
                DailyMissionProgress("ct_build_4_shops", progress = 0, claimed = false),
                DailyMissionProgress("ct_win_1_match", progress = 0, claimed = false),
            ),
        )
        assertEquals(1, day2Morning.effectiveStreakDays(day2))
        assertTrue(day2Morning.isStreakAtRiskToday(day2))

        // Day 2: Completing at least 1 mission extends consecutive streak to 2 days
        val day2Completed = DailyMissionManager.applyEvent(
            state = day2Morning,
            event = MissionEvent.MatchFinished(gameId = GameCatalog.CHINATOWN_ID, won = true, completedMonopolies = 0),
            dayKey = day2,
        ).updatedState
        assertEquals(2, day2Completed.streakDays)
        assertEquals(day2, day2Completed.lastCompletedDayKey)
        assertTrue(day2Completed.isStreakActiveToday(day2))

        // Day 4 (missed 2026-12-01): streak expires to 0 on rollover, then restarts at 1 on completion
        val day4Rolled = DailyMissionManager.ensureDailyMissions(
            state = day2Completed,
            dayKey = day4,
            seed = 5678L,
        ).copy(
            missions = listOf(
                DailyMissionProgress("gh_play_any_game", progress = 0, claimed = false),
                DailyMissionProgress("ct_build_4_shops", progress = 0, claimed = false),
                DailyMissionProgress("ct_win_1_match", progress = 0, claimed = false),
            ),
        )
        assertEquals(0, day4Rolled.streakDays)
        assertEquals(0, day4Rolled.effectiveStreakDays(day4))

        val day4Restarted = DailyMissionManager.applyEvent(
            state = day4Rolled,
            event = MissionEvent.MatchFinished(gameId = GameCatalog.CHINATOWN_ID, won = false, completedMonopolies = 0),
            dayKey = day4,
        ).updatedState
        assertEquals(1, day4Restarted.streakDays)
        assertEquals(day4, day4Restarted.lastCompletedDayKey)
        assertTrue(day4Restarted.isStreakActiveToday(day4))
    }
}
