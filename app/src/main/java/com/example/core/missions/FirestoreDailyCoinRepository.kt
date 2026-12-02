package com.example.core.missions

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.core.multiplayer.firebase.OperationType
import com.example.core.multiplayer.firebase.handleFirestoreError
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
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Keep
@IgnoreExtraProperties
data class DailyCoinClaimRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val utcDayKey: String = "",
    val streakDay: Int = 1,
    val coinsAwarded: Int = 25,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class DailyCoinStreakStatus(
    val todayUtcKey: String = DailyCoinSchedule.utcDayKey(),
    val claimedToday: Boolean = false,
    val claimedTodayCoins: Int = 0,
    val currentStreakDay: Int = 0, // 0 if no active streak yet, 1..7 if claimed today or yesterday
    val nextClaimDay: Int = 1,     // 1..7 day tier to be granted on next claim
    val nextClaimCoins: Int = DailyCoinSchedule.rewardForDay(1),
    val recentClaims: List<DailyCoinClaimRecord> = emptyList(),
) {
    val canClaimToday: Boolean get() = !claimedToday
    val nextClaimStreakDay: Int get() = nextClaimDay
    val nextClaimReward: Int get() = nextClaimCoins
}

/**
 * Pure UTC calendar math and 7-day escalating reward table matching `firestore.rules` 1:1.
 * Day 1: 25, Day 2: 40, Day 3: 55, Day 4: 75, Day 5: 100, Day 6: 125, Day 7: 150 Guild Coins.
 */
object DailyCoinSchedule {
    val REWARDS: List<Int> = listOf(25, 40, 55, 75, 100, 125, 150)

    fun rewardForDay(streakDay: Int): Int =
        REWARDS.getOrNull(streakDay - 1) ?: REWARDS.first()

    fun utcDayKey(nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = nowEpochMs
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun previousUtcDayKey(utcDayKey: String): String {
        val parts = utcDayKey.split("-")
        if (parts.size != 3) return ""
        val y = parts[0].toIntOrNull() ?: return ""
        val m = parts[1].toIntOrNull() ?: return ""
        val d = parts[2].toIntOrNull() ?: return ""
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun secondsUntilNextUtcMidnight(nowEpochMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = nowEpochMs
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return ((cal.timeInMillis - nowEpochMs) / 1000L).coerceAtLeast(1L)
    }

    fun formatCountdown(secondsRemaining: Long): String {
        val safe = secondsRemaining.coerceAtLeast(0L)
        val hrs = safe / 3600L
        val mins = (safe % 3600L) / 60L
        val secs = safe % 60L
        return String.format(Locale.US, "%02d:%02d:%02d UTC", hrs, mins, secs)
    }

    fun formatCountdownToNextUtcDay(nowEpochMs: Long = System.currentTimeMillis()): String =
        formatCountdown(secondsUntilNextUtcMidnight(nowEpochMs))

    fun computeStatus(
        claims: List<DailyCoinClaimRecord>,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): DailyCoinStreakStatus {
        val today = utcDayKey(nowEpochMs)
        val yesterday = previousUtcDayKey(today)
        val byDay = claims.associateBy { it.utcDayKey.ifBlank { it.id } }
        val todayClaim = byDay[today]
        val yesterdayClaim = byDay[yesterday]

        return if (todayClaim != null) {
            val todayDay = todayClaim.streakDay.coerceIn(1, 7)
            val tomorrowDay = if (todayDay >= 7) 1 else todayDay + 1
            DailyCoinStreakStatus(
                todayUtcKey = today,
                claimedToday = true,
                claimedTodayCoins = todayClaim.coinsAwarded,
                currentStreakDay = todayDay,
                nextClaimDay = tomorrowDay,
                nextClaimCoins = rewardForDay(tomorrowDay),
                recentClaims = claims,
            )
        } else if (yesterdayClaim != null) {
            val yDay = yesterdayClaim.streakDay.coerceIn(1, 7)
            val nextDay = if (yDay >= 7) 1 else yDay + 1
            DailyCoinStreakStatus(
                todayUtcKey = today,
                claimedToday = false,
                claimedTodayCoins = 0,
                currentStreakDay = yDay,
                nextClaimDay = nextDay,
                nextClaimCoins = rewardForDay(nextDay),
                recentClaims = claims,
            )
        } else {
            DailyCoinStreakStatus(
                todayUtcKey = today,
                claimedToday = false,
                claimedTodayCoins = 0,
                currentStreakDay = 0,
                nextClaimDay = 1,
                nextClaimCoins = rewardForDay(1),
                recentClaims = claims,
            )
        }
    }
}

/**
 * Firestore repository for Server-UTC-Verified 7-Day Escalating Daily Free Coins
 * (`/users/{uid}/dailyCoinClaims/{utcDayKey}` paired atomically with `/users/{uid}/dailyMissions/current`).
 */
class FirestoreDailyCoinRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to claim Daily Free Coins.")
    }

    private fun claimsCollection(uid: String) =
        db.collection("users").document(uid).collection("dailyCoinClaims")

    private fun walletDoc(uid: String) =
        db.collection("users").document(uid).collection("dailyMissions")
            .document(FirestoreDailyMissionsRepository.CURRENT_DOC_ID)

    fun observeRecentClaims(uid: String): Flow<List<DailyCoinClaimRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/dailyCoinClaims"
        emitAll(
            claimsCollection(uid)
                .orderBy("utcDayKey", Query.Direction.DESCENDING)
                .limit(14L)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc -> parseClaim(doc) }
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
     * Atomically creates today's server-UTC-verified DailyCoinClaim receipt and credits the user's
     * Guild Coins purse in `/users/{uid}/dailyMissions/current`.
     * Firestore Security Rules independently reject duplicate claims, tampered device clocks,
     * and invalid streak jumps.
     */
    suspend fun claimTodayFreeCoins(
        fallbackMissionsState: DailyMissionsState,
    ): Result<DailyCoinClaimRecord> {
        var path = "users/unknown/dailyCoinClaims"
        return try {
            val uid = requireUserId()
            val today = DailyCoinSchedule.utcDayKey()
            val yesterday = DailyCoinSchedule.previousUtcDayKey(today)
            path = "users/$uid/dailyCoinClaims/$today"

            val todayRef = claimsCollection(uid).document(today)
            val todaySnap = todayRef.get().await()
            if (todaySnap.exists()) {
                return Result.failure(IllegalStateException("Today's UTC Daily Free Coins have already been claimed."))
            }

            val yestSnap = claimsCollection(uid).document(yesterday).get().await()
            val yestDay = if (yestSnap.exists()) {
                (yestSnap.getLong("streakDay")?.toInt() ?: 0).coerceIn(1, 7)
            } else {
                0
            }
            val nextStreakDay = if (yestDay in 1..6) yestDay + 1 else 1
            val coinsAwarded = DailyCoinSchedule.rewardForDay(nextStreakDay)

            val walletRef = walletDoc(uid)
            val walletSnap = walletRef.get().await()

            val batch = db.batch()
            val claimPayload = mapOf(
                "userId" to uid,
                "utcDayKey" to today,
                "streakDay" to nextStreakDay,
                "coinsAwarded" to coinsAwarded,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            batch.set(todayRef, claimPayload)

            if (walletSnap.exists()) {
                val existingCoins = (walletSnap.getLong("guildCoins")?.toInt() ?: 0).coerceAtLeast(0)
                batch.update(
                    walletRef,
                    mapOf(
                        "guildCoins" to (existingCoins + coinsAwarded).coerceAtMost(10_000_000),
                        "lastRewardId" to today,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                val ensured = DailyMissionManager.ensureDailyMissions(fallbackMissionsState, dayKey = today)
                val missionsList = FirestoreDailyMissionsRepository.serializeMissionEntries(ensured)
                batch.set(
                    walletRef,
                    mapOf(
                        "userId" to uid,
                        "dayKey" to today,
                        "rerollCount" to 0,
                        "missions" to missionsList,
                        "guildCoins" to coinsAwarded,
                        "totalMissionsCompleted" to 0,
                        "dailyBonusClaimed" to false,
                        "streakDays" to 0,
                        "lastCompletedDayKey" to "",
                        "lastRewardId" to today,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(
                DailyCoinClaimRecord(
                    id = today,
                    userId = uid,
                    utcDayKey = today,
                    streakDay = nextStreakDay,
                    coinsAwarded = coinsAwarded,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun parseClaim(doc: DocumentSnapshot): DailyCoinClaimRecord? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return DailyCoinClaimRecord(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            utcDayKey = data["utcDayKey"] as? String ?: doc.id,
            streakDay = (data["streakDay"] as? Number)?.toInt()?.coerceIn(1, 7) ?: 1,
            coinsAwarded = (data["coinsAwarded"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 25,
            createdAt = data["createdAt"] as? Timestamp,
        )
    }
}
