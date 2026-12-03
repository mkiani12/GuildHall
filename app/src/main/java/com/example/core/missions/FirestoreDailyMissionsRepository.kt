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
        const val REWARD_TYPE_DAILY_FREE = "DAILY_FREE_COIN"
    }
}

/**
 * Firestore repository for GuildHall's auth-gated, server-verified Daily Missions & Guild Coins:
 * - `/users/{uid}/dailyMissions/current` — live synced missions board & tamper-resistant Guild Coins wallet
 * - `/users/{uid}/missionRewards/{utcDayKey}_{templateId}` — deterministic, immutable reward receipts
 * - `/users/{uid}/coinTransactions/{txId}` — immutable coin spend ledger for in-game purchases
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
            ?: throw IllegalStateException("Please sign in with Google to earn Guild Coins and Daily Missions.")
    }

    private fun currentMissionsDoc(uid: String) =
        db.collection("users").document(uid).collection("dailyMissions").document(CURRENT_DOC_ID)

    private fun rewardsCollection(uid: String) =
        db.collection("users").document(uid).collection("missionRewards")

    private fun transactionsCollection(uid: String) =
        db.collection("users").document(uid).collection("coinTransactions")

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
     * Syncs non-coin mission progress, rerolls, and UTC day rollover to `/users/{uid}/dailyMissions/current`.
     * Never inflates `guildCoins` directly — all coin changes happen exclusively via atomic receipt batches.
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
            val todayUtc = DailyMissionManager.todayKey()
            val normalized = DailyMissionManager.ensureDailyMissions(state, dayKey = todayUtc)
            val sanitizedLastCompleted = normalized.lastCompletedDayKey
                .takeIf { it.isEmpty() || DAY_KEY_REGEX.matches(it) }
                .orEmpty()
            val missionsList = serializeMissionEntries(normalized)
            if (missionsList.isEmpty()) {
                return Result.failure(IllegalArgumentException("No valid daily missions to sync."))
            }

            val existingSnap = docRef.get().await()
            val docExists = existingSnap.exists()

            if (!docExists) {
                // Server anti-cheat rule enforces fresh cloud accounts start strictly at 0 coins & 0 completed
                val createPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "dayKey" to todayUtc,
                    "rerollCount" to normalized.rerollCount.coerceIn(0, 1),
                    "missions" to missionsList,
                    "guildCoins" to 0,
                    "totalMissionsCompleted" to 0,
                    "dailyBonusClaimed" to false,
                    "streakDays" to 0,
                    "lastCompletedDayKey" to "",
                    "lastRewardId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createPayload).await()
            } else {
                val existingStreak = (existingSnap.getLong("streakDays")?.toInt() ?: 0).coerceAtLeast(0)
                val safeStreak = normalized.effectiveStreakDays(todayUtc).coerceIn(0, (existingStreak + 1).coerceAtMost(10_000))
                val updatePayload = mapOf<String, Any>(
                    "dayKey" to todayUtc,
                    "rerollCount" to normalized.rerollCount.coerceIn(0, 1),
                    "missions" to missionsList,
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
     * Atomically creates a deterministic UTC mission slot reward receipt (`/users/{uid}/missionRewards/{utcDay}_slot{0..2}`)
     * and credits the exact server-validated Guild Coin amount onto `/users/{uid}/dailyMissions/current`.
     */
    suspend fun claimMissionAtomically(
        nextState: DailyMissionsState,
        template: DailyMissionTemplate,
        slotIndex: Int,
    ): Result<Int> {
        var path = "users/unknown/missionRewards"
        return try {
            val uid = requireUserId()
            val todayUtc = DailyMissionManager.todayKey()
            val safeSlot = slotIndex.coerceIn(0, 2)
            val rewardId = "${todayUtc}_slot${safeSlot}"
            path = "users/$uid/missionRewards/$rewardId"

            val rewardRef = rewardsCollection(uid).document(rewardId)
            val walletRef = currentMissionsDoc(uid)
            val walletSnap = walletRef.get().await()

            val missionsList = serializeMissionEntries(nextState.copy(dayKey = todayUtc))
            val existingStreak = if (walletSnap.exists()) {
                (walletSnap.getLong("streakDays")?.toInt() ?: 0).coerceAtLeast(0)
            } else 0
            val safeStreak = nextState.effectiveStreakDays(todayUtc)
                .coerceIn(0, (existingStreak + 1).coerceAtMost(10_000))
            val safeLastCompleted = nextState.lastCompletedDayKey
                .takeIf { DAY_KEY_REGEX.matches(it) } ?: todayUtc

            val batch = db.batch()
            batch.set(
                rewardRef,
                mapOf(
                    "userId" to uid,
                    "dayKey" to todayUtc,
                    "rewardType" to MissionRewardClaimRecord.REWARD_TYPE_MISSION,
                    "slotIndex" to safeSlot,
                    "templateId" to template.id,
                    "gameId" to sanitizeMissionGameId(template.gameId),
                    "missionTitle" to template.titleEn.trim().ifBlank { "GuildHall Reward" }.take(80),
                    "coinsAwarded" to template.coinReward,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )

            val newBalance: Int
            if (walletSnap.exists()) {
                val existingCoins = (walletSnap.getLong("guildCoins")?.toInt() ?: 0).coerceAtLeast(0)
                val existingCompleted = (walletSnap.getLong("totalMissionsCompleted")?.toInt() ?: 0).coerceAtLeast(0)
                newBalance = (existingCoins + template.coinReward).coerceAtMost(10_000_000)
                batch.update(
                    walletRef,
                    mapOf(
                        "dayKey" to todayUtc,
                        "missions" to missionsList,
                        "guildCoins" to newBalance,
                        "totalMissionsCompleted" to (existingCompleted + 1).coerceAtMost(100_000),
                        "streakDays" to safeStreak,
                        "lastCompletedDayKey" to safeLastCompleted,
                        "lastRewardId" to rewardId,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                newBalance = template.coinReward
                batch.set(
                    walletRef,
                    mapOf(
                        "userId" to uid,
                        "dayKey" to todayUtc,
                        "rerollCount" to nextState.rerollCount.coerceIn(0, 1),
                        "missions" to missionsList,
                        "guildCoins" to newBalance,
                        "totalMissionsCompleted" to 0,
                        "dailyBonusClaimed" to false,
                        "streakDays" to safeStreak,
                        "lastCompletedDayKey" to safeLastCompleted,
                        "lastRewardId" to rewardId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates today's deterministic Daily Chest receipt (`{utcDay}_daily_chest_bonus`)
     * and credits +100 Guild Coins onto `/users/{uid}/dailyMissions/current`.
     */
    suspend fun claimDailyChestAtomically(
        nextState: DailyMissionsState,
    ): Result<Int> {
        var path = "users/unknown/missionRewards"
        return try {
            val uid = requireUserId()
            val todayUtc = DailyMissionManager.todayKey()
            val rewardId = "${todayUtc}_daily_chest_bonus"
            path = "users/$uid/missionRewards/$rewardId"

            val rewardRef = rewardsCollection(uid).document(rewardId)
            val walletRef = currentMissionsDoc(uid)
            val walletSnap = walletRef.get().await()
            val bonusCoins = DailyMissionManager.DAILY_CHEST_BONUS_COINS
            val missionsList = serializeMissionEntries(nextState.copy(dayKey = todayUtc))
            val existingStreak = if (walletSnap.exists()) {
                (walletSnap.getLong("streakDays")?.toInt() ?: 0).coerceAtLeast(0)
            } else 0
            val safeStreak = nextState.effectiveStreakDays(todayUtc)
                .coerceIn(0, (existingStreak + 1).coerceAtMost(10_000))

            val batch = db.batch()
            batch.set(
                rewardRef,
                mapOf(
                    "userId" to uid,
                    "dayKey" to todayUtc,
                    "rewardType" to MissionRewardClaimRecord.REWARD_TYPE_CHEST,
                    "slotIndex" to -1,
                    "templateId" to "daily_chest_bonus",
                    "gameId" to DailyMissionCatalog.ANY_GAME_ID,
                    "missionTitle" to "Daily Chest Bonus",
                    "coinsAwarded" to bonusCoins,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )

            val existingCoins = if (walletSnap.exists()) {
                (walletSnap.getLong("guildCoins")?.toInt() ?: 0).coerceAtLeast(0)
            } else 0
            val newBalance = (existingCoins + bonusCoins).coerceAtMost(10_000_000)

            if (walletSnap.exists()) {
                batch.update(
                    walletRef,
                    mapOf(
                        "dayKey" to todayUtc,
                        "missions" to missionsList,
                        "guildCoins" to newBalance,
                        "dailyBonusClaimed" to true,
                        "streakDays" to safeStreak,
                        "lastCompletedDayKey" to todayUtc,
                        "lastRewardId" to rewardId,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.set(
                    walletRef,
                    mapOf(
                        "userId" to uid,
                        "dayKey" to todayUtc,
                        "rerollCount" to 0,
                        "missions" to missionsList,
                        "guildCoins" to newBalance,
                        "totalMissionsCompleted" to 0,
                        "dailyBonusClaimed" to true,
                        "streakDays" to safeStreak,
                        "lastCompletedDayKey" to todayUtc,
                        "lastRewardId" to rewardId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically spends Guild Coins for an in-game item, logging an immutable spend receipt
     * at `/users/{uid}/coinTransactions/{txId}` and decrementing the server-verified wallet.
     */
    suspend fun spendCoinsAtomically(itemId: String, cost: Int): Result<Int> {
        if (cost <= 0) return Result.failure(IllegalArgumentException("Item cost must be positive."))
        var path = "users/unknown/coinTransactions"
        return try {
            val uid = requireUserId()
            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            path = "users/$uid/coinTransactions/$txId"
            val walletRef = currentMissionsDoc(uid)
            val walletSnap = walletRef.get().await()
            val currentCoins = (walletSnap.getLong("guildCoins")?.toInt() ?: 0).coerceAtLeast(0)
            if (currentCoins < cost) {
                return Result.failure(IllegalStateException("Insufficient Guild Coins."))
            }
            val nextBalance = currentCoins - cost
            val batch = db.batch()
            batch.set(
                transactionsCollection(uid).document(txId),
                mapOf(
                    "userId" to uid,
                    "itemId" to itemId.trim().ifBlank { "item" }.take(64),
                    "delta" to -cost,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                walletRef,
                mapOf(
                    "guildCoins" to nextBalance,
                    "lastRewardId" to txId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(nextBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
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

        fun sanitizeMissionGameId(gameId: String): String {
            return when {
                gameId == DailyMissionCatalog.ANY_GAME_ID -> DailyMissionCatalog.ANY_GAME_ID
                GameCatalog.gameById(gameId) != null -> gameId
                else -> DailyMissionCatalog.ANY_GAME_ID
            }
        }

        fun serializeMissionEntries(state: DailyMissionsState): List<Map<String, Any>> {
            return state.missions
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
        }
    }
}
