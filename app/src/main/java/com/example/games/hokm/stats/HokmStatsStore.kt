package com.example.games.hokm.stats

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Atomic JSON-backed offline-first store for detailed Persian Hokm match history & career stats.
 *
 * Works seamlessly for offline Guests, Pass-and-Play, and Nearby matches while merging
 * cloud-synced records from Firestore (`users/{uid}/hokmMatches`) without duplicating sessions.
 */
class HokmStatsStore(
    private val storageFile: File,
    preloadSync: Boolean = true,
) {

    constructor(context: Context) : this(
        storageFile = File(File(context.applicationContext.filesDir, "guildhall_stats"), "hokm_matches.json"),
        preloadSync = false,
    )

    private val listAdapter by lazy { sharedListAdapter }

    private val writeMutex = Mutex()
    private val loadedFromDisk = java.util.concurrent.atomic.AtomicBoolean(preloadSync)
    private val _records = MutableStateFlow<List<HokmMatchRecord>>(
        if (preloadSync) loadFromDiskSync() else emptyList(),
    )
    val recordsFlow: Flow<List<HokmMatchRecord>> = _records.asStateFlow()

    fun currentRecords(): List<HokmMatchRecord> = _records.value

    suspend fun ensureLoadedFromDisk(): List<HokmMatchRecord> = withContext(Dispatchers.IO) {
        if (loadedFromDisk.get()) return@withContext _records.value
        writeMutex.withLock {
            ensureLoadedLocked()
            _records.value
        }
    }

    private fun ensureLoadedLocked() {
        if (loadedFromDisk.compareAndSet(false, true)) {
            val diskRecords = loadFromDiskSync()
            if (diskRecords.isNotEmpty()) {
                _records.value = mergeRecords(_records.value, diskRecords)
            }
        }
    }

    suspend fun recordMatch(record: HokmMatchRecord): List<HokmMatchRecord> = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            ensureLoadedLocked()
            val merged = mergeRecords(_records.value, listOf(record))
            persistToDiskSync(merged)
            _records.value = merged
            merged
        }
    }

    suspend fun mergeCloudRecords(cloudRecords: List<HokmMatchRecord>): List<HokmMatchRecord> = withContext(Dispatchers.IO) {
        if (cloudRecords.isEmpty()) return@withContext ensureLoadedFromDisk()
        writeMutex.withLock {
            ensureLoadedLocked()
            val normalizedCloud = cloudRecords.map { it.copy(syncedToCloud = true) }
            val merged = mergeRecords(_records.value, normalizedCloud)
            persistToDiskSync(merged)
            _records.value = merged
            merged
        }
    }

    suspend fun markSyncedToCloud(matchId: String) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            ensureLoadedLocked()
            val updated = _records.value.map { rec ->
                if (rec.matchId == matchId) rec.copy(syncedToCloud = true) else rec
            }
            if (updated != _records.value) {
                persistToDiskSync(updated)
                _records.value = updated
            }
        }
    }

    suspend fun clearLocalOnlyHistory(): List<HokmMatchRecord> = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            ensureLoadedLocked()
            val remaining = _records.value.filter { it.syncedToCloud }
            persistToDiskSync(remaining)
            _records.value = remaining
            remaining
        }
    }

    suspend fun clearAllLocalCache() = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            loadedFromDisk.set(true)
            persistToDiskSync(emptyList())
            _records.value = emptyList()
        }
    }

    private fun mergeRecords(
        existing: List<HokmMatchRecord>,
        incoming: List<HokmMatchRecord>,
    ): List<HokmMatchRecord> {
        val byId = linkedMapOf<String, HokmMatchRecord>()
        existing.forEach { byId[it.matchId] = it }
        incoming.forEach { rec ->
            val prev = byId[rec.matchId]
            if (prev == null) {
                byId[rec.matchId] = rec
            } else {
                // Preserve richer rounds/details while elevating cloud sync flag
                byId[rec.matchId] = if (rec.rounds.size >= prev.rounds.size) {
                    rec.copy(syncedToCloud = rec.syncedToCloud || prev.syncedToCloud)
                } else {
                    prev.copy(syncedToCloud = rec.syncedToCloud || prev.syncedToCloud)
                }
            }
        }
        return byId.values
            .sortedByDescending { it.playedAtEpochMs }
            .take(MAX_STORED_MATCHES)
    }

    private fun loadFromDiskSync(): List<HokmMatchRecord> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val json = storageFile.readText()
            if (json.isBlank()) emptyList()
            else listAdapter.fromJson(json).orEmpty().sortedByDescending { it.playedAtEpochMs }
        }.getOrDefault(emptyList())
    }

    private fun persistToDiskSync(records: List<HokmMatchRecord>) {
        runCatching {
            storageFile.parentFile?.mkdirs()
            val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmp.writeText(listAdapter.toJson(records))
            if (!tmp.renameTo(storageFile)) {
                tmp.copyTo(storageFile, overwrite = true)
                tmp.delete()
            }
        }
    }

    companion object {
        private const val MAX_STORED_MATCHES = 120

        private val sharedMoshi: Moshi by lazy {
            Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
        }
        private val sharedListType by lazy {
            Types.newParameterizedType(List::class.java, HokmMatchRecord::class.java)
        }
        private val sharedListAdapter by lazy {
            sharedMoshi.adapter<List<HokmMatchRecord>>(sharedListType)
        }
        private val singleAdapter by lazy {
            sharedMoshi.adapter(HokmMatchRecord::class.java)
        }

        fun encodeRecordJson(record: HokmMatchRecord): String =
            singleAdapter.toJson(record)

        fun decodeRecordJson(json: String?): HokmMatchRecord? {
            if (json.isNullOrBlank()) return null
            return runCatching { singleAdapter.fromJson(json) }.getOrNull()
        }

        fun sanitizeDocumentId(raw: String): String {
            val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(96)
            return if (cleaned.isNotEmpty()) cleaned else "hokm_${System.currentTimeMillis()}"
        }
    }
}
