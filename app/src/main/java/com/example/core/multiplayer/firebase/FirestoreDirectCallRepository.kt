package com.example.core.multiplayer.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.core.voice.DirectCallLogic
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

/**
 * Telegram-inspired base call privacy tier stored in `/users/{uid}/callPrivacy/settings`.
 */
enum class CallPrivacyWhoCanCall(val wireValue: String) {
    FRIENDS("FRIENDS"),
    NOBODY("NOBODY");

    companion object {
        fun fromWire(raw: String?): CallPrivacyWhoCanCall =
            entries.firstOrNull { it.wireValue == raw } ?: FRIENDS
    }
}

/**
 * Per-friend call privacy override stored in `/users/{uid}/callExceptions/{targetUid}`.
 * - [ALWAYS_ALLOW]: Allows this friend to call even when base tier is [CallPrivacyWhoCanCall.NOBODY].
 * - [NEVER_ALLOW]: Bans this friend from calling without blocking or unfriending them.
 */
enum class CallExceptionRule(val wireValue: String) {
    ALWAYS_ALLOW("ALWAYS_ALLOW"),
    NEVER_ALLOW("NEVER_ALLOW");

    companion object {
        fun fromWire(raw: String?): CallExceptionRule? =
            entries.firstOrNull { it.wireValue == raw }
    }
}

@Keep
@IgnoreExtraProperties
data class CallPrivacySettingsRecord(
    val userId: String = "",
    val whoCanCall: String = CallPrivacyWhoCanCall.FRIENDS.wireValue,
    val inMatchDnd: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun tier(): CallPrivacyWhoCanCall = CallPrivacyWhoCanCall.fromWire(whoCanCall)
}

@Keep
@IgnoreExtraProperties
data class CallExceptionRecord(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val targetName: String = "Guild Player",
    val targetAvatarId: Int = 0,
    val rule: String = CallExceptionRule.NEVER_ALLOW.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun ruleEnum(): CallExceptionRule =
        CallExceptionRule.fromWire(rule) ?: CallExceptionRule.NEVER_ALLOW
}

@Keep
@IgnoreExtraProperties
data class DirectCallRecord(
    @DocumentId val id: String = "",
    val callId: String = "",
    val callerUid: String = "",
    val callerName: String = "Guild Player",
    val callerAvatarId: Int = 0,
    val calleeUid: String = "",
    val calleeName: String = "Guild Player",
    val calleeAvatarId: Int = 0,
    val participantUids: List<String> = emptyList(),
    val status: String = DirectCallStatus.RINGING,
    val endedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun partnerUid(myUid: String): String =
        if (callerUid == myUid) calleeUid else callerUid

    fun partnerName(myUid: String): String =
        if (callerUid == myUid) calleeName else callerName

    fun partnerAvatarId(myUid: String): Int =
        if (callerUid == myUid) calleeAvatarId else callerAvatarId

    fun isTerminal(): Boolean = status !in setOf(DirectCallStatus.RINGING, DirectCallStatus.ACTIVE)

    fun updatedAtEpochMs(): Long =
        updatedAt?.toDate()?.time ?: createdAt?.toDate()?.time ?: 0L
}

object DirectCallStatus {
    const val RINGING = "RINGING"
    const val ACTIVE = "ACTIVE"
    const val DECLINED = "DECLINED"
    const val ENDED = "ENDED"
    const val MISSED = "MISSED"
    const val BUSY = "BUSY"
}

/**
 * Typed failure returned whenever the server privacy gate rejects a direct call
 * (whether due to `NOBODY`, Call-Ban, Block, In-Match DND, or non-friend status),
 * intentionally revealing no private reason to the caller.
 */
class DirectCallUnavailableException(
    val calleeName: String,
    cause: Throwable? = null,
) : Exception("Calls unavailable — $calleeName isn't accepting calls right now.", cause)

/**
 * Pure domain evaluator mirroring `firestore.rules` `canInitiateDirectCall(...)` for local
 * policy preview, badges, and deterministic JVM unit tests.
 */
object CallPrivacyPolicyEvaluator {
    fun canFriendCallUser(
        isBlockedBetween: Boolean,
        isAcceptedFriend: Boolean,
        whoCanCall: CallPrivacyWhoCanCall,
        exceptionRule: CallExceptionRule?,
        inMatchDnd: Boolean,
        isUserInMatch: Boolean,
    ): Boolean {
        if (isBlockedBetween) return false
        if (!isAcceptedFriend) return false
        if (exceptionRule == CallExceptionRule.NEVER_ALLOW) return false
        val tierAllows = when (whoCanCall) {
            CallPrivacyWhoCanCall.FRIENDS -> true
            CallPrivacyWhoCanCall.NOBODY -> exceptionRule == CallExceptionRule.ALWAYS_ALLOW
        }
        if (!tierAllows) return false
        if (inMatchDnd && isUserInMatch) return false
        return true
    }
}

/**
 * Firestore repository managing Telegram-inspired Call Privacy Settings, Call Exceptions
 * (Always Allow / Never Allow Call-Ban without blocking), and 1-to-1 Direct Online Friend Calls.
 */
class FirestoreDirectCallRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to use Direct Voice Calls.")
    }

    fun observeMyCallPrivacy(): Flow<CallPrivacySettingsRecord> = flow {
        val uid = requireUserId()
        val path = "users/$uid/callPrivacy/settings"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("callPrivacy")
                .document("settings")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        CallPrivacySettingsRecord(
                            userId = uid,
                            whoCanCall = CallPrivacyWhoCanCall.FRIENDS.wireValue,
                            inMatchDnd = false,
                        )
                    } else {
                        parseCallPrivacy(snap, uid)
                    }
                }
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

    fun observeMyCallExceptions(): Flow<List<CallExceptionRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/callExceptions"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("callExceptions")
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { parseCallException(it) }
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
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

    suspend fun updateCallPrivacy(
        whoCanCall: CallPrivacyWhoCanCall,
        inMatchDnd: Boolean,
    ): Result<Unit> {
        var path = "users/unknown/callPrivacy/settings"
        return try {
            val uid = requireUserId()
            path = "users/$uid/callPrivacy/settings"
            val docRef = db.collection("users")
                .document(uid)
                .collection("callPrivacy")
                .document("settings")
            val existing = runCatching { docRef.get().await() }.getOrNull()
            val payload = mapOf(
                "userId" to uid,
                "whoCanCall" to whoCanCall.wireValue,
                "inMatchDnd" to inMatchDnd,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existing != null && existing.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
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
     * Upserts a friend into either [CallExceptionRule.ALWAYS_ALLOW] or [CallExceptionRule.NEVER_ALLOW]
     * (mutually exclusive — stored under `/users/{uid}/callExceptions/{targetUid}`).
     */
    suspend fun setCallException(
        targetUid: String,
        targetName: String,
        targetAvatarId: Int,
        rule: CallExceptionRule,
    ): Result<Unit> {
        if (targetUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid player ID."))
        }
        var path = "users/unknown/callExceptions/$targetUid"
        return try {
            val myUid = requireUserId()
            if (targetUid == myUid) {
                return Result.failure(IllegalArgumentException("You cannot add yourself to call exceptions."))
            }
            path = "users/$myUid/callExceptions/$targetUid"
            val docRef = db.collection("users")
                .document(myUid)
                .collection("callExceptions")
                .document(targetUid)
            val cleanName = targetName.trim().ifBlank { "Guild Player" }.take(40)
            val safeAvatar = targetAvatarId.coerceIn(0, 29)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                // Preserve immutable createdAt on rule updates per firestore.rules
                docRef.update(
                    mapOf(
                        "targetName" to cleanName,
                        "targetAvatarId" to safeAvatar,
                        "rule" to rule.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "targetUid" to targetUid,
                        "targetName" to cleanName,
                        "targetAvatarId" to safeAvatar,
                        "rule" to rule.wireValue,
                        "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun removeCallException(targetUid: String): Result<Unit> {
        if (targetUid.isBlank()) return Result.success(Unit)
        var path = "users/unknown/callExceptions/$targetUid"
        return try {
            val myUid = requireUserId()
            path = "users/$myUid/callExceptions/$targetUid"
            db.collection("users")
                .document(myUid)
                .collection("callExceptions")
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

    /**
     * Observes the signed-in user's direct friend calls (`limit(20)` per `firestore.rules`, no composite index).
     */
    fun observeMyDirectCalls(): Flow<List<DirectCallRecord>> = flow {
        val uid = requireUserId()
        val path = "directCalls"
        emitAll(
            db.collection("directCalls")
                .whereArrayContains("participantUids", uid)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { parseDirectCall(it) }
                        .sortedByDescending { it.updatedAtEpochMs().takeIf { ts -> ts > 0L } ?: Long.MAX_VALUE }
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
     * Initiates a 1-to-1 direct voice call to an online friend.
     * Server-side Firestore rules enforce friendship, bidirectional blocks, Call Privacy tier,
     * Always/Never Allow exceptions, and In-Match DND without revealing private reasons.
     */
    suspend fun initiateDirectCall(
        callerName: String,
        callerAvatarId: Int,
        calleeUid: String,
        calleeName: String,
        calleeAvatarId: Int,
    ): Result<DirectCallRecord> {
        val cleanCalleeName = calleeName.trim().ifBlank { "Guild Player" }.take(40)
        if (calleeUid.isBlank()) {
            return Result.failure(DirectCallUnavailableException(cleanCalleeName))
        }
        val callId = DirectCallLogic.generateSortableCallId()
        val path = "directCalls/$callId"
        return try {
            val myUid = requireUserId()
            if (calleeUid == myUid) {
                return Result.failure(IllegalArgumentException("You cannot call yourself."))
            }
            val cleanCallerName = callerName.trim().ifBlank { "Guild Player" }.take(40)
            val safeCallerAvatar = callerAvatarId.coerceIn(0, 29)
            val safeCalleeAvatar = calleeAvatarId.coerceIn(0, 29)
            val payload = mapOf(
                "callId" to callId,
                "callerUid" to myUid,
                "callerName" to cleanCallerName,
                "callerAvatarId" to safeCallerAvatar,
                "calleeUid" to calleeUid,
                "calleeName" to cleanCalleeName,
                "calleeAvatarId" to safeCalleeAvatar,
                "participantUids" to listOf(myUid, calleeUid),
                "status" to DirectCallStatus.RINGING,
                "endedByUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("directCalls").document(callId).set(payload).await()
            Result.success(
                DirectCallRecord(
                    id = callId,
                    callId = callId,
                    callerUid = myUid,
                    callerName = cleanCallerName,
                    callerAvatarId = safeCallerAvatar,
                    calleeUid = calleeUid,
                    calleeName = cleanCalleeName,
                    calleeAvatarId = safeCalleeAvatar,
                    participantUids = listOf(myUid, calleeUid),
                    status = DirectCallStatus.RINGING,
                    endedByUid = "",
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                // Expected when callee's privacy tier, call-ban, block, or In-Match DND denies the call.
                Result.failure(DirectCallUnavailableException(cleanCalleeName, e))
            } else {
                handleFirestoreError(e, OperationType.CREATE, path)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun answerDirectCall(callId: String): Result<Unit> {
        val path = "directCalls/$callId"
        return try {
            requireUserId()
            db.collection("directCalls").document(callId).update(
                mapOf(
                    "status" to DirectCallStatus.ACTIVE,
                    "endedByUid" to "",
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

    suspend fun updateDirectCallStatus(callId: String, status: String): Result<Unit> {
        val path = "directCalls/$callId"
        return try {
            val myUid = requireUserId()
            db.collection("directCalls").document(callId).update(
                mapOf(
                    "status" to status,
                    "endedByUid" to myUid,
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

    /**
     * Deletes a terminal (`ENDED` / `DECLINED` / `MISSED` / `BUSY`) direct call document so `.limit(20)`
     * queries stay uncluttered cleanly within `firestore.rules`.
     */
    suspend fun deleteTerminalDirectCall(callId: String): Result<Unit> {
        if (callId.isBlank()) return Result.success(Unit)
        val path = "directCalls/$callId"
        return try {
            requireUserId()
            db.collection("directCalls").document(callId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                Result.success(Unit)
            } else {
                handleFirestoreError(e, OperationType.DELETE, path)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun parseCallPrivacy(doc: DocumentSnapshot, fallbackUid: String): CallPrivacySettingsRecord {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: return CallPrivacySettingsRecord(userId = fallbackUid)
        return CallPrivacySettingsRecord(
            userId = data["userId"] as? String ?: fallbackUid,
            whoCanCall = CallPrivacyWhoCanCall.fromWire(data["whoCanCall"] as? String).wireValue,
            inMatchDnd = data["inMatchDnd"] as? Boolean ?: false,
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }

    private fun parseCallException(doc: DocumentSnapshot): CallExceptionRecord? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return CallExceptionRecord(
            id = doc.id,
            targetUid = data["targetUid"] as? String ?: doc.id,
            targetName = data["targetName"] as? String ?: "Guild Player",
            targetAvatarId = (data["targetAvatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            rule = (CallExceptionRule.fromWire(data["rule"] as? String) ?: CallExceptionRule.NEVER_ALLOW).wireValue,
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }

    private fun parseDirectCall(doc: DocumentSnapshot): DirectCallRecord? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val callId = data["callId"] as? String ?: doc.id
        val callerUid = data["callerUid"] as? String ?: return null
        val calleeUid = data["calleeUid"] as? String ?: return null
        val participants = (data["participantUids"] as? List<*>)?.mapNotNull { it as? String }
            ?: listOf(callerUid, calleeUid)
        return DirectCallRecord(
            id = doc.id,
            callId = callId,
            callerUid = callerUid,
            callerName = data["callerName"] as? String ?: "Guild Player",
            callerAvatarId = (data["callerAvatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            calleeUid = calleeUid,
            calleeName = data["calleeName"] as? String ?: "Guild Player",
            calleeAvatarId = (data["calleeAvatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
            participantUids = participants,
            status = data["status"] as? String ?: DirectCallStatus.ENDED,
            endedByUid = data["endedByUid"] as? String ?: "",
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }
}
