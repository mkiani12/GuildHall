package com.example.core.ui

import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.stats.HokmMatchRecord
import com.example.games.hokm.stats.HokmStatsStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AsyncDrawableStartupTest {

    @Test
    fun computeInSampleSizeDownsamplesLargeNoDpiArtwork() {
        assertEquals(
            8,
            AsyncDrawableBitmapCache.computeInSampleSize(
                rawWidth = 2048,
                rawHeight = 2048,
                reqWidth = 256,
                reqHeight = 256,
            ),
        )
        assertEquals(
            1,
            AsyncDrawableBitmapCache.computeInSampleSize(
                rawWidth = 200,
                rawHeight = 200,
                reqWidth = 256,
                reqHeight = 256,
            ),
        )
    }

    @Test
    fun bucketPxClampsAndQuantizesToSixtyFourPxBuckets() {
        assertEquals(128, AsyncDrawableBitmapCache.bucketPx(10))
        assertEquals(128, AsyncDrawableBitmapCache.bucketPx(128))
        assertEquals(192, AsyncDrawableBitmapCache.bucketPx(129))
        assertEquals(1088, AsyncDrawableBitmapCache.bucketPx(4096))
    }

    @Test
    fun hokmStatsStoreLazyModeDefersDiskReadUntilEnsureLoaded() = runBlocking {
        val tempFile = File.createTempFile("hokm_lazy_startup_test", ".json")
        tempFile.delete()
        try {
            val writer = HokmStatsStore(tempFile, preloadSync = true)
            writer.recordMatch(
                HokmMatchRecord(
                    matchId = "lazy_check_1",
                    mode = HokmPlayMode.PASS_AND_PLAY,
                    playedAtEpochMs = 1_700_000_000_000L,
                    wonMatch = true,
                    localTeamScore = 7,
                    opponentTeamScore = 2,
                ),
            )

            // Lazy mode starts immediately with empty in-memory list (zero main-thread disk I/O)
            val lazyStore = HokmStatsStore(tempFile, preloadSync = false)
            assertTrue(lazyStore.currentRecords().isEmpty())

            // Async load on Dispatchers.IO hydrates persisted records cleanly
            val hydrated = lazyStore.ensureLoadedFromDisk()
            assertEquals(1, hydrated.size)
            assertEquals("lazy_check_1", hydrated.first().matchId)
        } finally {
            tempFile.delete()
        }
    }
}
