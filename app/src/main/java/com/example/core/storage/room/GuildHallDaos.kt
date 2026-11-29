package com.example.core.storage.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalProfileDao {
    @Query("SELECT * FROM local_profile WHERE id = ${LocalProfileEntity.SINGLETON_ID} LIMIT 1")
    fun observeProfile(): Flow<LocalProfileEntity?>

    @Query("SELECT * FROM local_profile WHERE id = ${LocalProfileEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getProfileOnce(): LocalProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LocalProfileEntity)
}

@Dao
interface LocalMatchHistoryDao {
    @Query("SELECT * FROM local_match_history ORDER BY playedAtEpochMs DESC LIMIT :limit")
    fun observeRecentMatches(limit: Int = 30): Flow<List<LocalMatchHistoryEntity>>

    @Query("SELECT * FROM local_match_history ORDER BY playedAtEpochMs DESC LIMIT :limit")
    suspend fun getRecentMatchesOnce(limit: Int = 30): List<LocalMatchHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatch(match: LocalMatchHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatches(matches: List<LocalMatchHistoryEntity>)

    @Query("DELETE FROM local_match_history")
    suspend fun clearAll()
}
