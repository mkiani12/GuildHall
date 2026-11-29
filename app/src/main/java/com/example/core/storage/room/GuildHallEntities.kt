package com.example.core.storage.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.registry.GameCatalog

/**
 * Single-row persistent offline player profile stored in Room SQLite.
 * Preserves global display name, pixel avatar ID, cached Guild Friend Code,
 * and lifetime offline/online career stats even without an internet connection.
 */
@Entity(tableName = "local_profile")
data class LocalProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val displayName: String = "Guild Player",
    val avatarId: Int = 0,
    val cachedFriendCode: String = "",
    val matchesPlayed: Int = 0,
    val totalWins: Int = 0,
    val bestCash: Int = 0,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

/**
 * Persistent offline match history record stored in Room SQLite.
 * Captures completed Pass-and-Play, Nearby Local, and cached Cloud Online matches
 * so players can browse their recent match ledger anytime without internet access.
 */
@Entity(tableName = "local_match_history")
data class LocalMatchHistoryEntity(
    @PrimaryKey val matchKey: String,
    val gameId: String = GameCatalog.CHINATOWN_ID,
    val mode: String = "PASS_AND_PLAY",
    val playerName: String = "Guild Player",
    val winnerName: String = "",
    val finalCash: Int = 0,
    val rank: Int = 1,
    val playerCount: Int = 3,
    val completedBusinesses: Int = 0,
    val playedAtEpochMs: Long = System.currentTimeMillis(),
    val syncedFromCloud: Boolean = false,
)
