package com.example.core.multiplayer.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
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
import kotlin.math.roundToInt

enum class LeaderboardGameFilter(
    val orderField: String,
    val gameId: String?,
    val labelEn: String,
    val labelFa: String,
) {
    ALL("ratingPoints", null, "All Games", "همه بازی‌ها"),
    RISK("riskPoints", GameCatalog.RISK_ID, "Risk", "ریسک"),
    CHINATOWN("chinatownPoints", GameCatalog.CHINATOWN_ID, "Chinatown", "محله چینی‌ها"),
    MARS("marsPoints", GameCatalog.MARS_ID, "Mars", "مریخ"),
    DEAD_OF_WINTER("gamePoints.${GameCatalog.DEAD_OF_WINTER_ID}", GameCatalog.DEAD_OF_WINTER_ID, "Dead of Winter", "مردگان زمستان"),
    SHELEM("gamePoints.${GameCatalog.SHELEM_ID}", GameCatalog.SHELEM_ID, "Shelem", "شلم"),
    HOKM("gamePoints.${GameCatalog.HOKM_ID}", GameCatalog.HOKM_ID, "Hokm", "حکم"),
    HEARTS("gamePoints.${GameCatalog.HEARTS_ID}", GameCatalog.HEARTS_ID, "Hearts", "دل"),
    HAFT_KHABIS("gamePoints.${GameCatalog.HAFT_KHABIS_ID}", GameCatalog.HAFT_KHABIS_ID, "Haft Khabis", "هفت خبیث"),
    MONOPOLY("gamePoints.${GameCatalog.MONOPOLY_ID}", GameCatalog.MONOPOLY_ID, "Monopoly", "مونوپولی"),
    CATAN("gamePoints.${GameCatalog.CATAN_ID}", GameCatalog.CATAN_ID, "Catan", "کاتان"),
    WINGSPAN("gamePoints.${GameCatalog.WINGSPAN_ID}", GameCatalog.WINGSPAN_ID, "Wingspan", "وینگ‌اسپن"),
    POWERGRID("gamePoints.${GameCatalog.POWERGRID_ID}", GameCatalog.POWERGRID_ID, "Power Grid", "شبکه برق");

    fun label(isPersian: Boolean): String = if (isPersian) labelFa else labelEn
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "Guild Player",
    val avatarId: Int = 0,
    val totalOnlineWins: Int = 0,
    val totalOnlineMatches: Int = 0,
    val ratingPoints: Int = 0,
    val riskWins: Int = 0,
    val riskMatches: Int = 0,
    val riskPoints: Int = 0,
    val chinatownWins: Int = 0,
    val chinatownMatches: Int = 0,
    val chinatownPoints: Int = 0,
    val marsWins: Int = 0,
    val marsMatches: Int = 0,
    val marsPoints: Int = 0,
    val gameWins: Map<String, Int> = emptyMap(),
    val gameMatches: Map<String, Int> = emptyMap(),
    val gamePoints: Map<String, Int> = emptyMap(),
    val lastMatchRoomId: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun winsFor(filter: LeaderboardGameFilter): Int = when (filter) {
        LeaderboardGameFilter.ALL -> totalOnlineWins
        LeaderboardGameFilter.RISK -> riskWins
        LeaderboardGameFilter.CHINATOWN -> chinatownWins
        LeaderboardGameFilter.MARS -> marsWins
        else -> filter.gameId?.let { gameWins[it] } ?: 0
    }

    fun matchesFor(filter: LeaderboardGameFilter): Int = when (filter) {
        LeaderboardGameFilter.ALL -> totalOnlineMatches
        LeaderboardGameFilter.RISK -> riskMatches
        LeaderboardGameFilter.CHINATOWN -> chinatownMatches
        LeaderboardGameFilter.MARS -> marsMatches
        else -> filter.gameId?.let { gameMatches[it] } ?: 0
    }

    fun pointsFor(filter: LeaderboardGameFilter): Int = when (filter) {
        LeaderboardGameFilter.ALL -> ratingPoints
        LeaderboardGameFilter.RISK -> riskPoints
        LeaderboardGameFilter.CHINATOWN -> chinatownPoints
        LeaderboardGameFilter.MARS -> marsPoints
        else -> filter.gameId?.let { gamePoints[it] } ?: 0
    }

    fun winRatePercent(filter: LeaderboardGameFilter = LeaderboardGameFilter.ALL): Int {
        val m = matchesFor(filter)
        if (m <= 0) return 0
        return ((winsFor(filter).toFloat() / m.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    val onlineWins: Int get() = totalOnlineWins
    val onlineMatches: Int get() = totalOnlineMatches
    val riskWinRatePercent: Int get() = winRatePercent(LeaderboardGameFilter.RISK)
    val chinatownWinRatePercent: Int get() = winRatePercent(LeaderboardGameFilter.CHINATOWN)
    val marsWinRatePercent: Int get() = winRatePercent(LeaderboardGameFilter.MARS)
}

/**
 * Firestore repository for GuildHall's Global Online Leaderboard (`/leaderboard/{uid}`).
 * Enforces bounded per-match increments across all 10 GuildHall games matching `firestore.rules`.
 */
class FirestoreLeaderboardRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to view the Global Leaderboard.")
    }

    fun observeTopLeaderboard(
        filter: LeaderboardGameFilter,
        limit: Long = 50L,
    ): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val safeLimit = limit.coerceIn(1L, 50L)
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .orderBy(filter.orderField, Query.Direction.DESCENDING)
                .limit(safeLimit)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { parseEntry(it) }
                        .filter { it.matchesFor(filter) > 0 || it.pointsFor(filter) > 0 }
                        .sortedWith(
                            compareByDescending<LeaderboardEntry> { it.pointsFor(filter) }
                                .thenByDescending { it.winsFor(filter) }
                                .thenByDescending { it.winRatePercent(filter) }
                        )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw (fsErr ?: error)
                }
        )
    }

    fun observePlayerEntry(targetUid: String): Flow<LeaderboardEntry?> = flow {
        val uid = requireUserId()
        if (targetUid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "leaderboard/$targetUid"
        emitAll(
            db.collection("leaderboard")
                .document(targetUid)
                .snapshots()
                .map { doc -> if (doc.exists()) parseEntry(doc) else null }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw (fsErr ?: error)
                }
        )
    }

    suspend fun getPlayerEntry(targetUid: String): Result<LeaderboardEntry?> {
        val path = "leaderboard/$targetUid"
        return try {
            requireUserId()
            val snap = db.collection("leaderboard").document(targetUid).get().await()
            Result.success(if (snap.exists()) parseEntry(snap) else null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Keeps the signed-in user's display name and selected pixel-art avatar synchronized on the leaderboard.
     */
    suspend fun syncProfileIdentity(displayName: String, avatarId: Int): Result<Unit> {
        var path = "leaderboard/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "leaderboard/$uid"
            val docRef = db.collection("leaderboard").document(uid)
            val cleanName = displayName.trim().ifBlank { "Guild Player" }.take(40)
            val safeAvatar = avatarId.coerceIn(0, 29)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "avatarId" to safeAvatar,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to cleanName,
                        "avatarId" to safeAvatar,
                        "totalOnlineWins" to 0,
                        "totalOnlineMatches" to 0,
                        "ratingPoints" to 0,
                        "riskWins" to 0,
                        "riskMatches" to 0,
                        "riskPoints" to 0,
                        "chinatownWins" to 0,
                        "chinatownMatches" to 0,
                        "chinatownPoints" to 0,
                        "marsWins" to 0,
                        "marsMatches" to 0,
                        "marsPoints" to 0,
                        "gameWins" to emptyMap<String, Int>(),
                        "gameMatches" to emptyMap<String, Int>(),
                        "gamePoints" to emptyMap<String, Int>(),
                        "lastMatchRoomId" to "",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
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
     * Records a completed online match result atomically paired with an immutable finished-room receipt
     * at `/users/{uid}/onlineMatchReceipts/{roomCode}` so Firestore rules verify the match actually
     * finished and prevent replay or fabricated stat farming across all 10 GuildHall games.
     */
    suspend fun recordOnlineMatchResult(
        roomCode: String,
        gameId: String,
        won: Boolean,
        playerCount: Int,
        rank: Int,
        displayName: String,
        avatarId: Int,
    ): Result<LeaderboardEntry> {
        var path = "leaderboard/unauthenticated"
        return try {
            val uid = requireUserId()
            val normalizedRoomCode = roomCode.trim().uppercase()
            if (!ROOM_CODE_REGEX.matches(normalizedRoomCode)) {
                return Result.failure(IllegalArgumentException("Valid online room code required for leaderboard updates."))
            }
            val normalizedGameId = gameId.trim()
            if (normalizedGameId !in SUPPORTED_ONLINE_GAME_IDS) {
                return Result.failure(IllegalArgumentException("Unsupported online leaderboard gameId: $normalizedGameId"))
            }
            path = "leaderboard/$uid"
            val docRef = db.collection("leaderboard").document(uid)
            val receiptRef = db.collection("users")
                .document(uid)
                .collection("onlineMatchReceipts")
                .document(normalizedRoomCode)
            val cleanName = displayName.trim().ifBlank { "Guild Player" }.take(40)
            val safeAvatar = avatarId.coerceIn(0, 29)
            val pointsDelta = calculateOnlineRatingPoints(
                won = won,
                playerCount = playerCount,
                rank = rank,
            )
            val isRisk = normalizedGameId == GameCatalog.RISK_ID
            val isMars = normalizedGameId == GameCatalog.MARS_ID
            val isChinatown = normalizedGameId == GameCatalog.CHINATOWN_ID
            val isExtendedGame = !isRisk && !isMars && !isChinatown

            val existingSnap = docRef.get().await()
            val cur = if (existingSnap.exists()) parseEntry(existingSnap) else null

            val nextRiskMatches = (cur?.riskMatches ?: 0) + if (isRisk) 1 else 0
            val nextRiskWins = (cur?.riskWins ?: 0) + if (isRisk && won) 1 else 0
            val nextRiskPoints = (cur?.riskPoints ?: 0) + if (isRisk) pointsDelta else 0

            val nextCtMatches = (cur?.chinatownMatches ?: 0) + if (isChinatown) 1 else 0
            val nextCtWins = (cur?.chinatownWins ?: 0) + if (isChinatown && won) 1 else 0
            val nextCtPoints = (cur?.chinatownPoints ?: 0) + if (isChinatown) pointsDelta else 0

            val nextMarsMatches = (cur?.marsMatches ?: 0) + if (isMars) 1 else 0
            val nextMarsWins = (cur?.marsWins ?: 0) + if (isMars && won) 1 else 0
            val nextMarsPoints = (cur?.marsPoints ?: 0) + if (isMars) pointsDelta else 0

            val nextGameMatches = (cur?.gameMatches ?: emptyMap()).toMutableMap()
            val nextGameWins = (cur?.gameWins ?: emptyMap()).toMutableMap()
            val nextGamePoints = (cur?.gamePoints ?: emptyMap()).toMutableMap()
            if (isExtendedGame) {
                nextGameMatches[normalizedGameId] = (nextGameMatches[normalizedGameId] ?: 0) + 1
                nextGameWins[normalizedGameId] = (nextGameWins[normalizedGameId] ?: 0) + if (won) 1 else 0
                nextGamePoints[normalizedGameId] = (nextGamePoints[normalizedGameId] ?: 0) + pointsDelta
            }

            val nextTotalMatches = (cur?.totalOnlineMatches ?: 0) + 1
            val nextTotalWins = (cur?.totalOnlineWins ?: 0) + if (won) 1 else 0
            val nextTotalPoints = (cur?.ratingPoints ?: 0) + pointsDelta

            val receiptPayload = mapOf(
                "userId" to uid,
                "roomId" to normalizedRoomCode,
                "gameId" to normalizedGameId,
                "won" to won,
                "pointsAwarded" to pointsDelta,
                "createdAt" to FieldValue.serverTimestamp(),
            )

            val payload = mapOf(
                "uid" to uid,
                "displayName" to cleanName,
                "avatarId" to safeAvatar,
                "totalOnlineWins" to nextTotalWins,
                "totalOnlineMatches" to nextTotalMatches,
                "ratingPoints" to nextTotalPoints,
                "riskWins" to nextRiskWins,
                "riskMatches" to nextRiskMatches,
                "riskPoints" to nextRiskPoints,
                "chinatownWins" to nextCtWins,
                "chinatownMatches" to nextCtMatches,
                "chinatownPoints" to nextCtPoints,
                "marsWins" to nextMarsWins,
                "marsMatches" to nextMarsMatches,
                "marsPoints" to nextMarsPoints,
                "gameWins" to nextGameWins,
                "gameMatches" to nextGameMatches,
                "gamePoints" to nextGamePoints,
                "lastMatchRoomId" to normalizedRoomCode,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val batch = db.batch()
            batch.set(receiptRef, receiptPayload)
            if (cur == null) {
                batch.set(docRef, payload)
            } else {
                batch.update(docRef, payload)
            }
            batch.commit().await()
            Result.success(
                LeaderboardEntry(
                    id = uid,
                    uid = uid,
                    displayName = cleanName,
                    avatarId = safeAvatar,
                    totalOnlineWins = nextTotalWins,
                    totalOnlineMatches = nextTotalMatches,
                    ratingPoints = nextTotalPoints,
                    riskWins = nextRiskWins,
                    riskMatches = nextRiskMatches,
                    riskPoints = nextRiskPoints,
                    chinatownWins = nextCtWins,
                    chinatownMatches = nextCtMatches,
                    chinatownPoints = nextCtPoints,
                    marsWins = nextMarsWins,
                    marsMatches = nextMarsMatches,
                    marsPoints = nextMarsPoints,
                    gameWins = nextGameWins,
                    gameMatches = nextGameMatches,
                    gamePoints = nextGamePoints,
                    lastMatchRoomId = normalizedRoomCode,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun parseIntMap(raw: Any?): Map<String, Int> {
        val map = raw as? Map<*, *> ?: return emptyMap()
        return buildMap {
            for ((k, v) in map) {
                val key = k as? String ?: continue
                val value = (v as? Number)?.toInt()?.coerceAtLeast(0) ?: continue
                put(key, value)
            }
        }
    }

    private fun parseEntry(doc: DocumentSnapshot): LeaderboardEntry? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val uid = data["uid"] as? String ?: doc.id
        return LeaderboardEntry(
            id = doc.id,
            uid = uid,
            displayName = data["displayName"] as? String ?: "Guild Player",
            avatarId = (data["avatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            totalOnlineWins = (data["totalOnlineWins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            totalOnlineMatches = (data["totalOnlineMatches"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            ratingPoints = (data["ratingPoints"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            riskWins = (data["riskWins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            riskMatches = (data["riskMatches"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            riskPoints = (data["riskPoints"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            chinatownWins = (data["chinatownWins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            chinatownMatches = (data["chinatownMatches"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            chinatownPoints = (data["chinatownPoints"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            marsWins = (data["marsWins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            marsMatches = (data["marsMatches"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            marsPoints = (data["marsPoints"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            gameWins = parseIntMap(data["gameWins"]),
            gameMatches = parseIntMap(data["gameMatches"]),
            gamePoints = parseIntMap(data["gamePoints"]),
            lastMatchRoomId = (data["lastMatchRoomId"] as? String).orEmpty(),
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }

    companion object {
        const val MAX_POINTS_PER_MATCH = 150
        private val ROOM_CODE_REGEX = Regex("^[A-Z0-9]{6}$")
        val SUPPORTED_ONLINE_GAME_IDS: Set<String> = setOf(
            GameCatalog.CHINATOWN_ID,
            GameCatalog.RISK_ID,
            GameCatalog.MARS_ID,
            GameCatalog.DEAD_OF_WINTER_ID,
            GameCatalog.SHELEM_ID,
            GameCatalog.HOKM_ID,
            GameCatalog.HEARTS_ID,
            GameCatalog.HAFT_KHABIS_ID,
            GameCatalog.MONOPOLY_ID,
            GameCatalog.CATAN_ID,
            GameCatalog.WINGSPAN_ID,
            GameCatalog.POWERGRID_ID,
        )

        fun calculateOnlineRatingPoints(
            won: Boolean,
            playerCount: Int,
            rank: Int,
        ): Int {
            val safePlayers = playerCount.coerceIn(2, 6)
            return if (won) {
                (70 + (safePlayers - 2) * 20).coerceIn(70, MAX_POINTS_PER_MATCH)
            } else {
                when (rank) {
                    2 -> 35
                    3 -> 20
                    else -> 15
                }
            }
        }
    }
}
