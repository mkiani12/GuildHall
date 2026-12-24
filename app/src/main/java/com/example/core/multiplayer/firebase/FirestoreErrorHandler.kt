package com.example.core.multiplayer.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

private val PII_PARENT_COLLECTIONS = setOf(
    "users",
    "leaderboard",
    "playerProfiles",
    "privateSeats",
    "blockedUsers",
    "callExceptions",
    "friendships",
    "onlineRooms",
    "directCalls",
    "roomInvites",
    "dailyMissions",
    "missionRewards",
    "coinTransactions",
    "matchHistory",
    "hokmMatches",
    "onlineMatchReceipts",
    "privateVoice",
    "packets",
    "actions",
    "messages",
    "voicePackets",
)

private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
private val FIREBASE_UID_PATH_REGEX = Regex("/(users|leaderboard|playerProfiles|privateSeats|dailyMissions|onlineRooms)/[A-Za-z0-9_-]{6,}")

internal fun redactFirestorePathPii(path: String?, currentUid: String? = null): String? {
    if (path == null) return null
    val normalizedUid = currentUid?.takeIf { it.isNotBlank() }
    val segments = path.split("/")
    val redacted = ArrayList<String>(segments.size)
    var redactNext = false
    for (segment in segments) {
        val out = when {
            redactNext && segment.isNotBlank() -> "<redacted>"
            normalizedUid != null && segment == normalizedUid -> "<redacted>"
            else -> segment
        }
        redacted.add(out)
        redactNext = segment in PII_PARENT_COLLECTIONS
    }
    return redacted.joinToString("/")
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val currentUid = currentUser?.uid
    val providerIds = currentUser?.providerData?.map { it.providerId } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("isSignedIn", currentUser != null)
        put("emailVerified", currentUser?.isEmailVerified == true)
        put("providerIds", JSONArray(providerIds))
    }

    val rawMessage = rootError.message ?: rootError.toString()
    val withoutCurrentUid = if (!currentUid.isNullOrBlank()) {
        rawMessage.replace(currentUid, "<redacted>")
    } else {
        rawMessage
    }
    val sanitizedMessage = withoutCurrentUid
        .replace(EMAIL_REGEX, "<redacted-email>")
        .replace(FIREBASE_UID_PATH_REGEX) { match -> "/${match.groupValues[1]}/<redacted>" }

    val errorInfoJson = JSONObject().apply {
        put("error", sanitizedMessage)
        put("operationType", operationType.value)
        put("path", redactFirestorePathPii(path, currentUid))
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
