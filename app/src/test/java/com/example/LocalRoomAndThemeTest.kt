package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.firebase.MatchRecord
import com.example.core.registry.GameCatalog
import com.example.core.storage.room.GuildHallDatabase
import com.example.core.storage.room.LocalProfileHistoryRepository
import com.example.core.theme.AppThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalRoomAndThemeTest {

    private lateinit var database: GuildHallDatabase
    private lateinit var repository: LocalProfileHistoryRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GuildHallDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LocalProfileHistoryRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `theme mode resolves auto light and dark properly and cycles`() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromKey(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromKey("unknown"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromKey("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromKey("dark"))

        assertTrue(AppThemeMode.SYSTEM.isDark(systemIsDark = true))
        assertFalse(AppThemeMode.SYSTEM.isDark(systemIsDark = false))
        assertTrue(AppThemeMode.DARK.isDark(systemIsDark = false))
        assertFalse(AppThemeMode.LIGHT.isDark(systemIsDark = true))

        assertEquals(AppThemeMode.DARK, AppThemeMode.SYSTEM.next())
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.DARK.next())
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.LIGHT.next())
    }

    @Test
    fun `room persists offline player profile and cached friend code`() = runTest {
        repository.ensureSeededProfile(displayName = "Aria", avatarId = 7)
        val seeded = repository.observeProfile().first()
        assertNotNull(seeded)
        assertEquals("Aria", seeded?.displayName)
        assertEquals(7, seeded?.avatarId)
        assertEquals("", seeded?.cachedFriendCode)

        repository.saveProfile(displayName = "Jade Tycoon", avatarId = 14)
        repository.cacheFriendCode("ab12cd")

        val updated = repository.observeProfile().first()
        assertEquals("Jade Tycoon", updated?.displayName)
        assertEquals(14, updated?.avatarId)
        assertEquals("AB12CD", updated?.cachedFriendCode)
    }

    @Test
    fun `room records local matches updates career totals and merges cloud history`() = runTest {
        repository.ensureSeededProfile(displayName = "Mott Boss", avatarId = 2)

        repository.recordCompletedMatch(
            matchKey = "local_1",
            gameId = GameCatalog.CHINATOWN_ID,
            mode = "PASS_AND_PLAY",
            playerName = "Mott Boss",
            winnerName = "Mott Boss",
            finalCash = 640_000,
            rank = 1,
            playerCount = 4,
            completedBusinesses = 3,
            playedAtEpochMs = 1_000L,
        )

        repository.recordCompletedMatch(
            matchKey = "local_2",
            gameId = GameCatalog.CHINATOWN_ID,
            mode = "NEARBY_LOCAL",
            playerName = "Mott Boss",
            winnerName = "Rival Lin",
            finalCash = 420_000,
            rank = 2,
            playerCount = 3,
            completedBusinesses = 2,
            playedAtEpochMs = 2_000L,
        )

        val historyAfterLocal = repository.observeRecentMatches().first()
        assertEquals(2, historyAfterLocal.size)
        // Ordered newest first
        assertEquals("local_2", historyAfterLocal[0].matchKey)
        assertEquals("local_1", historyAfterLocal[1].matchKey)

        val profileAfterLocal = repository.observeProfile().first()
        assertEquals(2, profileAfterLocal?.matchesPlayed)
        assertEquals(1, profileAfterLocal?.totalWins)
        assertEquals(640_000, profileAfterLocal?.bestCash)

        // Cache cloud matches into Room and verify deduplication & best-cash merge
        val cloudMatches = listOf(
            MatchRecord(
                id = "cloud_rec_99",
                gameId = GameCatalog.CHINATOWN_ID,
                mode = "ONLINE",
                playerName = "Mott Boss",
                winnerName = "Mott Boss",
                finalCash = 890_000,
                rank = 1,
                playerCount = 4,
                completedBusinesses = 4,
                createdAt = com.google.firebase.Timestamp(java.util.Date(3_000L)),
            ),
        )
        repository.cacheCloudMatchHistory(cloudMatches, localDisplayName = "Mott Boss")
        // Call twice to verify idempotent upsert deduplication
        repository.cacheCloudMatchHistory(cloudMatches, localDisplayName = "Mott Boss")

        val mergedHistory = repository.observeRecentMatches().first()
        assertEquals(3, mergedHistory.size)
        assertEquals("cloud_cloud_rec_99", mergedHistory[0].matchKey)
        assertTrue(mergedHistory[0].syncedFromCloud)

        val mergedProfile = repository.observeProfile().first()
        assertEquals(890_000, mergedProfile?.bestCash)

        repository.clearMatchHistory()
        assertTrue(repository.observeRecentMatches().first().isEmpty())
    }
}
