package com.example.core.multiplayer.nearby

import android.content.Context
import android.util.Log
import com.example.core.registry.GameCatalog
import com.example.core.voice.VoiceSignalPacket
import com.example.core.voice.VoiceSignalType
import com.example.core.voice.WalkieTalkieCodec
import com.example.core.voice.WalkieVoiceFrame
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.model.PlayerAction
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionType
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

@JsonClass(generateAdapter = true)
data class NearbyWirePacket(
    val type: String, // "ROSTER_SYNC", "STATE_SYNC", "PLAYER_ACTION", "HELLO", "SEAT_ASSIGNED", "JOIN_REJECTED", "VOICE_SIGNAL"
    val gameId: String = GameCatalog.CHINATOWN_ID,
    val senderName: String? = null,
    val senderPlayerId: String? = null,
    val senderAvatarId: Int? = null,
    val assignedPlayerId: String? = null,
    val noticeMessage: String? = null,
    val roster: List<LobbySeat>? = null,
    val gameState: GameState? = null,
    val action: PlayerAction? = null,
    val riskStateJson: String? = null,
    val riskActionJson: String? = null,
    val voiceSignal: VoiceSignalPacket? = null,
    val voiceChatEnabled: Boolean? = null,
)

data class DiscoveredTable(
    val endpointId: String,
    val tableName: String,
    val gameId: String = GameCatalog.CHINATOWN_ID,
    val hostPlayerId: String = "",
    val sessionNonce: String = "",
    val inMatch: Boolean = false,
)

enum class NearbyRole { IDLE, HOST, GUEST }

data class NearbyConnectionUiState(
    val role: NearbyRole = NearbyRole.IDLE,
    val advertising: Boolean = false,
    val discovering: Boolean = false,
    val reconnecting: Boolean = false,
    val discoveredTables: List<DiscoveredTable> = emptyList(),
    val connectedEndpoints: Map<String, String> = emptyMap(), // endpointId -> name
    val hostEndpointId: String? = null,
    val connectedHostPlayerId: String? = null,
    val connectedHostName: String? = null,
    val statusMessage: String = "Ready to host or scan nearby Bluetooth / Wi-Fi tables.",
    val errorMessage: String? = null,
)

/**
 * Pure, testable Nearby Connections table beacon encoder/validator.
 *
 * Encodes genuine GuildHall host advertisements as:
 *   `GH2|<gameId>|<hostPlayerId>|<sessionNonce>|<L|M>|<displayName>`
 *
 * Any unformatted, legacy, foreign, app-name (`"GuildHall"`), cross-game, or self-advertised
 * endpoint discovered via Android Nearby Connections / mDNS / BLE is strictly rejected before
 * reaching the UI — eliminating phantom rooms that do not belong to any active host.
 */
object NearbyTableBeacon {
    private const val PREFIX = "GH2"
    private const val PHASE_LOBBY = "L"
    private const val PHASE_MATCH = "M"

    data class ParsedBeacon(
        val gameId: String,
        val hostPlayerId: String,
        val sessionNonce: String,
        val inMatch: Boolean,
        val displayName: String,
    )

    fun sanitizeField(raw: String, fallback: String, maxLen: Int = 24): String {
        val cleaned = raw
            .replace("|", " ")
            .replace("\r", " ")
            .replace("\n", " ")
            .trim()
            .take(maxLen)
        return cleaned.ifBlank { fallback }
    }

    fun encode(
        gameId: String,
        hostPlayerId: String,
        sessionNonce: String,
        inMatch: Boolean,
        displayName: String,
    ): String {
        val safeGame = sanitizeField(gameId, GameCatalog.CHINATOWN_ID, 32)
        val safeHost = sanitizeField(hostPlayerId, "host", 32)
        val safeNonce = sanitizeField(sessionNonce, "000000", 16)
        val phase = if (inMatch) PHASE_MATCH else PHASE_LOBBY
        val safeName = sanitizeField(displayName, "Host", 24)
        return "$PREFIX|$safeGame|$safeHost|$safeNonce|$phase|$safeName"
    }

    /**
     * Parses and strictly validates an advertised endpoint name.
     * Returns `null` for phantom, unformatted, wrong-game, wrong-service, or self-hosted endpoints.
     */
    fun parse(
        rawEndpointName: String,
        expectedGameId: String,
        localPlayerId: String,
        expectedServiceId: String? = null,
        actualServiceId: String? = null,
    ): ParsedBeacon? {
        if (!expectedServiceId.isNullOrBlank() && !actualServiceId.isNullOrBlank() && actualServiceId != expectedServiceId) {
            return null
        }
        val parts = rawEndpointName.split("|", limit = 6)
        if (parts.size != 6) return null
        if (parts[0] != PREFIX) return null
        val gameId = parts[1].trim()
        val hostId = parts[2].trim()
        val nonce = parts[3].trim()
        val phase = parts[4].trim()
        val name = parts[5].trim()

        if (gameId != expectedGameId) return null
        if (hostId.isBlank() || (localPlayerId.isNotBlank() && hostId == localPlayerId)) return null
        if (nonce.isBlank()) return null
        if (phase != PHASE_LOBBY && phase != PHASE_MATCH) return null
        if (name.isBlank()) return null

        return ParsedBeacon(
            gameId = gameId,
            hostPlayerId = hostId,
            sessionNonce = nonce,
            inMatch = phase == PHASE_MATCH,
            displayName = name,
        )
    }

    /**
     * Extracts a readable player/table display name even if [rawEndpointName] is a structured GH2 beacon.
     */
    fun extractDisplayName(rawEndpointName: String): String {
        val parts = rawEndpointName.split("|", limit = 6)
        val raw = if (parts.size == 6 && parts[0] == PREFIX && parts[5].isNotBlank()) {
            parts[5]
        } else {
            rawEndpointName
        }
        return sanitizeField(raw, "Nearby Player", maxLen = 40)
    }

    /**
     * Merges a newly discovered table into [existing], deduplicating by BOTH `endpointId` AND
     * `hostPlayerId` so simultaneous Wi-Fi + Bluetooth discoveries or host restarts never show duplicates.
     */
    fun mergeDiscoveredTable(
        existing: List<DiscoveredTable>,
        incoming: DiscoveredTable,
    ): List<DiscoveredTable> {
        val filtered = existing.filterNot { table ->
            table.endpointId == incoming.endpointId ||
                (incoming.hostPlayerId.isNotBlank() && table.hostPlayerId == incoming.hostPlayerId)
        }
        return filtered + incoming
    }
}

/**
 * Local Bluetooth + Wi-Fi Direct / LAN transport powered by Google Play Services Nearby Connections (P2P_STAR).
 * Shared process-wide via [shared] so Chinatown and Risk never leave competing advertisements running.
 */
class NearbyConnectionsManager(context: Context) {

    companion object {
        private const val TAG = "NearbyGuildHall"
        private const val SERVICE_ID_PREFIX = "com.aistudio.guildhall.nearby."
        const val MAX_WIRE_PACKET_BYTES = 512 * 1024 // 512 KB cap for JSON game-state packets
        const val MAX_VOICE_FRAME_BYTES = 4096 // 4 KB cap for binary walkie voice frames
        const val MAX_PLAYER_NAME_LENGTH = 40
        const val MAX_NOTICE_LENGTH = 200

        private const val GZIP_MAGIC_0: Byte = 0x47 // 'G'
        private const val GZIP_MAGIC_1: Byte = 0x5A // 'Z'
        private const val GZIP_THRESHOLD_BYTES = 512

        fun isAllowedPayloadSize(sizeBytes: Int, isVoiceFrame: Boolean): Boolean {
            if (sizeBytes <= 0) return false
            val limit = if (isVoiceFrame) MAX_VOICE_FRAME_BYTES else MAX_WIRE_PACKET_BYTES
            return sizeBytes <= limit
        }

        /**
         * Compresses large JSON wire packets (e.g. Chinatown/Risk full board states) with GZIP + `"GZ"` prefix
         * so 25 KB board snapshots shrink to ~2.5 KB, dramatically reducing Nearby airtime & head-of-line latency.
         */
        fun compressWireJsonIfBeneficial(utf8Bytes: ByteArray): ByteArray {
            if (utf8Bytes.size < GZIP_THRESHOLD_BYTES) return utf8Bytes
            return runCatching {
                val baos = ByteArrayOutputStream(utf8Bytes.size / 3 + 16)
                baos.write(GZIP_MAGIC_0.toInt())
                baos.write(GZIP_MAGIC_1.toInt())
                GZIPOutputStream(baos).use { gz ->
                    gz.write(utf8Bytes)
                }
                val compressed = baos.toByteArray()
                if (compressed.size < utf8Bytes.size) compressed else utf8Bytes
            }.getOrDefault(utf8Bytes)
        }

        /**
         * Transparently decompresses `"GZ"`-prefixed payloads while enforcing [MAX_WIRE_PACKET_BYTES]
         * on the inflated output to prevent zip-bomb memory exhaustion.
         */
        fun decompressWireJsonIfNeeded(rawBytes: ByteArray): ByteArray? {
            if (rawBytes.size >= 4 && rawBytes[0] == GZIP_MAGIC_0 && rawBytes[1] == GZIP_MAGIC_1) {
                return runCatching {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(2048)
                    var total = 0
                    GZIPInputStream(ByteArrayInputStream(rawBytes, 2, rawBytes.size - 2)).use { gis ->
                        while (true) {
                            val read = gis.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_WIRE_PACKET_BYTES) return null
                            out.write(buf, 0, read)
                        }
                    }
                    out.toByteArray()
                }.getOrNull()
            }
            return rawBytes
        }

        fun sanitizeIncomingPacket(packet: NearbyWirePacket): NearbyWirePacket {
            val cleanName = packet.senderName?.let { raw ->
                NearbyTableBeacon.sanitizeField(raw, "Nearby Player", maxLen = MAX_PLAYER_NAME_LENGTH)
            }
            val cleanNotice = packet.noticeMessage
                ?.replace("\r", " ")
                ?.replace("\n", " ")
                ?.trim()
                ?.take(MAX_NOTICE_LENGTH)
            val cleanAvatar = packet.senderAvatarId?.coerceIn(0, 29)
            return packet.copy(
                senderName = cleanName,
                senderAvatarId = cleanAvatar,
                noticeMessage = cleanNotice,
            )
        }

        @Volatile
        private var SHARED_INSTANCE: NearbyConnectionsManager? = null

        fun shared(context: Context): NearbyConnectionsManager {
            return SHARED_INSTANCE ?: synchronized(this) {
                SHARED_INSTANCE ?: NearbyConnectionsManager(context.applicationContext).also {
                    SHARED_INSTANCE = it
                }
            }
        }
    }

    fun serviceIdFor(gameId: String): String = "$SERVICE_ID_PREFIX$gameId"

    private val appContext = context.applicationContext
    private val client by lazy { Nearby.getConnectionsClient(appContext) }
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val packetAdapter = moshi.adapter(NearbyWirePacket::class.java)

    private val _state = MutableStateFlow(NearbyConnectionUiState())
    val state: StateFlow<NearbyConnectionUiState> = _state.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<Pair<String, NearbyWirePacket>>(extraBufferCapacity = 32)
    val incomingPackets: SharedFlow<Pair<String, NearbyWirePacket>> = _incomingPackets.asSharedFlow()

    private val _disconnectedEndpoints = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val disconnectedEndpoints: SharedFlow<String> = _disconnectedEndpoints.asSharedFlow()

    private val _disconnectedPlayerIds = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val disconnectedPlayerIds: SharedFlow<String> = _disconnectedPlayerIds.asSharedFlow()

    private val _incomingVoiceFrames = MutableSharedFlow<WalkieVoiceFrame>(extraBufferCapacity = 96)
    val incomingVoiceFrames: SharedFlow<WalkieVoiceFrame> = _incomingVoiceFrames.asSharedFlow()

    private val _incomingVoiceSignals = MutableSharedFlow<VoiceSignalPacket>(extraBufferCapacity = 32)
    val incomingVoiceSignals: SharedFlow<VoiceSignalPacket> = _incomingVoiceSignals.asSharedFlow()

    private val pendingEndpointNames = mutableMapOf<String, String>()
    private val pendingHostIds = mutableMapOf<String, String>()
    private val endpointToPlayerId = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val playerIdToEndpoint = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Bounded voice send channel drops stale queued frames under congestion so voice latency never snowballs
    private val voiceSendChannel = Channel<() -> Unit>(capacity = 3, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private var localPlayerName: String = "Player"
    private var localPlayerId: String = ""
    private var localAvatarId: Int = 0
    private var activeGameId: String = GameCatalog.CHINATOWN_ID
    private var hostSessionNonce: String = ""
    private var hostInMatch: Boolean = false
    private var expectedMatchGuestCount: Int = 0
    private var autoReconnectTargetHostId: String? = null
    private var autoReconnectRequested: Boolean = false

    init {
        ioScope.launch {
            for (sendTask in voiceSendChannel) {
                runCatching { sendTask() }
            }
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type != Payload.Type.BYTES) return
            val bytes = payload.asBytes() ?: return

            // 1. Ultra-low-latency binary PING/PONG fast-path (bypasses JSON & coroutine hops)
            if (WalkieTalkieCodec.isPingPongPayload(bytes)) {
                if (!isAllowedPayloadSize(bytes.size, isVoiceFrame = true)) return
                handleIncomingBinaryPingPong(endpointId, bytes)
                return
            }

            // 2. Fast-path binary Walkie-Talkie voice frames (bypass JSON parser completely)
            if (WalkieTalkieCodec.isVoiceFramePayload(bytes)) {
                if (!isAllowedPayloadSize(bytes.size, isVoiceFrame = true)) {
                    Log.w(TAG, "Dropped oversized nearby voice frame (${bytes.size} bytes) from $endpointId")
                    return
                }
                handleIncomingVoiceBytes(endpointId, bytes)
                return
            }

            if (!isAllowedPayloadSize(bytes.size, isVoiceFrame = false)) {
                Log.w(TAG, "Dropped oversized nearby wire packet (${bytes.size} bytes) from $endpointId")
                return
            }

            try {
                val jsonBytes = decompressWireJsonIfNeeded(bytes) ?: return
                val json = String(jsonBytes, StandardCharsets.UTF_8)
                val rawPacket = packetAdapter.fromJson(json) ?: return
                val packet = sanitizeIncomingPacket(rawPacket)

                if (packet.type == "HELLO") {
                    val pid = packet.senderPlayerId?.takeIf { it.isNotBlank() }?.take(64) ?: endpointId
                    replacePlayerEndpoint(pid, endpointId)
                }

                if (packet.type == "VOICE_SIGNAL") {
                    packet.voiceSignal?.let { sig ->
                        handleIncomingVoiceSignal(endpointId, sig)
                    }
                    return
                }

                _incomingPackets.tryEmit(endpointId to packet)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse nearby packet: ${e.message}")
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) = Unit
    }

    /**
     * Associates [playerId] with [newEndpointId] and cleanly disconnects any stale earlier endpoint
     * held by the same player so reconnecting never leaves a ghost connection or consumes two slots.
     */
    fun replacePlayerEndpoint(playerId: String, newEndpointId: String) {
        if (playerId.isBlank() || newEndpointId.isBlank()) return
        val previousEndpoint = playerIdToEndpoint.put(playerId, newEndpointId)
        endpointToPlayerId[newEndpointId] = playerId
        if (previousEndpoint != null && previousEndpoint != newEndpointId) {
            endpointToPlayerId.remove(previousEndpoint, playerId)
            val updatedEndpoints = _state.value.connectedEndpoints - previousEndpoint
            _state.value = _state.value.copy(connectedEndpoints = updatedEndpoints)
            runCatching { client.disconnectFromEndpoint(previousEndpoint) }
        }
    }

    fun disconnectEndpoint(endpointId: String) {
        val removedPid = endpointToPlayerId.remove(endpointId)
        if (removedPid != null) {
            playerIdToEndpoint.remove(removedPid, endpointId)
        }
        _state.value = _state.value.copy(
            connectedEndpoints = _state.value.connectedEndpoints - endpointId,
        )
        runCatching { client.disconnectFromEndpoint(endpointId) }
    }

    private fun handleIncomingBinaryPingPong(fromEndpointId: String, rawBytes: ByteArray) {
        val pkt = WalkieTalkieCodec.deserializePingPong(rawBytes) ?: return
        val isHost = _state.value.role == NearbyRole.HOST
        if (pkt.fromPlayerId.isNotBlank() && isHost) {
            endpointToPlayerId[fromEndpointId] = pkt.fromPlayerId
            playerIdToEndpoint[pkt.fromPlayerId] = fromEndpointId
        }

        val targetId = pkt.toPlayerId
        val forUs = targetId.isNullOrBlank() || targetId == localPlayerId

        // Relay immediately if Host and addressed to another guest (zero re-serialization)
        if (isHost && !targetId.isNullOrBlank() && targetId != localPlayerId) {
            val targetEndpoint = playerIdToEndpoint[targetId]
            if (targetEndpoint != null && targetEndpoint != fromEndpointId) {
                client.sendPayload(targetEndpoint, Payload.fromBytes(rawBytes))
            }
            return
        }

        if (!forUs) return

        if (!pkt.isPong) {
            // Instant sub-millisecond PONG turnaround directly on receipt (no coroutine / JSON hops!)
            val pongBytes = WalkieTalkieCodec.serializePingPong(
                isPong = true,
                timestampMs = pkt.timestampMs,
                fromPlayerId = localPlayerId,
                toPlayerId = pkt.fromPlayerId,
            )
            client.sendPayload(fromEndpointId, Payload.fromBytes(pongBytes))
        } else {
            _incomingVoiceSignals.tryEmit(
                VoiceSignalPacket(
                    signalType = VoiceSignalType.PONG.name,
                    fromPlayerId = pkt.fromPlayerId,
                    fromName = "",
                    toPlayerId = pkt.toPlayerId,
                    timestampMs = pkt.timestampMs,
                ),
            )
        }
    }

    private fun handleIncomingVoiceBytes(fromEndpointId: String, rawBytes: ByteArray) {
        val frame = WalkieTalkieCodec.deserializeFrame(rawBytes) ?: return
        if (frame.senderPlayerId.isNotBlank() && _state.value.role == NearbyRole.HOST) {
            endpointToPlayerId[fromEndpointId] = frame.senderPlayerId
            playerIdToEndpoint[frame.senderPlayerId] = fromEndpointId
        }

        if (_state.value.role == NearbyRole.HOST) {
            if (frame.isPrivate) {
                val targetId = frame.targetPlayerId
                if (targetId == localPlayerId) {
                    _incomingVoiceFrames.tryEmit(frame)
                } else if (!targetId.isNullOrBlank()) {
                    val targetEndpoint = playerIdToEndpoint[targetId]
                    if (targetEndpoint != null && targetEndpoint != fromEndpointId) {
                        voiceSendChannel.trySend {
                            client.sendPayload(targetEndpoint, Payload.fromBytes(rawBytes))
                        }
                    }
                }
            } else {
                // Relay to other guests immediately via async voice queue, then deliver locally
                val others = _state.value.connectedEndpoints.keys.filter { it != fromEndpointId }
                if (others.isNotEmpty()) {
                    voiceSendChannel.trySend {
                        client.sendPayload(others, Payload.fromBytes(rawBytes))
                    }
                }
                _incomingVoiceFrames.tryEmit(frame)
            }
        } else {
            if (!frame.isPrivate || frame.targetPlayerId == localPlayerId) {
                _incomingVoiceFrames.tryEmit(frame)
            }
        }
    }

    private fun handleIncomingVoiceSignal(fromEndpointId: String, signal: VoiceSignalPacket) {
        if (signal.fromPlayerId.isNotBlank() && _state.value.role == NearbyRole.HOST) {
            endpointToPlayerId[fromEndpointId] = signal.fromPlayerId
            playerIdToEndpoint[signal.fromPlayerId] = fromEndpointId
        }

        if (_state.value.role == NearbyRole.HOST) {
            val targetId = signal.toPlayerId
            when {
                targetId.isNullOrBlank() -> {
                    _incomingVoiceSignals.tryEmit(signal)
                    val others = _state.value.connectedEndpoints.keys.filter { it != fromEndpointId }
                    if (others.isNotEmpty()) {
                        sendPacketToMany(
                            others,
                            NearbyWirePacket(type = "VOICE_SIGNAL", gameId = activeGameId, voiceSignal = signal),
                        )
                    }
                }
                targetId == localPlayerId -> {
                    _incomingVoiceSignals.tryEmit(signal)
                }
                else -> {
                    val targetEndpoint = playerIdToEndpoint[targetId]
                    if (targetEndpoint != null && targetEndpoint != fromEndpointId) {
                        sendPacket(
                            targetEndpoint,
                            NearbyWirePacket(type = "VOICE_SIGNAL", gameId = activeGameId, voiceSignal = signal),
                        )
                    }
                }
            }
        } else {
            if (signal.toPlayerId.isNullOrBlank() || signal.toPlayerId == localPlayerId) {
                _incomingVoiceSignals.tryEmit(signal)
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            val friendlyName = NearbyTableBeacon.extractDisplayName(info.endpointName)
            pendingEndpointNames[endpointId] = friendlyName
            val currentCount = _state.value.connectedEndpoints.size
            val maxGuests = (GameCatalog.gameById(activeGameId)?.maxPlayers ?: 5) - 1
            // While a match is live, accept provisionally so returning players whose old endpoint hasn't
            // timed out yet can present their persistent playerId in HELLO and reclaim their seat.
            if (_state.value.role == NearbyRole.HOST && !hostInMatch && currentCount >= maxGuests) {
                client.rejectConnection(endpointId)
                return
            }
            client.acceptConnection(endpointId, payloadCallback)
            _state.value = _state.value.copy(
                statusMessage = "Connecting with $friendlyName (${info.authenticationDigits})...",
                errorMessage = null,
            )
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            val endpointName = pendingEndpointNames.remove(endpointId) ?: "Nearby Player"
            val hostIdForEndpoint = pendingHostIds.remove(endpointId)
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    val updated = _state.value.connectedEndpoints + (endpointId to endpointName)
                    val isGuest = _state.value.role == NearbyRole.GUEST
                    if (isGuest) {
                        autoReconnectRequested = false
                    }
                    _state.value = _state.value.copy(
                        connectedEndpoints = updated,
                        hostEndpointId = if (isGuest) endpointId else _state.value.hostEndpointId,
                        connectedHostPlayerId = if (isGuest) (hostIdForEndpoint ?: _state.value.connectedHostPlayerId) else _state.value.connectedHostPlayerId,
                        connectedHostName = if (isGuest) endpointName else _state.value.connectedHostName,
                        discovering = if (isGuest) false else _state.value.discovering,
                        reconnecting = false,
                        statusMessage = if (isGuest) {
                            "Connected to $endpointName's table!"
                        } else {
                            val maxP = GameCatalog.gameById(activeGameId)?.maxPlayers ?: 5
                            "$endpointName connected (${(updated.size + 1).coerceAtMost(maxP)}/$maxP)."
                        },
                        errorMessage = null,
                    )
                    if (isGuest) {
                        client.stopDiscovery()
                        sendPacket(
                            endpointId,
                            NearbyWirePacket(
                                type = "HELLO",
                                gameId = activeGameId,
                                senderName = localPlayerName,
                                senderPlayerId = localPlayerId,
                                senderAvatarId = localAvatarId,
                            )
                        )
                    } else if (hostInMatch && updated.size >= expectedMatchGuestCount && _state.value.advertising) {
                        // All match guests are connected again — pause advertising to eliminate Wi-Fi/BT ping spikes
                        client.stopAdvertising()
                        _state.value = _state.value.copy(advertising = false)
                    }
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    _state.value = _state.value.copy(
                        reconnecting = false,
                        errorMessage = "Connection to $endpointName was rejected (table may be full or already started).",
                    )
                }
                else -> {
                    _state.value = _state.value.copy(
                        reconnecting = false,
                        errorMessage = "Connection to $endpointName failed. Try again.",
                    )
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            val name = _state.value.connectedEndpoints[endpointId] ?: "Player"
            val updated = _state.value.connectedEndpoints - endpointId
            val lostHost = _state.value.hostEndpointId == endpointId
            val removedPid = endpointToPlayerId.remove(endpointId)
            val wasStaleReplacedEndpoint = removedPid != null && playerIdToEndpoint[removedPid] != endpointId
            if (removedPid != null && !wasStaleReplacedEndpoint) {
                playerIdToEndpoint.remove(removedPid, endpointId)
            }

            _state.value = _state.value.copy(
                connectedEndpoints = updated,
                hostEndpointId = if (lostHost) null else _state.value.hostEndpointId,
                reconnecting = false,
                statusMessage = if (lostHost) "Disconnected from host table." else "$name disconnected.",
                errorMessage = if (lostHost) "Connection to Host was lost. Tap Reconnect to resume." else null,
            )

            // If a guest dropped mid-match, immediately resume in-match advertising so 1-tap reconnect finds us
            if (_state.value.role == NearbyRole.HOST && hostInMatch && !wasStaleReplacedEndpoint && !_state.value.advertising) {
                startHostBeaconAdvertising()
            }

            if (!wasStaleReplacedEndpoint) {
                if (removedPid != null) {
                    _disconnectedPlayerIds.tryEmit(removedPid)
                }
                _disconnectedEndpoints.tryEmit(endpointId)
            }
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val parsed = NearbyTableBeacon.parse(
                rawEndpointName = info.endpointName,
                expectedGameId = activeGameId,
                localPlayerId = localPlayerId,
                expectedServiceId = serviceIdFor(activeGameId),
                actualServiceId = info.serviceId,
            )
            if (parsed == null) {
                Log.d(TAG, "Ignoring non-GuildHall/stale/self endpoint: '${info.endpointName}' (service=${info.serviceId})")
                return
            }

            val discovered = DiscoveredTable(
                endpointId = endpointId,
                tableName = parsed.displayName,
                gameId = parsed.gameId,
                hostPlayerId = parsed.hostPlayerId,
                sessionNonce = parsed.sessionNonce,
                inMatch = parsed.inMatch,
            )
            val merged = NearbyTableBeacon.mergeDiscoveredTable(_state.value.discoveredTables, discovered)
            _state.value = _state.value.copy(
                discoveredTables = merged,
                statusMessage = "Found nearby table: ${parsed.displayName}",
            )

            // If Guest is actively trying one-tap in-match reconnect, auto-connect to their host table
            val shouldAutoConnect = _state.value.role == NearbyRole.GUEST &&
                autoReconnectRequested &&
                _state.value.hostEndpointId == null &&
                (
                    (!autoReconnectTargetHostId.isNullOrBlank() && parsed.hostPlayerId == autoReconnectTargetHostId) ||
                        (autoReconnectTargetHostId.isNullOrBlank() && parsed.inMatch)
                    )
            if (shouldAutoConnect) {
                autoReconnectRequested = false
                connectToTable(endpointId, parsed.displayName, hostPlayerId = parsed.hostPlayerId)
            }
        }

        override fun onEndpointLost(endpointId: String) {
            _state.value = _state.value.copy(
                discoveredTables = _state.value.discoveredTables.filterNot { it.endpointId == endpointId }
            )
        }
    }

    fun startHosting(
        hostDisplayName: String,
        playerId: String,
        avatarId: Int = 0,
        gameId: String = GameCatalog.CHINATOWN_ID,
    ) {
        stopAll()
        localPlayerName = hostDisplayName.ifBlank { "Host" }
        localPlayerId = playerId
        localAvatarId = avatarId
        activeGameId = gameId
        hostSessionNonce = UUID.randomUUID().toString().replace("-", "").take(6)
        hostInMatch = false
        _state.value = NearbyConnectionUiState(
            role = NearbyRole.HOST,
            advertising = true,
            statusMessage = "Broadcasting \"$localPlayerName\" over Bluetooth & Wi-Fi...",
        )
        startHostBeaconAdvertising()
    }

    /**
     * Updates the advertised beacon phase (Lobby vs In-Match Reconnect) without dropping
     * any currently connected guests.
     *
     * While a match is live and all guests are connected, pauses BLE/Wi-Fi advertising to
     * eliminate periodic radio channel-hopping ping spikes. Advertising auto-resumes the
     * instant any guest disconnects so 1-tap reconnect stays seamless.
     */
    fun updateHostMatchStatus(inMatch: Boolean) {
        if (_state.value.role != NearbyRole.HOST) return
        hostInMatch = inMatch
        if (inMatch) {
            expectedMatchGuestCount = maxOf(expectedMatchGuestCount, _state.value.connectedEndpoints.size)
            client.stopAdvertising()
            _state.value = _state.value.copy(advertising = false)
            if (_state.value.connectedEndpoints.size < expectedMatchGuestCount) {
                startHostBeaconAdvertising()
            }
        } else {
            expectedMatchGuestCount = 0
            client.stopAdvertising()
            startHostBeaconAdvertising()
        }
    }

    private fun startHostBeaconAdvertising() {
        val options = AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .setLowPower(false)
            .setConnectionType(ConnectionType.BALANCED)
            .build()
        val beacon = NearbyTableBeacon.encode(
            gameId = activeGameId,
            hostPlayerId = localPlayerId,
            sessionNonce = hostSessionNonce,
            inMatch = hostInMatch,
            displayName = localPlayerName,
        )
        client.startAdvertising(beacon, serviceIdFor(activeGameId), connectionLifecycleCallback, options)
            .addOnSuccessListener {
                _state.value = _state.value.copy(advertising = true)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to start advertising", e)
                _state.value = _state.value.copy(
                    advertising = false,
                    errorMessage = "Could not start hosting: ${e.localizedMessage ?: "Check Bluetooth & Wi-Fi permissions."}",
                )
            }
    }

    fun startScanning(
        guestDisplayName: String,
        playerId: String,
        avatarId: Int = 0,
        gameId: String = GameCatalog.CHINATOWN_ID,
    ) {
        stopAll()
        localPlayerName = guestDisplayName.ifBlank { "Player" }
        localPlayerId = playerId
        localAvatarId = avatarId
        activeGameId = gameId
        autoReconnectTargetHostId = null
        autoReconnectRequested = false
        val options = DiscoveryOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .setLowPower(false)
            .build()
        _state.value = NearbyConnectionUiState(
            role = NearbyRole.GUEST,
            discovering = true,
            statusMessage = "Scanning nearby Bluetooth & Wi-Fi tables...",
        )
        client.startDiscovery(serviceIdFor(gameId), discoveryCallback, options)
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to start discovery", e)
                _state.value = _state.value.copy(
                    discovering = false,
                    errorMessage = "Could not scan nearby tables: ${e.localizedMessage ?: "Check Bluetooth & Wi-Fi permissions."}",
                )
            }
    }

    /**
     * One-tap in-match guest reconnect: preserves known host identity, starts scanning, and
     * automatically reconnects as soon as the host's live table beacon is detected.
     */
    fun startQuickReconnect(
        guestDisplayName: String,
        playerId: String,
        avatarId: Int = 0,
        gameId: String = GameCatalog.CHINATOWN_ID,
    ) {
        val knownHostId = _state.value.connectedHostPlayerId
        val knownHostName = _state.value.connectedHostName
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        pendingEndpointNames.clear()
        pendingHostIds.clear()
        localPlayerName = guestDisplayName.ifBlank { "Player" }
        localPlayerId = playerId
        localAvatarId = avatarId
        activeGameId = gameId
        autoReconnectTargetHostId = knownHostId
        autoReconnectRequested = true

        val options = DiscoveryOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .build()
        _state.value = _state.value.copy(
            role = NearbyRole.GUEST,
            advertising = false,
            discovering = true,
            reconnecting = true,
            discoveredTables = emptyList(),
            connectedEndpoints = emptyMap(),
            hostEndpointId = null,
            statusMessage = if (!knownHostName.isNullOrBlank()) {
                "Reconnecting to $knownHostName's table..."
            } else {
                "Searching for host table to reconnect..."
            },
            errorMessage = null,
        )
        client.startDiscovery(serviceIdFor(gameId), discoveryCallback, options)
            .addOnFailureListener { e ->
                autoReconnectRequested = false
                _state.value = _state.value.copy(
                    discovering = false,
                    reconnecting = false,
                    errorMessage = "Reconnect scan failed: ${e.localizedMessage ?: "Check Bluetooth & Wi-Fi."}",
                )
            }
    }

    fun connectToTable(endpointId: String, tableName: String, hostPlayerId: String? = null) {
        val resolvedHostId = hostPlayerId
            ?: _state.value.discoveredTables.firstOrNull { it.endpointId == endpointId }?.hostPlayerId
        if (!resolvedHostId.isNullOrBlank()) {
            pendingHostIds[endpointId] = resolvedHostId
        }
        _state.value = _state.value.copy(
            statusMessage = "Requesting seat at $tableName...",
            errorMessage = null,
        )
        client.requestConnection(localPlayerName, endpointId, connectionLifecycleCallback)
            .addOnFailureListener { e ->
                pendingHostIds.remove(endpointId)
                _state.value = _state.value.copy(
                    reconnecting = false,
                    errorMessage = "Failed to connect to $tableName: ${e.localizedMessage}",
                )
            }
    }

    fun broadcastRoster(roster: List<LobbySeat>, voiceChatEnabled: Boolean = true) {
        val endpoints = _state.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(
                type = "ROSTER_SYNC",
                gameId = activeGameId,
                roster = roster,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun broadcastGameState(gameState: GameState, voiceChatEnabled: Boolean? = null) {
        val endpoints = _state.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = GameCatalog.CHINATOWN_ID,
                gameState = gameState,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendGameStateToEndpoint(endpointId: String, gameState: GameState, voiceChatEnabled: Boolean? = null) {
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = GameCatalog.CHINATOWN_ID,
                gameState = gameState,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendActionToHost(action: PlayerAction) {
        val hostId = _state.value.hostEndpointId ?: return
        sendPacket(hostId, NearbyWirePacket(type = "PLAYER_ACTION", gameId = GameCatalog.CHINATOWN_ID, action = action))
    }

    fun broadcastRiskState(riskStateJson: String, voiceChatEnabled: Boolean? = null) {
        val endpoints = _state.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = GameCatalog.RISK_ID,
                riskStateJson = riskStateJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendRiskStateToEndpoint(endpointId: String, riskStateJson: String, voiceChatEnabled: Boolean? = null) {
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = GameCatalog.RISK_ID,
                riskStateJson = riskStateJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendSeatAssigned(endpointId: String, gameId: String, assignedPlayerId: String) {
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "SEAT_ASSIGNED",
                gameId = gameId,
                assignedPlayerId = assignedPlayerId,
            ),
        )
    }

    fun sendJoinRejected(endpointId: String, gameId: String, message: String) {
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "JOIN_REJECTED",
                gameId = gameId,
                noticeMessage = message,
            ),
        )
    }

    fun sendRiskActionToHost(riskActionJson: String) {
        val hostId = _state.value.hostEndpointId ?: return
        sendPacket(
            hostId,
            NearbyWirePacket(type = "PLAYER_ACTION", gameId = GameCatalog.RISK_ID, riskActionJson = riskActionJson),
        )
    }

    fun sendVoiceFrame(frame: WalkieVoiceFrame) {
        val raw = WalkieTalkieCodec.serializeFrame(frame)
        val current = _state.value
        when (current.role) {
            NearbyRole.HOST -> {
                if (frame.isPrivate) {
                    val targetId = frame.targetPlayerId ?: return
                    val endpoint = playerIdToEndpoint[targetId] ?: return
                    voiceSendChannel.trySend {
                        client.sendPayload(endpoint, Payload.fromBytes(raw))
                    }
                } else {
                    val endpoints = current.connectedEndpoints.keys.toList()
                    if (endpoints.isNotEmpty()) {
                        voiceSendChannel.trySend {
                            client.sendPayload(endpoints, Payload.fromBytes(raw))
                        }
                    }
                }
            }
            NearbyRole.GUEST -> {
                val hostId = current.hostEndpointId ?: return
                voiceSendChannel.trySend {
                    client.sendPayload(hostId, Payload.fromBytes(raw))
                }
            }
            NearbyRole.IDLE -> Unit
        }
    }

    fun sendVoiceSignal(signal: VoiceSignalPacket) {
        val current = _state.value
        // Ultra-low-latency binary fast-path for PING / PONG (skips Moshi JSON serialization completely)
        val sigType = signal.typeEnum()
        if (sigType == VoiceSignalType.PING || sigType == VoiceSignalType.PONG) {
            val raw = WalkieTalkieCodec.serializePingPong(
                isPong = sigType == VoiceSignalType.PONG,
                timestampMs = signal.timestampMs ?: System.currentTimeMillis(),
                fromPlayerId = signal.fromPlayerId,
                toPlayerId = signal.toPlayerId,
            )
            when (current.role) {
                NearbyRole.HOST -> {
                    val targetId = signal.toPlayerId
                    if (targetId.isNullOrBlank()) {
                        val endpoints = current.connectedEndpoints.keys.toList()
                        if (endpoints.isNotEmpty()) {
                            ioScope.launch { runCatching { client.sendPayload(endpoints, Payload.fromBytes(raw)) } }
                        }
                    } else {
                        val endpoint = playerIdToEndpoint[targetId] ?: return
                        ioScope.launch { runCatching { client.sendPayload(endpoint, Payload.fromBytes(raw)) } }
                    }
                }
                NearbyRole.GUEST -> {
                    val hostId = current.hostEndpointId ?: return
                    ioScope.launch { runCatching { client.sendPayload(hostId, Payload.fromBytes(raw)) } }
                }
                NearbyRole.IDLE -> Unit
            }
            return
        }

        val packet = NearbyWirePacket(
            type = "VOICE_SIGNAL",
            gameId = activeGameId,
            voiceSignal = signal,
        )
        when (current.role) {
            NearbyRole.HOST -> {
                val targetId = signal.toPlayerId
                if (targetId.isNullOrBlank()) {
                    val endpoints = current.connectedEndpoints.keys.toList()
                    if (endpoints.isNotEmpty()) sendPacketToMany(endpoints, packet)
                } else {
                    val endpoint = playerIdToEndpoint[targetId] ?: return
                    sendPacket(endpoint, packet)
                }
            }
            NearbyRole.GUEST -> {
                val hostId = current.hostEndpointId ?: return
                sendPacket(hostId, packet)
            }
            NearbyRole.IDLE -> Unit
        }
    }

    private fun sendPacket(endpointId: String, packet: NearbyWirePacket) {
        ioScope.launch {
            runCatching {
                val utf8 = packetAdapter.toJson(packet).toByteArray(StandardCharsets.UTF_8)
                val wireBytes = compressWireJsonIfBeneficial(utf8)
                client.sendPayload(endpointId, Payload.fromBytes(wireBytes))
            }
        }
    }

    private fun sendPacketToMany(endpoints: List<String>, packet: NearbyWirePacket) {
        ioScope.launch {
            runCatching {
                val utf8 = packetAdapter.toJson(packet).toByteArray(StandardCharsets.UTF_8)
                val wireBytes = compressWireJsonIfBeneficial(utf8)
                client.sendPayload(endpoints, Payload.fromBytes(wireBytes))
            }
        }
    }

    fun stopAll() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        pendingEndpointNames.clear()
        pendingHostIds.clear()
        endpointToPlayerId.clear()
        playerIdToEndpoint.clear()
        hostInMatch = false
        expectedMatchGuestCount = 0
        hostSessionNonce = ""
        autoReconnectTargetHostId = null
        autoReconnectRequested = false
        _state.value = NearbyConnectionUiState()
    }
}
