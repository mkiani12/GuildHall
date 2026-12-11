package com.example.games.hokm.stats

import androidx.compose.runtime.Immutable
import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.model.HokmRoundSummary
import com.example.games.hokm.model.HokmTrumpMode

/**
 * Rich per-match Persian Hokm record persisted locally (JSON atomic store)
 * and synced to Firestore under `users/{uid}/hokmMatches/{matchId}`.
 */
@Immutable
data class HokmMatchRecord(
    val matchId: String,
    val mode: HokmPlayMode = HokmPlayMode.PASS_AND_PLAY,
    val playedAtEpochMs: Long = System.currentTimeMillis(),
    val localPlayerName: String = "Guild Player",
    val partnerName: String = "",
    val opponentNames: List<String> = emptyList(),
    val winnerName: String = "",
    val wonMatch: Boolean = false,
    val localTeamScore: Int = 0,
    val opponentTeamScore: Int = 0,
    val targetScore: Int = 7,
    val handsPlayed: Int = 0,
    val handsWon: Int = 0,
    val tricksWon: Int = 0,
    val tricksLost: Int = 0,
    val timesHakem: Int = 0,
    val hakemHandsWon: Int = 0,
    val kotWins: Int = 0,
    val hakemKotiWins: Int = 0,
    val baamWins: Int = 0,
    val failedBaamAttempts: Int = 0,
    val kotSuffered: Int = 0,
    val sarasHandsWon: Int = 0,
    val narasHandsWon: Int = 0,
    val trumpModeCounts: Map<String, Int> = emptyMap(),
    val rounds: List<HokmRoundSummary> = emptyList(),
    val syncedToCloud: Boolean = false,
) {
    val hasSpecialHonors: Boolean
        get() = kotWins > 0 || hakemKotiWins > 0 || baamWins > 0

    val totalTricks: Int
        get() = (tricksWon + tricksLost).coerceAtLeast(0)
}

@Immutable
data class HokmModeBreakdown(
    val mode: HokmPlayMode,
    val played: Int = 0,
    val won: Int = 0,
) {
    val winRatePercent: Int
        get() = if (played > 0) (won * 100) / played else 0
}

/**
 * Aggregated lifetime Persian Hokm statistics for the GuildHall Profile Stats tracker.
 */
@Immutable
data class HokmCareerStats(
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val matchesLost: Int = 0,
    val matchWinRatePercent: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val handsPlayed: Int = 0,
    val handsWon: Int = 0,
    val handWinRatePercent: Int = 0,
    val tricksWon: Int = 0,
    val tricksLost: Int = 0,
    val trickWinRatePercent: Int = 0,
    val timesHakem: Int = 0,
    val hakemHandsWon: Int = 0,
    val hakemSuccessRatePercent: Int = 0,
    val kotCount: Int = 0,
    val hakemKotiCount: Int = 0,
    val baamCount: Int = 0,
    val failedBaamCount: Int = 0,
    val kotSufferedCount: Int = 0,
    val sarasHandsWon: Int = 0,
    val narasHandsWon: Int = 0,
    val favoriteTrump: HokmTrumpMode? = null,
    val trumpBreakdown: Map<HokmTrumpMode, Int> = emptyMap(),
    val modeBreakdown: List<HokmModeBreakdown> = emptyList(),
    val recentForm: List<Boolean> = emptyList(),
    val rankTitleEn: String = "Parlor Novice",
    val rankTitleFa: String = "تازه‌وارد دیوان",
)

object HokmStatsAggregator {

    /**
     * Extracts a complete [HokmMatchRecord] from a finished [HokmMatchState] for the local seat.
     */
    fun fromMatchState(
        state: HokmMatchState,
        localSeat: Int,
        playedAtEpochMs: Long = System.currentTimeMillis(),
    ): HokmMatchRecord {
        val localPlayer = state.playerAt(localSeat) ?: state.players.first()
        val localTeam = localPlayer.teamId
        val oppTeam = 1 - localTeam
        val winnerTeam = state.winnerTeam ?: if (state.teamScore(localTeam) >= state.teamScore(oppTeam)) localTeam else oppTeam
        val wonMatch = localTeam == winnerTeam

        val partner = state.players.firstOrNull { it.teamId == localTeam && it.seat != localPlayer.seat }
        val opponents = state.players.filter { it.teamId == oppTeam }.map { it.name }
        val winnerNames = state.players.filter { it.teamId == winnerTeam }.joinToString(" & ") { it.name }

        val rounds = state.roundHistory
        val handsPlayed = rounds.size
        val handsWon = rounds.count { it.winningTeam == localTeam }
        val tricksWon = rounds.sumOf { if (localTeam == 0) it.teamATricks else it.teamBTricks }
        val tricksLost = rounds.sumOf { if (localTeam == 0) it.teamBTricks else it.teamATricks }

        val hakemRounds = rounds.filter { it.hakemSeat == localPlayer.seat }
        val timesHakem = hakemRounds.size
        val hakemHandsWon = hakemRounds.count { it.winningTeam == localTeam }

        val localWonRounds = rounds.filter { it.winningTeam == localTeam }
        val oppWonRounds = rounds.filter { it.winningTeam == oppTeam }

        val kotWins = localWonRounds.count { it.outcome == HokmHandOutcome.KOT }
        val hakemKotiWins = localWonRounds.count { it.outcome == HokmHandOutcome.HAKEM_KOTI }
        val baamWins = localWonRounds.count {
            it.outcome == HokmHandOutcome.BAAM || it.outcome == HokmHandOutcome.PAR_BAAM
        }
        val failedBaamAttempts = localWonRounds.count { it.outcome == HokmHandOutcome.FAILED_BAAM }
        val kotSuffered = oppWonRounds.count {
            it.outcome == HokmHandOutcome.KOT ||
                it.outcome == HokmHandOutcome.HAKEM_KOTI ||
                it.outcome == HokmHandOutcome.BAAM ||
                it.outcome == HokmHandOutcome.PAR_BAAM
        }
        val sarasHandsWon = localWonRounds.count { it.trumpMode == HokmTrumpMode.SARAS }
        val narasHandsWon = localWonRounds.count { it.trumpMode == HokmTrumpMode.NARAS }

        // Count trumps declared by local player as Hakem; fall back to trumps of hands won by local team
        val trumpCounts = mutableMapOf<String, Int>()
        val sourceForTrumps = hakemRounds.ifEmpty { localWonRounds }
        sourceForTrumps.forEach { r ->
            val key = r.trumpMode.id
            trumpCounts[key] = (trumpCounts[key] ?: 0) + 1
        }

        return HokmMatchRecord(
            matchId = state.sessionId,
            mode = state.mode,
            playedAtEpochMs = playedAtEpochMs,
            localPlayerName = localPlayer.name,
            partnerName = partner?.name.orEmpty(),
            opponentNames = opponents,
            winnerName = winnerNames.ifBlank { "Team ${winnerTeam + 1}" },
            wonMatch = wonMatch,
            localTeamScore = state.teamScore(localTeam),
            opponentTeamScore = state.teamScore(oppTeam),
            targetScore = state.rules.targetScore,
            handsPlayed = handsPlayed,
            handsWon = handsWon,
            tricksWon = tricksWon,
            tricksLost = tricksLost,
            timesHakem = timesHakem,
            hakemHandsWon = hakemHandsWon,
            kotWins = kotWins,
            hakemKotiWins = hakemKotiWins,
            baamWins = baamWins,
            failedBaamAttempts = failedBaamAttempts,
            kotSuffered = kotSuffered,
            sarasHandsWon = sarasHandsWon,
            narasHandsWon = narasHandsWon,
            trumpModeCounts = trumpCounts,
            rounds = rounds,
            syncedToCloud = false,
        )
    }

    /**
     * Computes deterministic lifetime [HokmCareerStats] from any list of [HokmMatchRecord]s.
     */
    fun aggregate(records: List<HokmMatchRecord>): HokmCareerStats {
        if (records.isEmpty()) {
            return HokmCareerStats(
                modeBreakdown = HokmPlayMode.entries.map { HokmModeBreakdown(mode = it) },
            )
        }

        val sortedNewestFirst = records.sortedByDescending { it.playedAtEpochMs }
        val sortedChronological = sortedNewestFirst.reversed()

        val matchesPlayed = sortedNewestFirst.size
        val matchesWon = sortedNewestFirst.count { it.wonMatch }
        val matchesLost = matchesPlayed - matchesWon
        val matchWinRate = (matchesWon * 100) / matchesPlayed

        var currentStreak = 0
        for (rec in sortedNewestFirst) {
            if (rec.wonMatch) currentStreak++ else break
        }
        var bestStreak = 0
        var running = 0
        for (rec in sortedChronological) {
            if (rec.wonMatch) {
                running++
                if (running > bestStreak) bestStreak = running
            } else {
                running = 0
            }
        }

        val handsPlayed = sortedNewestFirst.sumOf { it.handsPlayed }
        val handsWon = sortedNewestFirst.sumOf { it.handsWon }
        val handWinRate = if (handsPlayed > 0) (handsWon * 100) / handsPlayed else 0

        val tricksWon = sortedNewestFirst.sumOf { it.tricksWon }
        val tricksLost = sortedNewestFirst.sumOf { it.tricksLost }
        val totalTricks = tricksWon + tricksLost
        val trickWinRate = if (totalTricks > 0) (tricksWon * 100) / totalTricks else 0

        val timesHakem = sortedNewestFirst.sumOf { it.timesHakem }
        val hakemHandsWon = sortedNewestFirst.sumOf { it.hakemHandsWon }
        val hakemSuccessRate = if (timesHakem > 0) (hakemHandsWon * 100) / timesHakem else 0

        val kotCount = sortedNewestFirst.sumOf { it.kotWins }
        val hakemKotiCount = sortedNewestFirst.sumOf { it.hakemKotiWins }
        val baamCount = sortedNewestFirst.sumOf { it.baamWins }
        val failedBaamCount = sortedNewestFirst.sumOf { it.failedBaamAttempts }
        val kotSufferedCount = sortedNewestFirst.sumOf { it.kotSuffered }
        val sarasHandsWon = sortedNewestFirst.sumOf { it.sarasHandsWon }
        val narasHandsWon = sortedNewestFirst.sumOf { it.narasHandsWon }

        val trumpTotals = linkedMapOf<HokmTrumpMode, Int>()
        HokmTrumpMode.entries.forEach { trumpTotals[it] = 0 }
        sortedNewestFirst.forEach { rec ->
            rec.trumpModeCounts.forEach { (id, count) ->
                val mode = HokmTrumpMode.fromId(id) ?: return@forEach
                trumpTotals[mode] = (trumpTotals[mode] ?: 0) + count.coerceAtLeast(0)
            }
        }
        val favoriteTrump = trumpTotals.entries
            .filter { it.value > 0 }
            .maxByOrNull { it.value }
            ?.key

        val modeBreakdown = HokmPlayMode.entries.map { mode ->
            val modeRecs = sortedNewestFirst.filter { it.mode == mode }
            HokmModeBreakdown(
                mode = mode,
                played = modeRecs.size,
                won = modeRecs.count { it.wonMatch },
            )
        }

        val recentForm = sortedNewestFirst.take(10).map { it.wonMatch }
        val (titleEn, titleFa) = resolveRankTitle(
            wins = matchesWon,
            kots = kotCount + hakemKotiCount,
            baams = baamCount,
        )

        return HokmCareerStats(
            matchesPlayed = matchesPlayed,
            matchesWon = matchesWon,
            matchesLost = matchesLost,
            matchWinRatePercent = matchWinRate,
            currentWinStreak = currentStreak,
            bestWinStreak = bestStreak,
            handsPlayed = handsPlayed,
            handsWon = handsWon,
            handWinRatePercent = handWinRate,
            tricksWon = tricksWon,
            tricksLost = tricksLost,
            trickWinRatePercent = trickWinRate,
            timesHakem = timesHakem,
            hakemHandsWon = hakemHandsWon,
            hakemSuccessRatePercent = hakemSuccessRate,
            kotCount = kotCount,
            hakemKotiCount = hakemKotiCount,
            baamCount = baamCount,
            failedBaamCount = failedBaamCount,
            kotSufferedCount = kotSufferedCount,
            sarasHandsWon = sarasHandsWon,
            narasHandsWon = narasHandsWon,
            favoriteTrump = favoriteTrump,
            trumpBreakdown = trumpTotals,
            modeBreakdown = modeBreakdown,
            recentForm = recentForm,
            rankTitleEn = titleEn,
            rankTitleFa = titleFa,
        )
    }

    private fun resolveRankTitle(wins: Int, kots: Int, baams: Int): Pair<String, String> = when {
        baams >= 2 || (wins >= 25 && baams >= 1) ->
            "Grand Shah of Baam" to "شاهنشاه بام"
        baams >= 1 || (wins >= 15 && kots >= 3) ->
            "Imperial Hakem" to "حاکم اعظم"
        wins >= 8 || kots >= 2 ->
            "Master of Kot" to "استاد کُت"
        wins >= 3 ->
            "Royal Court Player" to "بازیکن دربار"
        wins >= 1 ->
            "Rising Hakem" to "حاکم نوظهور"
        else ->
            "Parlor Novice" to "تازه‌وارد دیوان"
    }
}
