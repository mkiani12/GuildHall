package com.example.core.multiplayer.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class BlockedUserRecord(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val blockedName: String = "Guild Player",
    val blockedAvatarId: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

/**
 * Firestore repository managing `/users/{uid}/blockedUsers/{blockedUid}`.
 * Server-side rules automatically reject friend requests and room invites between blocked pairs,
 * while local consumers filter blocked users from room chat and Walkie-Talkie voice playback.
 */
class FirestoreBlockRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to manage blocked players.")
    }

    fun observeBlockedUsers(): Flow<List<BlockedUserRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/blockedUsers"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("blockedUsers")
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { parseBlockedUser(it) }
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
                    throw (fsErr ?: error)
                }
        )
    }

    /**
     * Blocks [targetUid] and removes any existing friendship between the two users.
     */
    suspend fun blockUser(
        targetUid: String,
        targetName: String,
        targetAvatarId: Int,
    ): Result<Unit> {
        if (targetUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid player ID."))
        }
        var path = "users/unknown/blockedUsers/$targetUid"
        return try {
            val myUid = requireUserId()
            if (targetUid == myUid) {
                return Result.failure(IllegalArgumentException("You cannot block yourself."))
            }
            path = "users/$myUid/blockedUsers/$targetUid"
            val payload = mapOf(
                "blockedUid" to targetUid,
                "blockedName" to targetName.trim().ifBlank { "Guild Player" }.take(40),
                "blockedAvatarId" to targetAvatarId.coerceIn(0, 29),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users")
                .document(myUid)
                .collection("blockedUsers")
                .document(targetUid)
                .set(payload)
                .await()

            // Remove any existing friendship or pending request cleanly (best-effort)
            val pairId = FirestoreFriendsRepository.friendshipPairId(myUid, targetUid)
            runCatching {
                db.collection("friendships").document(pairId).delete().await()
            }
            // Clear any stale call privacy exception (Always Allow / Never Allow) for the blocked user
            runCatching {
                db.collection("users")
                    .document(myUid)
                    .collection("callExceptions")
                    .document(targetUid)
                    .delete()
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> {
        var path = "users/unknown/blockedUsers/$targetUid"
        return try {
            val myUid = requireUserId()
            path = "users/$myUid/blockedUsers/$targetUid"
            db.collection("users")
                .document(myUid)
                .collection("blockedUsers")
                .document(targetUid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun parseBlockedUser(doc: DocumentSnapshot): BlockedUserRecord? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return BlockedUserRecord(
            id = doc.id,
            blockedUid = data["blockedUid"] as? String ?: doc.id,
            blockedName = data["blockedName"] as? String ?: "Guild Player",
            blockedAvatarId = (data["blockedAvatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            createdAt = data["createdAt"] as? Timestamp,
        )
    }
}
