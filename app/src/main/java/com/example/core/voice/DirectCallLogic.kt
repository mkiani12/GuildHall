package com.example.core.voice

import com.example.core.multiplayer.firebase.DirectCallRecord
import com.example.core.multiplayer.firebase.DirectCallStatus
import java.util.UUID
import kotlin.math.abs

/**
 * Snapshot reconciliation output for [DirectCallLogic.reconcileSnapshot].
 */
data class DirectCallReconcileResult(
    val activeCall: DirectCallRecord?,
    val outgoingCall: DirectCallRecord?,
    val incomingCall: DirectCallRecord?,
    val updatedFirstSeenRingMs: Map<String, Long>,
    val newlyHandledTerminalIds: Set<String>,
    val statusUpdatesToSend: List<Pair<String, String>>,
    val callIdsToEndAsStale: List<String>,
    val terminalCallIdsToDelete: List<String>,
    val clearPendingOutgoing: Boolean,
    val clearPendingActive: Boolean,
    val noticeEn: String? = null,
    val noticeFa: String? = null,
)

/**
 * Pure, deterministic helpers for Direct 1-to-1 Friend Voice Calls:
 * - Descending timestamp-prefixed call IDs so Firestore's `.limit(20)` query always includes the newest calls
 *   ahead of legacy `call_*` records without requiring a composite index.
 * - Clock-skew-tolerant ring freshness and zombie-call recovery.
 * - Pending-write grace windows for dialing/answering transitions.
 * - Automatic pruning of old terminal call documents.
 */
object DirectCallLogic {
    const val INITIAL_RING_FRESHNESS_MS = 180_000L
    const val LIVE_RING_FRESHNESS_MS = 95_000L
    const val ZOMBIE_ACTIVE_CALL_MS = 180_000L
    const val PENDING_WRITE_GRACE_MS = 6_000L
    const val TERMINAL_CALL_RETENTION_MS = 30_000L
    const val MAX_RETAINED_TERMINAL_CALLS = 4

    private const val INVERTED_EPOCH_BASE_MS = 9_999_999_999_999L

    /**
     * Generates a valid Firestore document ID (`^[a-zA-Z0-9_\-]+$`, max 128 chars) that sorts
     * lexicographically *before* older calls and before legacy `call_<uuid>` records (`'0' < 'c'`).
     */
    fun generateSortableCallId(
        nowEpochMs: Long = System.currentTimeMillis(),
        randomSuffix: String = UUID.randomUUID().toString().replace("-", "").take(8),
    ): String {
        val invertedMs = (INVERTED_EPOCH_BASE_MS - nowEpochMs.coerceAtLeast(0L))
            .coerceAtLeast(0L)
            .toString()
            .padStart(13, '0')
        val cleanSuffix = randomSuffix.filter { it.isLetterOrDigit() }.ifEmpty { "call" }.take(12)
        return "0_${invertedMs}_${cleanSuffix}"
    }

    fun reconcileSnapshot(
        myUid: String,
        calls: List<DirectCallRecord>,
        nowMs: Long,
        prevActive: DirectCallRecord?,
        prevOutgoing: DirectCallRecord?,
        blockedUids: Set<String>,
        callBannedUids: Set<String>,
        inMatchDnd: Boolean,
        currentlyInMatch: Boolean,
        hasInitializedSnapshot: Boolean,
        firstSeenRingMs: Map<String, Long>,
        knownLiveCallIds: Set<String>,
        handledTerminalCallIds: Set<String>,
        pendingOutgoingCall: DirectCallRecord? = null,
        pendingOutgoingSetAtMs: Long = 0L,
        pendingActiveCall: DirectCallRecord? = null,
        pendingActiveSetAtMs: Long = 0L,
        prunedTerminalCallIds: Set<String> = emptySet(),
    ): DirectCallReconcileResult {
        val callById = calls.associateBy { it.callId }
        val updatedFirstSeen = LinkedHashMap<String, Long>()
        val statusUpdates = mutableListOf<Pair<String, String>>()
        val staleToEnd = mutableListOf<String>()
        val newlyHandledTerminal = mutableSetOf<String>()

        // 1. Evaluate live ACTIVE calls (and clean up zombie ACTIVE calls from dead sessions)
        val liveActiveCandidates = mutableListOf<DirectCallRecord>()
        for (call in calls) {
            if (call.status != DirectCallStatus.ACTIVE) continue
            if (call.partnerUid(myUid) in blockedUids) continue
            if (call.callId in handledTerminalCallIds) continue

            val ts = call.updatedAtEpochMs()
            val isZombie = prevActive?.callId != call.callId &&
                call.callId !in knownLiveCallIds &&
                ts > 0L &&
                (nowMs - ts) > ZOMBIE_ACTIVE_CALL_MS
            if (isZombie) {
                staleToEnd.add(call.callId)
                newlyHandledTerminal.add(call.callId)
            } else {
                liveActiveCandidates.add(call)
            }
        }
        val snapshotActive = liveActiveCandidates.firstOrNull()

        val pendingActiveMatch = pendingActiveCall?.let { callById[it.callId] }
        val pendingActiveConfirmedOrExpired = pendingActiveCall == null ||
            (pendingActiveMatch != null && (pendingActiveMatch.status == DirectCallStatus.ACTIVE || pendingActiveMatch.isTerminal())) ||
            (nowMs - pendingActiveSetAtMs) > PENDING_WRITE_GRACE_MS

        val active = snapshotActive ?: if (
            pendingActiveCall != null &&
            !pendingActiveConfirmedOrExpired &&
            pendingActiveCall.callId !in handledTerminalCallIds
        ) {
            pendingActiveCall
        } else {
            null
        }

        // 2. Evaluate RINGING freshness without letting device/server clock skew drop live rings
        val freshRingingCalls = mutableListOf<DirectCallRecord>()
        for (ring in calls) {
            if (ring.status != DirectCallStatus.RINGING) continue
            if (ring.callId == active?.callId) continue
            if (ring.callId in handledTerminalCallIds) continue

            val ts = ring.updatedAtEpochMs()
            val seenAt = firstSeenRingMs[ring.callId]
            val isFresh = if (!hasInitializedSnapshot) {
                val fresh = ts <= 0L || abs(nowMs - ts) <= INITIAL_RING_FRESHNESS_MS
                if (fresh) {
                    updatedFirstSeen[ring.callId] = seenAt ?: nowMs
                }
                fresh
            } else {
                if (seenAt == null) {
                    updatedFirstSeen[ring.callId] = nowMs
                    true
                } else {
                    val fresh = (nowMs - seenAt) <= LIVE_RING_FRESHNESS_MS
                    if (fresh) {
                        updatedFirstSeen[ring.callId] = seenAt
                    }
                    fresh
                }
            }

            if (isFresh) {
                freshRingingCalls.add(ring)
            } else {
                staleToEnd.add(ring.callId)
                newlyHandledTerminal.add(ring.callId)
            }
        }

        // 3. Resolve outgoing ring (with pending write propagation grace window)
        val snapshotOutgoing = freshRingingCalls.firstOrNull { it.callerUid == myUid }
        val pendingOutgoingMatch = pendingOutgoingCall?.let { callById[it.callId] }
        val pendingOutgoingConfirmedOrExpired = pendingOutgoingCall == null ||
            pendingOutgoingMatch != null ||
            active?.callId == pendingOutgoingCall.callId ||
            (nowMs - pendingOutgoingSetAtMs) > PENDING_WRITE_GRACE_MS

        val outgoing = when {
            active != null -> null
            snapshotOutgoing != null -> snapshotOutgoing
            pendingOutgoingCall != null &&
                !pendingOutgoingConfirmedOrExpired &&
                pendingOutgoingCall.callId !in handledTerminalCallIds -> pendingOutgoingCall
            else -> null
        }

        // 4. Resolve incoming rings & auto-responses
        var nextIncoming: DirectCallRecord? = null
        val incomingCandidates = freshRingingCalls.filter { it.calleeUid == myUid }
        for (ring in incomingCandidates) {
            val callerUid = ring.callerUid
            if (callerUid in blockedUids || callerUid in callBannedUids) {
                statusUpdates.add(ring.callId to DirectCallStatus.DECLINED)
                newlyHandledTerminal.add(ring.callId)
                continue
            }
            if (inMatchDnd && currentlyInMatch) {
                statusUpdates.add(ring.callId to DirectCallStatus.BUSY)
                newlyHandledTerminal.add(ring.callId)
                continue
            }
            if (active != null || outgoing != null || nextIncoming != null) {
                statusUpdates.add(ring.callId to DirectCallStatus.BUSY)
                newlyHandledTerminal.add(ring.callId)
                continue
            }
            nextIncoming = ring
        }

        // 5. Generate termination notices when the remote peer ended/declined/missed a call
        var noticeEn: String? = null
        var noticeFa: String? = null

        if (prevActive != null && active?.callId != prevActive.callId) {
            val matched = callById[prevActive.callId]
            if (matched != null &&
                matched.isTerminal() &&
                matched.endedByUid != myUid &&
                prevActive.callId !in handledTerminalCallIds &&
                newlyHandledTerminal.add(matched.callId)
            ) {
                val partner = prevActive.partnerName(myUid)
                noticeEn = "Voice call with $partner ended."
                noticeFa = "تماس صوتی با $partner پایان یافت."
            }
        }

        if (prevOutgoing != null &&
            outgoing?.callId != prevOutgoing.callId &&
            active?.callId != prevOutgoing.callId
        ) {
            val matched = callById[prevOutgoing.callId]
            if (matched != null &&
                matched.isTerminal() &&
                matched.endedByUid != myUid &&
                prevOutgoing.callId !in handledTerminalCallIds &&
                newlyHandledTerminal.add(matched.callId)
            ) {
                when (matched.status) {
                    DirectCallStatus.DECLINED, DirectCallStatus.BUSY -> {
                        noticeEn = "Calls unavailable — ${prevOutgoing.calleeName} isn't accepting calls right now."
                        noticeFa = "تماس ممکن نیست — ${prevOutgoing.calleeName} در حال حاضر تماسی نمی‌پذیرد."
                    }
                    DirectCallStatus.MISSED -> {
                        noticeEn = "No answer from ${prevOutgoing.calleeName}."
                        noticeFa = "${prevOutgoing.calleeName} پاسخ نداد."
                    }
                }
            }
        }

        // 6. Identify expired or excess terminal directCalls documents safe for cleanup
        val retentionWindowMs = if (calls.size >= 10) 10_000L else TERMINAL_CALL_RETENTION_MS
        val maxKeepCount = if (calls.size >= 10) 2 else MAX_RETAINED_TERMINAL_CALLS
        val terminalCallsDesc = calls
            .filter { it.isTerminal() && it.callId !in prunedTerminalCallIds }
            .sortedByDescending { it.updatedAtEpochMs().takeIf { ts -> ts > 0L } ?: nowMs }

        val terminalToDelete = mutableListOf<String>()
        terminalCallsDesc.forEachIndexed { index, call ->
            val ts = call.updatedAtEpochMs()
            val isRecent = ts <= 0L || abs(nowMs - ts) <= retentionWindowMs
            if (index >= maxKeepCount || !isRecent) {
                terminalToDelete.add(call.callId)
            }
        }

        return DirectCallReconcileResult(
            activeCall = active,
            outgoingCall = outgoing,
            incomingCall = if (active != null) null else nextIncoming,
            updatedFirstSeenRingMs = updatedFirstSeen,
            newlyHandledTerminalIds = newlyHandledTerminal,
            statusUpdatesToSend = statusUpdates,
            callIdsToEndAsStale = staleToEnd,
            terminalCallIdsToDelete = terminalToDelete,
            clearPendingOutgoing = pendingOutgoingConfirmedOrExpired,
            clearPendingActive = pendingActiveConfirmedOrExpired,
            noticeEn = noticeEn,
            noticeFa = noticeFa,
        )
    }
}

/**
 * Pure packet filter for [FirestoreWalkieTransport].
 *
 * - For `directCalls/{callId}/voicePackets`, the subcollection is scoped strictly to a single call,
 *   so every unseen packet is accepted immediately without wall-clock timestamp comparisons.
 * - For shared `onlineRooms/{roomCode}/voicePackets`, historical packets present on initial listener
 *   attachment are skipped cleanly via snapshot initialization, then all subsequent packets are accepted
 *   without relying on client-vs-server clock alignment.
 */
class FirestoreWalkiePacketFilter(
    private val isDirectCall: Boolean,
    private val maxSeenIds: Int = 200,
) {
    private var initialized = false
    private val seenIds = LinkedHashSet<String>()

    @Synchronized
    fun filterAddedPacketIds(addedPacketIds: List<String>): List<String> {
        if (!initialized) {
            initialized = true
            if (!isDirectCall) {
                addedPacketIds.forEach { recordSeen(it) }
                return emptyList()
            }
        }
        if (addedPacketIds.isEmpty()) return emptyList()
        val accepted = ArrayList<String>(addedPacketIds.size)
        for (id in addedPacketIds) {
            if (recordSeen(id)) {
                accepted.add(id)
            }
        }
        return accepted
    }

    private fun recordSeen(id: String): Boolean {
        if (!seenIds.add(id)) return false
        if (seenIds.size > maxSeenIds) {
            val iter = seenIds.iterator()
            if (iter.hasNext()) {
                iter.next()
                iter.remove()
            }
        }
        return true
    }
}
