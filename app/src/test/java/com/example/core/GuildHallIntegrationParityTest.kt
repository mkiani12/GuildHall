package com.example.core

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.PersianStrings
import com.example.core.missions.DailyMissionCatalog
import com.example.core.missions.DailyMissionManager
import com.example.core.missions.DailyMissionProgress
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.registry.GameCatalog
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowBotActionKind
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowPacingDirector
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionOutcome
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuildHallIntegrationParityTest {

    @Test
    fun deadOfWinterDailyMissionsTrackLiveGameplayAndCompletion() {
        val day = "2026-12-13"
        val initial = DailyMissionsState(
            dayKey = day,
            missions = listOf(
                DailyMissionProgress("dow_eliminate_4_zombies"),
                DailyMissionProgress("dow_scavenge_4_supplies"),
                DailyMissionProgress("dow_contribute_3_crisis"),
            ),
        )

        val step1 = DailyMissionManager.applyEvent(initial, MissionEvent.DowZombiesEliminated(count = 4), day)
        assertEquals(listOf("dow_eliminate_4_zombies"), step1.newlyCompletedTemplates.map { it.id })

        val step2 = DailyMissionManager.applyEvent(step1.updatedState, MissionEvent.DowSuppliesScavenged(count = 4), day)
        assertEquals(listOf("dow_scavenge_4_supplies"), step2.newlyCompletedTemplates.map { it.id })

        val step3 = DailyMissionManager.applyEvent(step2.updatedState, MissionEvent.DowCrisisContributed(count = 3), day)
        assertEquals(listOf("dow_contribute_3_crisis"), step3.newlyCompletedTemplates.map { it.id })
        assertEquals(3, step3.updatedState.readyToClaimCount)
    }

    @Test
    fun shelemDailyMissionsTrackTricksContractsAndMatchWins() {
        val day = "2026-12-13"
        val initial = DailyMissionsState(
            dayKey = day,
            missions = listOf(
                DailyMissionProgress("shelem_win_6_tricks"),
                DailyMissionProgress("shelem_fulfill_2_contracts"),
                DailyMissionProgress("shelem_win_1_match"),
            ),
        )

        val afterTricks = DailyMissionManager.applyEvent(initial, MissionEvent.ShelemTricksWon(count = 6), day)
        assertEquals(listOf("shelem_win_6_tricks"), afterTricks.newlyCompletedTemplates.map { it.id })

        val afterContracts = DailyMissionManager.applyEvent(
            afterTricks.updatedState,
            MissionEvent.ShelemContractFulfilled(count = 2),
            day,
        )
        assertEquals(listOf("shelem_fulfill_2_contracts"), afterContracts.newlyCompletedTemplates.map { it.id })

        val afterWin = DailyMissionManager.applyEvent(
            afterContracts.updatedState,
            MissionEvent.MatchFinished(gameId = GameCatalog.SHELEM_ID, won = true, completedMonopolies = 0),
            day,
        )
        assertEquals(listOf("shelem_win_1_match"), afterWin.newlyCompletedTemplates.map { it.id })
        assertTrue(DailyMissionCatalog.all.any { it.gameId == GameCatalog.SHELEM_ID })
        assertTrue(DailyMissionCatalog.all.any { it.gameId == GameCatalog.DEAD_OF_WINTER_ID })
    }

    @Test
    fun matchHistoryFormattersUseNativeMetricsForAllBundleGames() {
        assertEquals("4 zombies", EnglishStrings.matchHistorySubtext(GameCatalog.DEAD_OF_WINTER_ID, 4))
        assertEquals("5000 pts", EnglishStrings.matchHistoryScoreHeadline(GameCatalog.DEAD_OF_WINTER_ID, 4, 5000))
        assertEquals("Shelem Table", EnglishStrings.matchHistorySubtext(GameCatalog.SHELEM_ID, 0))
        assertEquals("1165 pts", EnglishStrings.matchHistoryScoreHeadline(GameCatalog.SHELEM_ID, 0, 1165))
        assertEquals("Hokm Table", EnglishStrings.matchHistorySubtext(GameCatalog.HOKM_ID, 0))
        assertEquals("7 pts", EnglishStrings.matchHistoryScoreHeadline(GameCatalog.HOKM_ID, 0, 7))
        assertEquals("Hearts Table", EnglishStrings.matchHistorySubtext(GameCatalog.HEARTS_ID, 0))
        assertEquals("Haft Khabis", EnglishStrings.matchHistorySubtext(GameCatalog.HAFT_KHABIS_ID, 0))
        assertEquals("Atlantic City Board", EnglishStrings.matchHistorySubtext(GameCatalog.MONOPOLY_ID, 2))
        assertTrue(EnglishStrings.matchHistoryScoreHeadline(GameCatalog.MONOPOLY_ID, 2, 3450).contains("$3,450"))
        assertTrue(PersianStrings.matchHistorySubtext(GameCatalog.MONOPOLY_ID, 2).contains("آتلانتیک"))
        assertTrue(EnglishStrings.matchHistorySubtext(GameCatalog.CATAN_ID, 3).contains("Catan Island"))
        assertTrue(EnglishStrings.matchHistoryScoreHeadline(GameCatalog.CATAN_ID, 3, 10).contains("10"))
        assertTrue(PersianStrings.matchHistorySubtext(GameCatalog.CATAN_ID, 3).contains("کاتان"))
        assertFalse(PersianStrings.matchHistoryScoreHeadline(GameCatalog.CATAN_ID, 3, 10).contains("$"))

        // Verify Persian localization also never leaks Chinatown USD or shops
        assertFalse(PersianStrings.matchHistoryScoreHeadline(GameCatalog.SHELEM_ID, 0, 1165).contains("$"))
        assertFalse(PersianStrings.matchHistoryScoreHeadline(GameCatalog.DEAD_OF_WINTER_ID, 3, 4500).contains("$"))
        assertTrue(PersianStrings.matchHistorySubtext(GameCatalog.DEAD_OF_WINTER_ID, 3).contains("زامبی"))
        assertTrue(PersianStrings.matchHistorySubtext(GameCatalog.SHELEM_ID, 0).contains("شلم"))
    }

    @Test
    fun dowPacingDirectorSupportsRemoteHumanAndSyncedStateBeats() {
        val state = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1, isBot = false),
            ),
            mode = GameMode.ONLINE,
            settings = DowGameSettings(randomSeed = 42L, crossroadsEnabled = false),
            sessionId = "dow_remote_beat_test",
        )
        val actor = requireNotNull(state.activePlayer())
        val viewer = state.players.first { it.id != actor.id }
        val surv = actor.survivors.first()
        val moveAction = DowAction(
            actionType = DowActionTypes.MOVE,
            senderId = actor.id,
            survivorId = surv.instanceId,
            destinationId = DowBoard.GROCERY,
        )
        val movedState = state.copy(
            revision = state.revision + 1,
            players = state.players.map { player ->
                if (player.id == actor.id) {
                    player.copy(
                        survivors = player.survivors.map { s ->
                            if (s.instanceId == surv.instanceId) s.copy(locationId = DowBoard.GROCERY) else s
                        },
                    )
                } else {
                    player
                }
            },
        )

        // Default call ignores human actors to preserve legacy contract
        assertNull(DowPacingDirector.extractBotActionBeat(state, moveAction, DowActionOutcome(movedState)))

        // With allowRemoteHuman = true, remote opponent moves emit a non-bot Frosted Stage beat
        val remoteBeat = DowPacingDirector.extractBotActionBeat(
            previous = state,
            action = moveAction,
            outcome = DowActionOutcome(movedState),
            token = 99L,
            allowRemoteHuman = true,
        )
        assertNotNull(remoteBeat)
        assertEquals(DowBotActionKind.MOVE, remoteBeat?.kind)
        assertEquals(false, remoteBeat?.actorIsBot)
        assertEquals(DowBoard.GROCERY, remoteBeat?.destinationLocationId)

        // Non-host Online/Nearby client diffing state snapshots also produces a MOVE beat for viewer watching actor
        val syncedBeat = DowPacingDirector.extractRemoteStateBeat(
            previous = state,
            next = movedState,
            localPlayerId = viewer.id,
            token = 100L,
        )
        assertNotNull(syncedBeat)
        assertEquals(DowBotActionKind.MOVE, syncedBeat?.kind)
        assertEquals(false, syncedBeat?.actorIsBot)
        assertEquals(DowBoard.GROCERY, syncedBeat?.destinationLocationId)

        // Local actor never produces a remote beat for themselves
        assertNull(DowPacingDirector.extractRemoteStateBeat(state, movedState, localPlayerId = actor.id, token = 101L))
    }
}
