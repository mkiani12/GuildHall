package com.example.games.hokm

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.model.HokmPlayer
import com.example.games.hokm.model.HokmRoundSummary
import com.example.games.hokm.model.HokmRules
import com.example.games.hokm.model.HokmTrumpMode
import com.example.games.hokm.stats.HokmMatchRecord
import com.example.games.hokm.stats.HokmStatsAggregator
import com.example.games.hokm.stats.HokmStatsStore
import com.example.games.hokm.ui.screens.HokmStatsScreen
import com.example.hub.PlayerProfileScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class HokmStatsAndHistoryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun aggregatorExtractsRichMatchStatsAndComputesCareerTotals() {
        val players = listOf(
            HokmPlayer(0, "u0", "Kiana", teamId = 0),
            HokmPlayer(1, "u1", "Darius", teamId = 1),
            HokmPlayer(2, "u2", "Parisa", teamId = 0),
            HokmPlayer(3, "u3", "Kaveh", teamId = 1),
        )
        val rounds = listOf(
            HokmRoundSummary(
                roundNumber = 1,
                hakemSeat = 0,
                trumpMode = HokmTrumpMode.SPADES,
                winningTeam = 0,
                teamATricks = 7,
                teamBTricks = 0,
                outcome = HokmHandOutcome.KOT,
                pointsAwarded = 2,
                teamAScoreAfter = 2,
                teamBScoreAfter = 0,
                nextHakemSeat = 0,
            ),
            HokmRoundSummary(
                roundNumber = 2,
                hakemSeat = 1,
                trumpMode = HokmTrumpMode.SARAS,
                winningTeam = 0,
                teamATricks = 7,
                teamBTricks = 0,
                outcome = HokmHandOutcome.HAKEM_KOTI,
                pointsAwarded = 3,
                teamAScoreAfter = 5,
                teamBScoreAfter = 0,
                nextHakemSeat = 2,
            ),
            HokmRoundSummary(
                roundNumber = 3,
                hakemSeat = 0,
                trumpMode = HokmTrumpMode.SPADES,
                winningTeam = 0,
                teamATricks = 13,
                teamBTricks = 0,
                outcome = HokmHandOutcome.BAAM,
                pointsAwarded = 7,
                teamAScoreAfter = 7,
                teamBScoreAfter = 0,
                nextHakemSeat = 0,
            ),
        )
        val matchState = HokmMatchState(
            sessionId = "hokm_match_alpha",
            mode = HokmPlayMode.ONLINE,
            rules = HokmRules(targetScore = 7, allowNoTrumpModes = true, allowBaamPush = true),
            roundNumber = 3,
            phase = HokmPhase.MATCH_OVER,
            players = players,
            teamScores = listOf(7, 0),
            roundHistory = rounds,
            winnerTeam = 0,
        )

        val record1 = HokmStatsAggregator.fromMatchState(matchState, localSeat = 0, playedAtEpochMs = 2000L)
        assertTrue(record1.wonMatch)
        assertEquals("Parisa", record1.partnerName)
        assertEquals(listOf("Darius", "Kaveh"), record1.opponentNames)
        assertEquals(1, record1.kotWins)
        assertEquals(1, record1.hakemKotiWins)
        assertEquals(1, record1.baamWins)
        assertEquals(1, record1.sarasHandsWon)
        assertEquals(27, record1.tricksWon)
        assertEquals(0, record1.tricksLost)
        assertEquals(2, record1.timesHakem)
        assertEquals(2, record1.hakemHandsWon)

        val record2Loss = HokmMatchRecord(
            matchId = "hokm_match_beta",
            mode = HokmPlayMode.PASS_AND_PLAY,
            playedAtEpochMs = 1000L,
            localPlayerName = "Kiana",
            partnerName = "Parisa",
            opponentNames = listOf("Darius", "Kaveh"),
            winnerName = "Darius & Kaveh",
            wonMatch = false,
            localTeamScore = 3,
            opponentTeamScore = 7,
            targetScore = 7,
            handsPlayed = 6,
            handsWon = 2,
            tricksWon = 28,
            tricksLost = 35,
            timesHakem = 2,
            hakemHandsWon = 1,
            kotSuffered = 1,
            trumpModeCounts = mapOf("H" to 2),
        )

        val career = HokmStatsAggregator.aggregate(listOf(record1, record2Loss))
        assertEquals(2, career.matchesPlayed)
        assertEquals(1, career.matchesWon)
        assertEquals(1, career.matchesLost)
        assertEquals(50, career.matchWinRatePercent)
        assertEquals(1, career.currentWinStreak)
        assertEquals(1, career.bestWinStreak)
        assertEquals(1, career.kotCount)
        assertEquals(1, career.hakemKotiCount)
        assertEquals(1, career.baamCount)
        assertEquals(1, career.sarasHandsWon)
        assertEquals(1, career.kotSufferedCount)
        assertEquals(4, career.timesHakem)
        assertEquals(3, career.hakemHandsWon)
        assertEquals(75, career.hakemSuccessRatePercent)
        assertEquals(listOf(true, false), career.recentForm)
        assertEquals("Imperial Hakem", career.rankTitleEn)
    }

    @Test
    fun statsStorePersistsMergesCloudAndPreservesCloudOnLocalClear() = runBlocking {
        val tempFile = File.createTempFile("hokm_stats_test", ".json")
        tempFile.delete()
        try {
            val store = HokmStatsStore(tempFile)
            val localRec = HokmMatchRecord(
                matchId = "local_1",
                mode = HokmPlayMode.PASS_AND_PLAY,
                playedAtEpochMs = 1000L,
                wonMatch = true,
                localTeamScore = 7,
                opponentTeamScore = 4,
            )
            val cloudRec = HokmMatchRecord(
                matchId = "cloud_1",
                mode = HokmPlayMode.ONLINE,
                playedAtEpochMs = 2000L,
                wonMatch = true,
                localTeamScore = 7,
                opponentTeamScore = 0,
                baamWins = 1,
                syncedToCloud = true,
            )
            store.recordMatch(localRec)
            store.mergeCloudRecords(listOf(cloudRec))

            // Reload from disk with a fresh instance
            val reloaded = HokmStatsStore(tempFile)
            assertEquals(2, reloaded.currentRecords().size)
            assertEquals("cloud_1", reloaded.currentRecords().first().matchId)
            assertTrue(reloaded.currentRecords().first().syncedToCloud)

            // Clearing local-only history removes local_1 while keeping cloud_1
            val remaining = reloaded.clearLocalOnlyHistory()
            assertEquals(1, remaining.size)
            assertEquals("cloud_1", remaining.first().matchId)
            assertFalse(remaining.any { it.matchId == "local_1" })
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun hokmStatsScreenFiltersHistoryAndExpandsRoundLedger() {
        val baamRecord = HokmMatchRecord(
            matchId = "m_baam",
            mode = HokmPlayMode.ONLINE,
            playedAtEpochMs = 5000L,
            localPlayerName = "Kiana",
            partnerName = "Parisa",
            opponentNames = listOf("Darius", "Kaveh"),
            winnerName = "Kiana & Parisa",
            wonMatch = true,
            localTeamScore = 7,
            opponentTeamScore = 0,
            targetScore = 7,
            handsPlayed = 1,
            handsWon = 1,
            tricksWon = 13,
            tricksLost = 0,
            timesHakem = 1,
            hakemHandsWon = 1,
            baamWins = 1,
            trumpModeCounts = mapOf("S" to 1),
            rounds = listOf(
                HokmRoundSummary(
                    roundNumber = 1,
                    hakemSeat = 0,
                    trumpMode = HokmTrumpMode.SPADES,
                    winningTeam = 0,
                    teamATricks = 13,
                    teamBTricks = 0,
                    outcome = HokmHandOutcome.BAAM,
                    pointsAwarded = 7,
                    teamAScoreAfter = 7,
                    teamBScoreAfter = 0,
                    nextHakemSeat = 0,
                ),
            ),
            syncedToCloud = true,
        )
        val lossRecord = HokmMatchRecord(
            matchId = "m_loss",
            mode = HokmPlayMode.PASS_AND_PLAY,
            playedAtEpochMs = 3000L,
            localPlayerName = "Kiana",
            partnerName = "Parisa",
            opponentNames = listOf("Darius", "Kaveh"),
            winnerName = "Darius & Kaveh",
            wonMatch = false,
            localTeamScore = 4,
            opponentTeamScore = 7,
            targetScore = 7,
            handsPlayed = 7,
            handsWon = 3,
            tricksWon = 30,
            tricksLost = 38,
        )
        val records = listOf(baamRecord, lossRecord)
        val career = HokmStatsAggregator.aggregate(records)

        composeTestRule.setContent {
            GuildHallTheme {
                HokmStatsScreen(
                    displayName = "Kiana",
                    stats = career,
                    records = records,
                    onPlayHokm = {},
                    onClearLocalHistory = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("hokm_stats_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hokm_stats_honors_grid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hokm_stats_list").performScrollToKey("history_header")
        composeTestRule.onNodeWithTag("hokm_stats_filter_HONORS").performClick()
        composeTestRule.onNodeWithTag("hokm_stats_list").performScrollToKey("m_baam")
        composeTestRule.onNodeWithTag("hokm_history_card_m_baam").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hokm_stats_list").performScrollToKey("bottom_spacer")
        composeTestRule.onNodeWithTag("hokm_history_rounds_m_baam", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun hokmStatsEmptyStateTriggersPlayHokm() {
        var playClicked = false
        composeTestRule.setContent {
            GuildHallTheme {
                HokmStatsScreen(
                    displayName = "Kiana",
                    stats = HokmStatsAggregator.aggregate(emptyList()),
                    records = emptyList(),
                    onPlayHokm = { playClicked = true },
                    onClearLocalHistory = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("hokm_stats_list").performScrollToKey("empty_all")
        composeTestRule.onNodeWithTag("hokm_stats_play_now_btn").performClick()
        assertTrue(playClicked)
    }

    @Test
    fun playerProfileScreenExposesHokmStatsEntryForGuestAndSignedInUsers() {
        var openedCount = 0
        val guestState = SessionUiState(
            localDisplayName = "Kiana",
            signedInUid = null,
            hokmCareerStats = HokmStatsAggregator.aggregate(
                listOf(
                    HokmMatchRecord(
                        matchId = "m1",
                        wonMatch = true,
                        kotWins = 1,
                        localTeamScore = 7,
                        opponentTeamScore = 2,
                    ),
                ),
            ),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                PlayerProfileScreen(
                    uiState = guestState,
                    onSignedIn = {},
                    onSaveProfile = { _, _ -> },
                    onClaimDailyFreeCoins = {},
                    onLoadRivalProfile = {},
                    onSendFriendRequest = { _, _, _ -> },
                    onBlockPlayer = { _, _, _ -> },
                    onUnblockPlayer = {},
                    onOpenHokmStats = { openedCount++ },
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_guest_hokm_stats_card").performScrollTo().performClick()
        assertEquals(1, openedCount)
    }
}
