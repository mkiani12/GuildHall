package com.example.core.missions

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.core.multiplayer.firebase.OperationType
import com.example.core.multiplayer.firebase.handleFirestoreError
import com.example.core.registry.GameCatalog
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Snapshot wrapper preserving server-assigned `createdAt` timestamp so partial updates
 * never violate `incoming().createdAt == existing().createdAt` in `firestore.rules`.
 */
data class FirestoreDailyMissionSnapshot(
    val state: DailyMissionsState,
    val createdAt: Timestamp?,
    val updatedAt: Timestamp?,
)

/**
 * Immutable Firestore record at `/users/{userId}/missionRewards/{rewardId}` auditing every
 * Guild Coin reward claimed from daily missions or daily bonus chests across all GuildHall games.
 */
@Keep
@IgnoreExtraProperties
data class MissionRewardClaimRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayKey: String = "",
    val rewardType: String = REWARD_TYPE_MISSION,
    val templateId: String = "",
    val gameId: String = DailyMissionCatalog.ANY_GAME_ID,
    val missionTitle: String = "",
    val coinsAwarded: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    companion object {
        const val REWARD_TYPE_MISSION = "MISSION_CLAIM"
        const val REWARD_TYPE_CHEST = "DAILY_CHEST"
    }
}

/**
 * Firestore repository for GuildHall's cross-bundle Daily Missions system:
 * - `/users/{uid}/dailyMissions/current` — live synced daily missions, progress, Guild Coins, and streaks
 * - `/users/{uid}/missionRewards/{rewardId}` — immutable ledger of claimed coin rewards across all games
 *
 * Uses `R.string.firestore_database_id`, `FieldValue.serverTimestamp()`, and zero-trust owner checks.
 */
class FirestoreDailyMissionsRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to sync GuildHall Daily Missions.")
    }

    private fun currentMissionsDoc(uid: String) =
        db.collection("users").document(uid).collection("dailyMissions").document(CURRENT_DOC_ID)

    private fun rewardsCollection(uid: String) =
        db.collection("users").document(uid).collection("missionRewards")

    fun observeDailyMissions(uid: String): Flow<FirestoreDailyMissionSnapshot?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid/dailyMissions/$CURRENT_DOC_ID"
        emitAll(
            currentMissionsDoc(uid)
                .snapshots()
                .map { snapshot -> parseDailyMissionsSnapshot(snapshot) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw (fsErr ?: error)
                }
        )
    }

    fun observeRecentRewardClaims(
        uid: String,
        limit: Long = 20L,
    ): Flow<List<MissionRewardClaimRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val safeLimit = limit.coerceIn(1L, 50L)
        val path = "users/$uid/missionRewards"
        emitAll(
            rewardsCollection(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(safeLimit)
                .snapshots()
                .map { querySnap ->
                    querySnap.documents.mapNotNull { doc ->
                        parseRewardClaim(doc)
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw (fsErr ?: error)
                }
        )
    }

    /**
     * Creates or updates `/users/{uid}/dailyMissions/current` while strictly honoring
     * `firestore.rules` (non-decreasing career totals and immutable `createdAt`).
     */
    suspend fun syncDailyMissions(
        state: DailyMissionsState,
        knownRemoteExists: Boolean,
    ): Result<Unit> {
        var path = "users/unknown/dailyMissions/$CURRENT_DOC_ID"
        return try {
            val uid = requireUserId()
            path = "users/$uid/dailyMissions/$CURRENT_DOC_ID"
            val docRef = currentMissionsDoc(uid)
            val normalized = DailyMissionManager.ensureDailyMissions(state)
            val sanitizedDayKey = normalized.dayKey.takeIf { DAY_KEY_REGEX.matches(it) }
                ?: DailyMissionManager.todayKey()
            val sanitizedLastCompleted = normalized.lastCompletedDayKey
                .takeIf { it.isEmpty() || DAY_KEY_REGEX.matches(it) }
                .orEmpty()

            val missionsList = normalized.missions
                .take(5)
                .mapNotNull { entry ->
                    val tpl = DailyMissionCatalog.byId(entry.templateId) ?: return@mapNotNull null
                    mapOf(
                        "templateId" to tpl.id,
                        "gameId" to sanitizeMissionGameId(tpl.gameId),
                        "objectiveType" to tpl.objectiveType.name,
                        "target" to tpl.target.coerceAtLeast(1),
                        "coinReward" to tpl.coinReward.coerceAtLeast(1),
                        "progress" to entry.progress.coerceIn(0, tpl.target),
                        "claimed" to entry.claimed,
                    )
                }
            if (missionsList.isEmpty()) {
                return Result.failure(IllegalArgumentException("No valid daily missions to sync."))
            }

            // Verify existence if caller hasn't observed a remote snapshot yet so we never overwrite createdAt
            val existingSnap = if (knownRemoteExists) null else docRef.get().await()
            val docExists = knownRemoteExists || (existingSnap?.exists() == true)

            if (!docExists) {
                val createPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "dayKey" to sanitizedDayKey,
                    "rerollCount" to normalized.rerollCount.coerceIn(0, 1),
                    "missions" to missionsList,
                    "guildCoins" to normalized.guildCoins.coerceIn(0, 10_000_000),
                    "totalMissionsCompleted" to normalized.totalMissionsCompleted.coerceIn(0, 100_000),
                    "dailyBonusClaimed" to normalized.dailyBonusClaimed,
                    "streakDays" to normalized.streakDays.coerceIn(0, 10_000),
                    "lastCompletedDayKey" to sanitizedLastCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createPayload).await()
            } else {
                // Ensure monotonic counters even if remote has a slightly higher value
                val remoteState = existingSnap?.let { parseDailyMissionsSnapshot(it)?.state }
                val safeCoins = maxOf(normalized.guildCoins, remoteState?.guildCoins ?: 0).coerceIn(0, 10_000_000)
                val safeCompleted = maxOf(normalized.totalMissionsCompleted, remoteState?.totalMissionsCompleted ?: 0)
                    .coerceIn(0, 100_000)
                val safeStreak = normalized.effectiveStreakDays(sanitizedDayKey).coerceIn(0, 10_000)

                val updatePayload = mapOf<String, Any>(
                    "dayKey" to sanitizedDayKey,
                    "rerollCount" to normalized.rerollCount.coerceIn(0, 1),
                    "missions" to missionsList,
                    "guildCoins" to safeCoins,
                    "totalMissionsCompleted" to safeCompleted,
                    "dailyBonusClaimed" to normalized.dailyBonusClaimed,
                    "streakDays" to safeStreak,
                    "lastCompletedDayKey" to sanitizedLastCompleted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Appends an immutable reward audit record in `/users/{uid}/missionRewards/{rewardId}`
     * whenever the player claims a Daily Mission or Daily Chest Bonus.
     */
    suspend fun recordRewardClaim(
        dayKey: String,
        rewardType: String,
        templateId: String,
        gameId: String,
        missionTitle: String,
        coinsAwarded: Int,
    ): Result<Unit> {
        var path = "users/unknown/missionRewards"
        return try {
            val uid = requireUserId()
            val rewardId = "rew_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            path = "users/$uid/missionRewards/$rewardId"

            val safeDayKey = dayKey.takeIf { DAY_KEY_REGEX.matches(it) } ?: DailyMissionManager.todayKey()
            val safeRewardType = if (rewardType == MissionRewardClaimRecord.REWARD_TYPE_CHEST) {
                MissionRewardClaimRecord.REWARD_TYPE_CHEST
            } else {
                MissionRewardClaimRecord.REWARD_TYPE_MISSION
            }
            val safeTemplateId = templateId.trim().ifBlank { "daily_mission" }.take(64)
            val safeGameId = sanitizeMissionGameId(gameId)
            val safeTitle = missionTitle.trim().ifBlank { "GuildHall Reward" }.take(80)
            val safeCoins = coinsAwarded.coerceIn(1, 1000)

            val payload = mapOf<String, Any>(
                "userId" to uid,
                "dayKey" to safeDayKey,
                "rewardType" to safeRewardType,
                "templateId" to safeTemplateId,
                "gameId" to safeGameId,
                "missionTitle" to safeTitle,
                "coinsAwarded" to safeCoins,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            rewardsCollection(uid).document(rewardId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeMissionGameId(gameId: String): String {
        return when {
            gameId == DailyMissionCatalog.ANY_GAME_ID -> DailyMissionCatalog.ANY_GAME_ID
            GameCatalog.gameById(gameId) != null -> gameId
            else -> DailyMissionCatalog.ANY_GAME_ID
        }
    }

    private fun parseDailyMissionsSnapshot(doc: DocumentSnapshot): FirestoreDailyMissionSnapshot? {
        if (!doc.exists()) return null
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null

        val dayKey = (data["dayKey"] as? String).orEmpty()
        val rerollCount = (data["rerollCount"] as? Number)?.toInt() ?: 0
        val guildCoins = (data["guildCoins"] as? Number)?.toInt() ?: 0
        val totalMissionsCompleted = (data["totalMissionsCompleted"] as? Number)?.toInt() ?: 0
        val dailyBonusClaimed = (data["dailyBonusClaimed"] as? Boolean) ?: false
        val streakDays = (data["streakDays"] as? Number)?.toInt() ?: 0
        val lastCompletedDayKey = (data["lastCompletedDayKey"] as? String).orEmpty()
        val createdAt = data["createdAt"] as? Timestamp
        val updatedAt = data["updatedAt"] as? Timestamp

        val rawMissions = data["missions"] as? List<*> ?: emptyList<Any>()
        val missions = rawMissions.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val templateId = (map["templateId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val progress = (map["progress"] as? Number)?.toInt() ?: 0
            val claimed = (map["claimed"] as? Boolean) ?: false
            DailyMissionProgress(
                templateId = templateId,
                progress = progress.coerceAtLeast(0),
                claimed = claimed,
            )
        }

        return FirestoreDailyMissionSnapshot(
            state = DailyMissionsState(
                dayKey = dayKey,
                rerollCount = rerollCount.coerceIn(0, DailyMissionManager.MAX_DAILY_REROLLS),
                missions = missions,
                guildCoins = guildCoins.coerceAtLeast(0),
                totalMissionsCompleted = totalMissionsCompleted.coerceAtLeast(0),
                dailyBonusClaimed = dailyBonusClaimed,
                streakDays = streakDays.coerceAtLeast(0),
                lastCompletedDayKey = lastCompletedDayKey,
            ),
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    private fun parseRewardClaim(doc: DocumentSnapshot): MissionRewardClaimRecord? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return MissionRewardClaimRecord(
            id = doc.id,
            userId = (data["userId"] as? String).orEmpty(),
            dayKey = (data["dayKey"] as? String).orEmpty(),
            rewardType = (data["rewardType"] as? String) ?: MissionRewardClaimRecord.REWARD_TYPE_MISSION,
            templateId = (data["templateId"] as? String).orEmpty(),
            gameId = (data["gameId"] as? String) ?: DailyMissionCatalog.ANY_GAME_ID,
            missionTitle = (data["missionTitle"] as? String).orEmpty(),
            coinsAwarded = (data["coinsAwarded"] as? Number)?.toInt() ?: 0,
            createdAt = data["createdAt"] as? Timestamp,
        )
    }

    companion object {
        const val CURRENT_DOC_ID = "current"
        private val DAY_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    }
}
