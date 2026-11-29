package com.example.core.storage.room

import com.example.core.multiplayer.firebase.MatchRecord
import com.example.core.registry.GameCatalog
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first Room repository managing persistent local player profile data
 * and recent match history across Pass-and-Play, Nearby Local, and cached Cloud Online matches.
 */
class LocalProfileHistoryRepository(
    private val profileDao: LocalProfileDao,
    private val historyDao: LocalMatchHistoryDao,
) {
    constructor(database: GuildHallDatabase) : this(
        profileDao = database.localProfileDao(),
        historyDao = database.localMatchHistoryDao(),
    )

    fun observeProfile(): Flow<LocalProfileEntity?> = profileDao.observeProfile()

    fun observeRecentMatches(limit: Int = 30): Flow<List<LocalMatchHistoryEntity>> =
        historyDao.observeRecentMatches(limit)

    suspend fun ensureSeededProfile(displayName: String, avatarId: Int) {
        val existing = profileDao.getProfileOnce()
        if (existing == null) {
            profileDao.upsertProfile(
                LocalProfileEntity(
                    displayName = displayName.trim().ifBlank { "Guild Player" }.take(24),
                    avatarId = avatarId.coerceIn(0, 29),
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun saveProfile(displayName: String, avatarId: Int) {
        val existing = profileDao.getProfileOnce() ?: LocalProfileEntity()
        profileDao.upsertProfile(
            existing.copy(
                id = LocalProfileEntity.SINGLETON_ID,
                displayName = displayName.trim().ifBlank { "Guild Player" }.take(24),
                avatarId = avatarId.coerceIn(0, 29),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun cacheFriendCode(friendCode: String) {
        val clean = friendCode.trim().uppercase().take(6)
        if (clean.length != 6) return
        val existing = profileDao.getProfileOnce() ?: LocalProfileEntity()
        if (existing.cachedFriendCode == clean) return
        profileDao.upsertProfile(
            existing.copy(
                id = LocalProfileEntity.SINGLETON_ID,
                cachedFriendCode = clean,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun recordCompletedMatch(
        matchKey: String,
        gameId: String = GameCatalog.CHINATOWN_ID,
        mode: String,
        playerName: String,
        winnerName: String,
        finalCash: Int,
        rank: Int,
        playerCount: Int,
        completedBusinesses: Int,
        playedAtEpochMs: Long = System.currentTimeMillis(),
        syncedFromCloud: Boolean = false,
    ) {
        historyDao.upsertMatch(
            LocalMatchHistoryEntity(
                matchKey = matchKey,
                gameId = gameId.ifBlank { GameCatalog.CHINATOWN_ID },
                mode = mode,
                playerName = playerName.trim().ifBlank { "Guild Player" },
                winnerName = winnerName.trim().ifBlank { "Champion" },
                finalCash = finalCash,
                rank = rank.coerceAtLeast(1),
                playerCount = playerCount.coerceAtLeast(1),
                completedBusinesses = completedBusinesses.coerceAtLeast(0),
                playedAtEpochMs = playedAtEpochMs,
                syncedFromCloud = syncedFromCloud,
            )
        )

        val existing = profileDao.getProfileOnce() ?: LocalProfileEntity(
            displayName = playerName.trim().ifBlank { "Guild Player" }.take(24),
        )
        profileDao.upsertProfile(
            existing.copy(
                id = LocalProfileEntity.SINGLETON_ID,
                matchesPlayed = existing.matchesPlayed + 1,
                totalWins = existing.totalWins + if (rank == 1) 1 else 0,
                bestCash = maxOf(existing.bestCash, finalCash),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun cacheCloudMatchHistory(
        records: List<MatchRecord>,
        localDisplayName: String,
    ) {
        if (records.isEmpty()) return
        val entities = records.mapIndexed { idx, rec ->
            val playedAtMs = rec.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            val key = if (rec.id.isNotBlank()) "cloud_${rec.id}" else "cloud_${playedAtMs}_$idx"
            LocalMatchHistoryEntity(
                matchKey = key,
                gameId = rec.gameId.ifBlank { GameCatalog.CHINATOWN_ID },
                mode = rec.mode.ifBlank { "ONLINE" },
                playerName = rec.playerName.ifBlank { localDisplayName }.trim().ifBlank { "Guild Player" },
                winnerName = rec.winnerName,
                finalCash = rec.finalCash,
                rank = rec.rank.coerceAtLeast(1),
                playerCount = rec.playerCount.coerceAtLeast(1),
                completedBusinesses = rec.completedBusinesses.coerceAtLeast(0),
                playedAtEpochMs = playedAtMs,
                syncedFromCloud = true,
            )
        }
        historyDao.upsertMatches(entities)

        val bestOnlineCash = records.maxOfOrNull { it.finalCash } ?: 0
        val existing = profileDao.getProfileOnce() ?: LocalProfileEntity(
            displayName = localDisplayName.trim().ifBlank { "Guild Player" }.take(24),
        )
        val mergedMatches = maxOf(existing.matchesPlayed, records.size)
        val mergedWins = maxOf(existing.totalWins, records.count { it.rank == 1 })
        val mergedBestCash = maxOf(existing.bestCash, bestOnlineCash)
        if (mergedMatches != existing.matchesPlayed ||
            mergedWins != existing.totalWins ||
            mergedBestCash != existing.bestCash
        ) {
            profileDao.upsertProfile(
                existing.copy(
                    id = LocalProfileEntity.SINGLETON_ID,
                    matchesPlayed = mergedMatches,
                    totalWins = mergedWins,
                    bestCash = mergedBestCash,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun clearMatchHistory() {
        historyDao.clearAll()
    }
}
