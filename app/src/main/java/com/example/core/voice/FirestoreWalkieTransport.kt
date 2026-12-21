package com.example.core.voice

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.squareup.moshi.Moshi
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/**
 * Firestore-backed [WalkieTransport] extending GuildHall's Walkie-Talkie Push-to-Talk & 1-to-1
 * private voice calls to Live Online Rooms (`/onlineRooms/{roomCode}/voicePackets/{packetId}`).
 *
 * Batches consecutive IMA-ADPCM frames (~240ms) into compact Base64 payloads for smooth
 * real-time online walkie-talkie playback while filtering out blocked senders.
 */
class FirestoreWalkieTransport(
    private val db: FirebaseFirestore,
    val roomCode: String,
    private val localUid: String,
    private val blockedUidsProvider: () -> Set<String>,
    private val onIncomingFrame: (WalkieVoiceFrame) -> Unit,
    private val onIncomingSignal: (VoiceSignalPacket) -> Unit,
    val parentCollection: String = "onlineRooms",
    private val idFieldName: String = "roomId",
) : WalkieTransport {

    /** Unique transport key differentiating room voice vs direct friend call voice. */
    val transportKey: String = "$parentCollection/$roomCode"

    constructor(
        context: Context,
        roomCode: String,
        localUid: String,
        blockedUidsProvider: () -> Set<String>,
        onIncomingFrame: (WalkieVoiceFrame) -> Unit,
        onIncomingSignal: (VoiceSignalPacket) -> Unit,
        parentCollection: String = "onlineRooms",
        idFieldName: String = "roomId",
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        roomCode = roomCode,
        localUid = localUid,
        blockedUidsProvider = blockedUidsProvider,
        onIncomingFrame = onIncomingFrame,
        onIncomingSignal = onIncomingSignal,
        parentCollection = parentCollection,
        idFieldName = idFieldName,
    )

    companion object {
        fun forDirectCall(
            context: Context,
            callId: String,
            localUid: String,
            blockedUidsProvider: () -> Set<String>,
            onIncomingFrame: (WalkieVoiceFrame) -> Unit,
            onIncomingSignal: (VoiceSignalPacket) -> Unit,
        ): FirestoreWalkieTransport = FirestoreWalkieTransport(
            context = context,
            roomCode = callId,
            localUid = localUid,
            blockedUidsProvider = blockedUidsProvider,
            onIncomingFrame = onIncomingFrame,
            onIncomingSignal = onIncomingSignal,
            parentCollection = "directCalls",
            idFieldName = "callId",
        )

        private const val TAG = "FirestoreWalkie"
        private const val MAX_FRAMES_PER_BATCH = 3
        private const val FIRST_BURST_FRAMES = 2
        private const val BURST_IDLE_GAP_MS = 350L
        private const val FLUSH_DELAY_MS = 100L
        private const val MAX_SEEN_IDS = 200
        private const val PRUNE_DELAY_MS = 8_000L
        private const val MAX_LISTENER_RETRIES = 6
        private const val DIRECT_CALL_ACTIVE_RETRY_WINDOW_MS = 3_500L
        private const val DIRECT_CALL_WRITE_RETRY_DELAY_MS = 350L

        /** Packs 1..N WalkieVoiceFrames into a single binary blob for compact Base64 transport. */
        fun encodeFrameBatch(frames: List<WalkieVoiceFrame>): ByteArray {
            val out = ByteArrayOutputStream()
            val count = frames.size.coerceAtMost(255)
            out.write(count)
            for (i in 0 until count) {
                val bytes = WalkieTalkieCodec.serializeFrame(frames[i])
                out.write((bytes.size shr 8) and 0xFF)
                out.write(bytes.size and 0xFF)
                out.write(bytes)
            }
            return out.toByteArray()
        }

        /** Unpacks a binary batch back into individual WalkieVoiceFrames. */
        fun decodeFrameBatch(raw: ByteArray): List<WalkieVoiceFrame> {
            if (raw.isEmpty()) return emptyList()
            val buf = ByteBuffer.wrap(raw)
            val count = buf.get().toInt() and 0xFF
            val result = ArrayList<WalkieVoiceFrame>(count)
            repeat(count) {
                if (buf.remaining() < 2) return result
                val len = ((buf.get().toInt() and 0xFF) shl 8) or (buf.get().toInt() and 0xFF)
                if (len <= 0 || buf.remaining() < len) return result
                val slice = ByteArray(len)
                buf.get(slice)
                WalkieTalkieCodec.deserializeFrame(slice)?.let { result.add(it) }
            }
            return result
        }

        private val signalAdapter by lazy {
            Moshi.Builder().build().adapter(VoiceSignalPacket::class.java)
        }

        fun encodeSignalJson(signal: VoiceSignalPacket): String {
            return signalAdapter.toJson(signal)
        }

        fun decodeSignalJson(raw: String): VoiceSignalPacket? {
            return runCatching {
                signalAdapter.fromJson(raw)
            }.getOrNull()
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seqCounter = AtomicInteger(0)
    private val bufferLock = Any()
    private val filterLock = Any()
    private val pendingFrames = mutableListOf<WalkieVoiceFrame>()
    private var flushJob: Job? = null
    private var reconnectJob: Job? = null
    private var lastBatchSentAtMs: Long = 0L
    private var listenerRegistration: ListenerRegistration? = null
    private var privateListenerRegistration: ListenerRegistration? = null
    private var reconnectAttempts: Int = 0
    private val packetFilter = FirestoreWalkiePacketFilter(
        isDirectCall = parentCollection == "directCalls",
        maxSeenIds = MAX_SEEN_IDS,
    )
    private val privatePacketFilter = FirestoreWalkiePacketFilter(
        isDirectCall = false,
        maxSeenIds = MAX_SEEN_IDS,
    )
    private val createdAtMs: Long = System.currentTimeMillis()
    @Volatile
    private var closed = false

    private val packetsCollection
        get() = db.collection(parentCollection).document(roomCode).collection("voicePackets")

    private fun privatePacketsCollection(recipientUid: String) =
        db.collection("onlineRooms")
            .document(roomCode)
            .collection("privateVoice")
            .document(recipientUid)
            .collection("packets")

    fun startListening() {
        if (closed) return
        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (currentUid != localUid) {
            Log.w(TAG, "Skipping voice listener start ($parentCollection): signed-in user mismatch")
            return
        }

        if (listenerRegistration == null) {
            listenerRegistration = packetsCollection
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40L)
                .addSnapshotListener { snapshot, error ->
                    if (closed) return@addSnapshotListener
                    if (error != null) {
                        Log.w(TAG, "Voice listener error ($parentCollection): ${error.code}")
                        listenerRegistration?.remove()
                        listenerRegistration = null
                        scheduleListenerReconnect()
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        handleVoiceSnapshot(snapshot, packetFilter)
                    }
                }
        }

        if (parentCollection == "onlineRooms" && privateListenerRegistration == null) {
            privateListenerRegistration = privatePacketsCollection(localUid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40L)
                .addSnapshotListener { snapshot, error ->
                    if (closed) return@addSnapshotListener
                    if (error != null) {
                        Log.w(TAG, "Private voice listener error ($parentCollection): ${error.code}")
                        privateListenerRegistration?.remove()
                        privateListenerRegistration = null
                        scheduleListenerReconnect()
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        handleVoiceSnapshot(snapshot, privatePacketFilter)
                    }
                }
        }
    }

    private fun handleVoiceSnapshot(
        snapshot: com.google.firebase.firestore.QuerySnapshot,
        filter: FirestoreWalkiePacketFilter,
    ) {
        reconnectAttempts = 0

        val blocked = blockedUidsProvider()
        val addedDocs = snapshot.documentChanges
            .filter { it.type == DocumentChange.Type.ADDED }
            .map { it.document }
            .sortedBy { (it.getLong("seq") ?: 0L) }
        val acceptedIds = synchronized(filterLock) {
            filter.filterAddedPacketIds(addedDocs.map { it.id })
        }.toHashSet()
        if (acceptedIds.isEmpty()) return

        for (doc in addedDocs) {
            if (doc.id !in acceptedIds) continue
            val senderUid = doc.getString("senderUid") ?: continue
            if (senderUid == localUid) continue
            if (senderUid in blocked) continue

            val targetUid = doc.getString("targetUid").orEmpty()
            if (targetUid.isNotBlank() && targetUid != localUid) continue

            val packetType = doc.getString("packetType") ?: continue
            val payload = doc.getString("payload") ?: continue

            when (packetType) {
                "AUDIO" -> {
                    val rawBytes = runCatching { Base64.decode(payload, Base64.NO_WRAP) }.getOrNull()
                        ?: continue
                    val frames = decodeFrameBatch(rawBytes)
                    for (frame in frames) {
                        // Enforce sender identity matches Firestore-authenticated senderUid
                        if (frame.senderPlayerId != senderUid) continue
                        onIncomingFrame(frame)
                    }
                }
                "SIGNAL" -> {
                    val signal = decodeSignalJson(payload) ?: continue
                    // Enforce signal identity matches Firestore-authenticated senderUid
                    if (signal.fromPlayerId == senderUid && signal.fromPlayerId !in blocked) {
                        onIncomingSignal(signal)
                    }
                }
            }
        }
    }
    private fun scheduleListenerReconnect() {
        if (closed || reconnectAttempts >= MAX_LISTENER_RETRIES) return
        reconnectAttempts++
        val attempt = reconnectAttempts
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(1_500L * attempt)
            val needsReconnect = listenerRegistration == null ||
                (parentCollection == "onlineRooms" && privateListenerRegistration == null)
            if (!closed && needsReconnect) {
                startListening()
            }
        }
    }

    override fun sendVoiceFrame(frame: WalkieVoiceFrame) {
        if (closed) return
        var batchToSend: List<WalkieVoiceFrame>? = null
        synchronized(bufferLock) {
            val now = System.currentTimeMillis()
            val targetBatchSize = if (now - lastBatchSentAtMs > BURST_IDLE_GAP_MS) {
                FIRST_BURST_FRAMES
            } else {
                MAX_FRAMES_PER_BATCH
            }
            pendingFrames.add(frame)
            if (pendingFrames.size >= targetBatchSize) {
                batchToSend = pendingFrames.toList()
                pendingFrames.clear()
                lastBatchSentAtMs = now
                flushJob?.cancel()
                flushJob = null
            } else if (flushJob?.isActive != true) {
                flushJob = scope.launch {
                    delay(FLUSH_DELAY_MS)
                    flushPendingFrames()
                }
            }
        }
        batchToSend?.let { sendAudioBatch(it) }
    }

    override fun sendVoiceSignal(signal: VoiceSignalPacket) {
        if (closed) return
        // Flush any buffered audio frames immediately before sending TALK_STOP so the tail of speech isn't lost
        if (signal.signalType == VoiceSignalType.TALK_STOP.name) {
            flushPendingFrames()
        }
        if (Firebase.auth.currentUser?.uid != localUid) return
        val json = encodeSignalJson(signal)
        if (json.length > 15_000) return
        val packetId = "vs_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val seq = seqCounter.incrementAndGet()
        val targetUid = (signal.toPlayerId ?: "").trim()
        val isPrivate = targetUid.isNotBlank()
        val payloadMap = mapOf(
            idFieldName to roomCode,
            "senderUid" to localUid,
            "packetType" to "SIGNAL",
            "isPrivate" to isPrivate,
            "targetUid" to targetUid,
            "seq" to seq,
            "payload" to json,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        writeAndSchedulePrune(packetId, payloadMap)
    }

    private fun flushPendingFrames() {
        val batch = synchronized(bufferLock) {
            if (pendingFrames.isEmpty()) return
            val copy = pendingFrames.toList()
            pendingFrames.clear()
            lastBatchSentAtMs = System.currentTimeMillis()
            flushJob = null
            copy
        }
        sendAudioBatch(batch)
    }

    private fun sendAudioBatch(frames: List<WalkieVoiceFrame>) {
        if (closed || frames.isEmpty()) return
        if (Firebase.auth.currentUser?.uid != localUid) return
        val packed = encodeFrameBatch(frames)
        val b64 = Base64.encodeToString(packed, Base64.NO_WRAP)
        if (b64.length > 15_500) return
        val first = frames.first()
        val packetId = "va_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val seq = seqCounter.incrementAndGet()
        val rawTarget = (first.targetPlayerId ?: "").trim()
        val isPrivate = first.isPrivate && rawTarget.isNotBlank()
        val normalizedTarget = if (isPrivate) rawTarget else ""
        val payloadMap = mapOf(
            idFieldName to roomCode,
            "senderUid" to localUid,
            "packetType" to "AUDIO",
            "isPrivate" to isPrivate,
            "targetUid" to normalizedTarget,
            "seq" to seq,
            "payload" to b64,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        writeAndSchedulePrune(packetId, payloadMap)
    }

    private fun writeAndSchedulePrune(
        packetId: String,
        payloadMap: Map<String, Any>,
        isRetry: Boolean = false,
    ) {
        val targetUid = payloadMap["targetUid"] as? String
        val isPrivateRoomPacket = parentCollection == "onlineRooms" &&
            payloadMap["isPrivate"] == true &&
            !targetUid.isNullOrBlank()
        val docRef = if (isPrivateRoomPacket) {
            privatePacketsCollection(targetUid!!).document(packetId)
        } else {
            packetsCollection.document(packetId)
        }
        docRef.set(payloadMap)
            .addOnSuccessListener {
                scope.launch {
                    delay(PRUNE_DELAY_MS)
                    runCatching { docRef.delete() }
                }
            }
            .addOnFailureListener { err ->
                val fsCode = (err as? FirebaseFirestoreException)?.code
                Log.w(TAG, "Voice packet write failed ($parentCollection, retry=$isRetry, code=$fsCode)")
                val withinWarmup = parentCollection == "directCalls" &&
                    (System.currentTimeMillis() - createdAtMs) <= DIRECT_CALL_ACTIVE_RETRY_WINDOW_MS
                if (!closed &&
                    !isRetry &&
                    withinWarmup &&
                    fsCode == FirebaseFirestoreException.Code.PERMISSION_DENIED
                ) {
                    scope.launch {
                        delay(DIRECT_CALL_WRITE_RETRY_DELAY_MS)
                        if (!closed) {
                            writeAndSchedulePrune(packetId, payloadMap, isRetry = true)
                        }
                    }
                }
            }
    }

    fun close() {
        if (closed) return
        closed = true
        flushJob?.cancel()
        reconnectJob?.cancel()
        synchronized(bufferLock) { pendingFrames.clear() }
        listenerRegistration?.remove()
        listenerRegistration = null
        privateListenerRegistration?.remove()
        privateListenerRegistration = null
        scope.cancel()
    }
}
