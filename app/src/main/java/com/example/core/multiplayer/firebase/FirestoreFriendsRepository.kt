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
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class PlayerProfileRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val friendCode: String = "",
    val displayName: String = "Guild Player",
    val avatarId: Int = 0,
    val online: Boolean = false,
    val statusText: String = "",
    val activeGameId: String = "",
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    /**
     * Treats a friend as actively online only if their online flag is true and their last
     * heartbeat arrived within the last 3 minutes (prevents stale online indicators if an app is killed).
     */
    fun isEffectivelyOnline(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        if (!online) return false
        val seenMs = lastSeenAt?.toDate()?.time ?: return true
        return (nowEpochMs - seenMs) <= ONLINE_STALE_WINDOW_MS
    }

    companion object {
        const val ONLINE_STALE_WINDOW_MS = 3 * 60 * 1000L
    }
}

@Keep
@IgnoreExtraProperties
data class FriendshipRecord(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val requesterUid: String = "",
    val recipientUid: String = "",
    val requesterName: String = "",
    val requesterAvatarId: Int = 0,
    val recipientName: String = "",
    val recipientAvatarId: Int = 0,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun otherUid(myUid: String): String =
        if (requesterUid == myUid) recipientUid else requesterUid

    fun otherName(myUid: String): String =
        if (requesterUid == myUid) recipientName else requesterName

    fun otherAvatarId(myUid: String): Int =
        if (requesterUid == myUid) recipientAvatarId else requesterAvatarId
}

@Keep
@IgnoreExtraProperties
data class RoomInviteRecord(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderAvatarId: Int = 0,
    val recipientUid: String = "",
    val participantUids: List<String> = emptyList(),
    val roomCode: String = "",
    val gameId: String = GameCatalog.CHINATOWN_ID,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isExpired(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        val tsMs = (updatedAt ?: createdAt)?.toDate()?.time ?: return false
        return (nowEpochMs - tsMs) >= OnlineRoomSummary.INACTIVE_ROOM_AUTO_DESTROY_MS
    }
}

/**
 * Firestore repository for GuildHall's Friends Hub:
 * - Public player profile & live online presence (`/playerProfiles/{uid}`)
 * - Bidirectional friend requests & friendships (`/friendships/{pairId}`)
 * - Direct game room invitations (`/roomInvites/{inviteId}`)
 *
 * Strictly uses `R.string.firestore_database_id`, `FieldValue.serverTimestamp()`,
 * Google Sign-In authentication, and zero-trust aligned queries.
 */
class FirestoreFriendsRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to use GuildHall Friends.")
    }

    /**
     * Upserts the signed-in user's public GuildHall profile and live presence heartbeat.
     * Preserves an immutable deterministic 6-character `friendCode`.
     */
    suspend fun upsertPresence(
        displayName: String,
        avatarId: Int,
        online: Boolean,
        statusText: String = if (online) "In GuildHall" else "Offline",
        activeGameId: String = "",
    ): Result<PlayerProfileRecord> {
        var path = "playerProfiles/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "playerProfiles/$uid"
            val docRef = db.collection("playerProfiles").document(uid)
            val cleanName = displayName.trim().ifBlank { "Guild Player" }.take(40)
            val safeAvatar = avatarId.coerceIn(0, 29)
            val safeStatus = statusText.trim().take(60)
            val safeGameId = if (activeGameId in GameCatalog.registeredGameIds) activeGameId else ""

            val existingSnap = docRef.get().await()
            val friendCode = if (existingSnap.exists()) {
                (existingSnap.getString("friendCode"))
                    ?.takeIf { it.matches(FRIEND_CODE_REGEX) }
                    ?: deriveFriendCode(uid)
            } else {
                deriveFriendCode(uid)
            }

            val payload = mapOf(
                "uid" to uid,
                "friendCode" to friendCode,
                "displayName" to cleanName,
                "avatarId" to safeAvatar,
                "online" to online,
                "statusText" to safeStatus,
                "activeGameId" to safeGameId,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existingSnap.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(
                PlayerProfileRecord(
                    id = uid,
                    uid = uid,
                    friendCode = friendCode,
                    displayName = cleanName,
                    avatarId = safeAvatar,
                    online = online,
                    statusText = safeStatus,
                    activeGameId = safeGameId,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Sends a friend request to another player by their 6-character Guild Friend Code.
     */
    suspend fun sendFriendRequestByCode(
        rawFriendCode: String,
        myDisplayName: String,
        myAvatarId: Int,
    ): Result<String> {
        val code = rawFriendCode.trim().uppercase()
        if (!code.matches(FRIEND_CODE_REGEX)) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character Guild Code."))
        }
        var path = "playerProfiles"
        return try {
            val myUid = requireUserId()
            val lookup = db.collection("playerProfiles")
                .whereEqualTo("friendCode", code)
                .limit(1)
                .get()
                .await()

            val targetDoc = lookup.documents.firstOrNull()
                ?: return Result.failure(IllegalArgumentException("No GuildHall player found with code $code."))

            val target = parseProfileSnapshot(targetDoc)
                ?: return Result.failure(IllegalStateException("Player profile could not be read."))

            if (target.uid == myUid) {
                return Result.failure(IllegalArgumentException("That is your own Guild Code!"))
            }

            val pairId = friendshipPairId(myUid, target.uid)
            path = "friendships/$pairId"
            val docRef = db.collection("friendships").document(pairId)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                val status = existing.getString("status") ?: "PENDING"
                return if (status == "ACCEPTED") {
                    Result.failure(IllegalStateException("You are already friends with ${target.displayName}."))
                } else {
                    Result.failure(IllegalStateException("A friend request with ${target.displayName} is already pending."))
                }
            }

            val sortedMembers = listOf(myUid, target.uid).sorted()
            val payload = mapOf(
                "memberUids" to sortedMembers,
                "requesterUid" to myUid,
                "recipientUid" to target.uid,
                "requesterName" to myDisplayName.trim().ifBlank { "Guild Player" }.take(40),
                "requesterAvatarId" to myAvatarId.coerceIn(0, 29),
                "recipientName" to target.displayName.trim().ifBlank { "Guild Player" }.take(40),
                "recipientAvatarId" to target.avatarId.coerceIn(0, 29),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(target.displayName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Fetches any signed-in player's public GuildHall profile by Firebase UID.
     */
    suspend fun getPlayerProfile(targetUid: String): Result<PlayerProfileRecord?> {
        val path = "playerProfiles/$targetUid"
        return try {
            requireUserId()
            if (targetUid.isBlank()) return Result.success(null)
            val snap = db.collection("playerProfiles").document(targetUid).get().await()
            Result.success(if (snap.exists()) parseProfileSnapshot(snap) else null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Sends a direct friend request by Firebase Auth UID (used from In-Match Player Lists & Profile screens).
     * Rejects self-invites, duplicates, and server-blocked pairs cleanly.
     */
    suspend fun sendFriendRequestByUid(
        targetUid: String,
        targetDisplayName: String,
        targetAvatarId: Int,
        myDisplayName: String,
        myAvatarId: Int,
    ): Result<String> {
        if (targetUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Player is not connected with Google."))
        }
        var path = "friendships"
        return try {
            val myUid = requireUserId()
            if (targetUid == myUid) {
                return Result.failure(IllegalArgumentException("You cannot add yourself as a friend."))
            }
            val pairId = friendshipPairId(myUid, targetUid)
            path = "friendships/$pairId"
            val docRef = db.collection("friendships").document(pairId)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                val status = existing.getString("status") ?: "PENDING"
                return if (status == "ACCEPTED") {
                    Result.failure(IllegalStateException("You are already friends with $targetDisplayName."))
                } else {
                    Result.failure(IllegalStateException("A friend request with $targetDisplayName is already pending."))
                }
            }
            // Prefer latest public profile display name & avatar if available
            val remoteProfile = runCatching {
                db.collection("playerProfiles").document(targetUid).get().await()
            }.getOrNull()?.let { if (it.exists()) parseProfileSnapshot(it) else null }

            val resolvedName = (remoteProfile?.displayName ?: targetDisplayName)
                .trim().ifBlank { "Guild Player" }.take(40)
            val resolvedAvatar = (remoteProfile?.avatarId ?: targetAvatarId).coerceIn(0, 29)

            val sortedMembers = listOf(myUid, targetUid).sorted()
            val payload = mapOf(
                "memberUids" to sortedMembers,
                "requesterUid" to myUid,
                "recipientUid" to targetUid,
                "requesterName" to myDisplayName.trim().ifBlank { "Guild Player" }.take(40),
                "requesterAvatarId" to myAvatarId.coerceIn(0, 29),
                "recipientName" to resolvedName,
                "recipientAvatarId" to resolvedAvatar,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(resolvedName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(
        friendshipId: String,
        myDisplayName: String,
        myAvatarId: Int,
    ): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).update(
                mapOf(
                    "status" to "ACCEPTED",
                    "recipientName" to myDisplayName.trim().ifBlank { "Guild Player" }.take(40),
                    "recipientAvatarId" to myAvatarId.coerceIn(0, 29),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFriendship(friendshipId: String): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Sends a direct game room invitation to a friend.
     */
    suspend fun sendRoomInvite(
        recipientUid: String,
        roomCode: String,
        gameId: String,
        senderName: String,
        senderAvatarId: Int,
    ): Result<String> {
        val cleanCode = roomCode.trim().uppercase()
        if (!cleanCode.matches(FRIEND_CODE_REGEX)) {
            return Result.failure(IllegalArgumentException("Invalid room code."))
        }
        val resolvedGameId = if (gameId in GameCatalog.registeredGameIds) gameId else GameCatalog.CHINATOWN_ID
        val inviteId = "inv_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "roomInvites/$inviteId"
        return try {
            val myUid = requireUserId()
            if (recipientUid == myUid) {
                return Result.failure(IllegalArgumentException("Cannot invite yourself."))
            }
            val payload = mapOf(
                "senderUid" to myUid,
                "senderName" to senderName.trim().ifBlank { "Guild Player" }.take(40),
                "senderAvatarId" to senderAvatarId.coerceIn(0, 29),
                "recipientUid" to recipientUid,
                "participantUids" to listOf(myUid, recipientUid),
                "roomCode" to cleanCode,
                "gameId" to resolvedGameId,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("roomInvites").document(inviteId).set(payload).await()
            Result.success(inviteId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToRoomInvite(inviteId: String, accept: Boolean): Result<Unit> {
        val path = "roomInvites/$inviteId"
        return try {
            requireUserId()
            db.collection("roomInvites").document(inviteId).update(
                mapOf(
                    "status" to if (accept) "ACCEPTED" else "DECLINED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyFriendships(): Flow<List<FriendshipRecord>> = flow {
        val uid = requireUserId()
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { parseFriendshipSnapshot(it) }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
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
                    throw error
                }
        )
    }

    /**
     * Observes live presence & profile updates for up to 20 friend UIDs in real time.
     * Strictly uses `.limit(20)` to align with `firestore.rules`.
     */
    fun observeFriendProfiles(friendUids: List<String>): Flow<Map<String, PlayerProfileRecord>> {
        val distinct = friendUids.filter { it.isNotBlank() }.distinct().take(20)
        if (distinct.isEmpty()) return flowOf(emptyMap())
        return flow {
            val uid = requireUserId()
            val path = "playerProfiles"
            emitAll(
                db.collection("playerProfiles")
                    .whereIn("uid", distinct)
                    .limit(20)
                    .snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { parseProfileSnapshot(it) }
                            .associateBy { it.uid }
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
                        throw error
                    }
            )
        }
    }

    suspend fun deleteExpiredInvite(inviteId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("roomInvites").document(inviteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeMyRoomInvites(): Flow<List<RoomInviteRecord>> = flow {
        val uid = requireUserId()
        val path = "roomInvites"
        emitAll(
            db.collection("roomInvites")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { parseRoomInviteSnapshot(it) }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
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
                    throw error
                }
        )
    }

    private fun parseProfileSnapshot(doc: DocumentSnapshot): PlayerProfileRecord? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val uid = data["uid"] as? String ?: doc.id
        return PlayerProfileRecord(
            id = doc.id,
            uid = uid,
            friendCode = data["friendCode"] as? String ?: deriveFriendCode(uid),
            displayName = data["displayName"] as? String ?: "Guild Player",
            avatarId = (data["avatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            online = data["online"] as? Boolean ?: false,
            statusText = data["statusText"] as? String ?: "",
            activeGameId = data["activeGameId"] as? String ?: "",
            lastSeenAt = data["lastSeenAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }

    private fun parseFriendshipSnapshot(doc: DocumentSnapshot): FriendshipRecord? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val members = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: return null
        val requesterUid = data["requesterUid"] as? String ?: return null
        val recipientUid = data["recipientUid"] as? String ?: return null
        return FriendshipRecord(
            id = doc.id,
            memberUids = members,
            requesterUid = requesterUid,
            recipientUid = recipientUid,
            requesterName = data["requesterName"] as? String ?: "Guild Player",
            requesterAvatarId = (data["requesterAvatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            recipientName = data["recipientName"] as? String ?: "Guild Player",
            recipientAvatarId = (data["recipientAvatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            status = data["status"] as? String ?: "PENDING",
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }

    private fun parseRoomInviteSnapshot(doc: DocumentSnapshot): RoomInviteRecord? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val senderUid = data["senderUid"] as? String ?: return null
        val recipientUid = data["recipientUid"] as? String ?: return null
        val participants = (data["participantUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val roomCode = data["roomCode"] as? String ?: return null
        return RoomInviteRecord(
            id = doc.id,
            senderUid = senderUid,
            senderName = data["senderName"] as? String ?: "Guild Player",
            senderAvatarId = (data["senderAvatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            recipientUid = recipientUid,
            participantUids = participants,
            roomCode = roomCode,
            gameId = (data["gameId"] as? String)?.takeIf { it.isNotBlank() } ?: GameCatalog.CHINATOWN_ID,
            status = data["status"] as? String ?: "PENDING",
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }

    companion object {
        private val FRIEND_CODE_REGEX = Regex("^[A-Z0-9]{6}$")
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun friendshipPairId(uidA: String, uidB: String): String =
            listOf(uidA, uidB).sorted().joinToString("_")

        /**
         * Derives a stable, human-friendly 6-character uppercase Guild Code from a Firebase UID.
         */
        fun deriveFriendCode(uid: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(6)
            for (i in 0 until 6) {
                val idx = (digest[i].toInt() and 0xFF) % CODE_ALPHABET.length
                sb.append(CODE_ALPHABET[idx])
            }
            return sb.toString()
        }
    }
}
