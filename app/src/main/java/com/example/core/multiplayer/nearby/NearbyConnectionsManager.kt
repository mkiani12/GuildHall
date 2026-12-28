package com.example.core.multiplayer.nearby

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.core.registry.GameCatalog
import com.example.core.voice.VoiceSignalPacket
import com.example.core.voice.VoiceSignalType
import com.example.core.voice.WalkieTalkieCodec
import com.example.core.voice.WalkieVoiceFrame
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerAction
import com.google.android.gms.common.api.ApiException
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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
    val type: String, // "ROSTER_SYNC", "STATE_SYNC", "PLAYER_ACTION", "HELLO", "HELLO_CHALLENGE", "SEAT_ASSIGNED", "JOIN_REJECTED", "VOICE_SIGNAL"
    val gameId: String = "",
    val senderName: String? = null,
    val senderPlayerId: String? = null,
    val senderAvatarId: Int? = null,
    val senderOnlineUid: String? = null,
    val assignedPlayerId: String? = null,
    val noticeMessage: String? = null,
    val roster: List<LobbySeat>? = null,
    val gameState: GameState? = null,
    val action: PlayerAction? = null,
    val riskStateJson: String? = null,
    val riskActionJson: String? = null,
    val marsStateJson: String? = null,
    val marsActionJson: String? = null,
    val dowStateJson: String? = null,
    val dowActionJson: String? = null,
    val stateJson: String? = null,
    val actionJson: String? = null,
    val voiceSignal: VoiceSignalPacket? = null,
    val voiceChatEnabled: Boolean? = null,
    val prepEnabled: Boolean? = null,
    val prepStateJson: String? = null,
    val prepActionJson: String? = null,
    val riskOptionsJson: String? = null,
    val sessionToken: String? = null,
    val authChallenge: String? = null,
    val tokenProof: String? = null,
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
    val activeGameId: String = GameCatalog.CHINATOWN_ID,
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

data class RadioHardwareSnapshot(
    val bluetoothEnabled: Boolean? = null,
    val wifiEnabled: Boolean? = null,
    val locationEnabled: Boolean? = null,
    val sdkInt: Int = 33,
)

/**
 * Pure, testable permission & radio diagnostic helper for Google Play Services Nearby Connections.
 * Eliminates SDK-version permission mismatches (e.g. requesting maxSdkVersion=32 ACCESS_FINE_LOCATION
 * on Android 13+) and maps cryptic 8007 STATUS_RADIO_ERROR codes to clear, actionable recovery steps.
 */
object NearbyRadioHelper {
    private const val STATUS_MISSING_PERM_START = 8030
    private const val STATUS_MISSING_PERM_END = 8039

    fun requiredPermissionsForSdk(sdkInt: Int): List<String> = buildList {
        if (sdkInt >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_ADVERTISE)
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        // ACCESS_FINE_LOCATION has maxSdkVersion="32" in AndroidManifest.xml per Google Nearby docs
        if (sdkInt <= Build.VERSION_CODES.S_V2) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun requiredPermissions(): Array<String> =
        requiredPermissionsForSdk(Build.VERSION.SDK_INT).toTypedArray()

    fun hasAllRequiredPermissions(context: Context): Boolean {
        val required = requiredPermissionsForSdk(Build.VERSION.SDK_INT)
        return required.all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun captureRadioSnapshot(context: Context): RadioHardwareSnapshot {
        val appCtx = context.applicationContext
        val btEnabled = runCatching {
            val mgr = appCtx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            mgr?.adapter?.isEnabled
        }.getOrNull()
        val wifiEnabled = runCatching {
            val mgr = appCtx.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            mgr?.isWifiEnabled
        }.getOrNull()
        val locationEnabled = runCatching {
            val mgr = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            mgr?.let { LocationManagerCompat.isLocationEnabled(it) }
        }.getOrNull()
        return RadioHardwareSnapshot(
            bluetoothEnabled = btEnabled,
            wifiEnabled = wifiEnabled,
            locationEnabled = locationEnabled,
            sdkInt = Build.VERSION.SDK_INT,
        )
    }

    fun isRetryableRadioError(statusCode: Int?): Boolean = when (statusCode) {
        ConnectionsStatusCodes.STATUS_RADIO_ERROR,
        ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING,
        ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING,
        ConnectionsStatusCodes.STATUS_ERROR,
        -> true
        else -> false
    }

    fun diagnoseRadioError(
        isHosting: Boolean,
        statusCode: Int?,
        fallbackMessage: String?,
        snapshot: RadioHardwareSnapshot,
    ): String {
        val verb = if (isHosting) "host" else "scan for"
        if (statusCode != null && statusCode in STATUS_MISSING_PERM_START..STATUS_MISSING_PERM_END) {
            return "Nearby Bluetooth & Wi-Fi permissions are required to $verb a local table. Please allow them in App Settings."
        }
        if (snapshot.bluetoothEnabled == false && snapshot.wifiEnabled == false) {
            return "Bluetooth and Wi-Fi are turned off. Turn on Bluetooth and Wi-Fi, then tap ${if (isHosting) "Host Table" else "Scan"} again."
        }
        if (snapshot.bluetoothEnabled == false) {
            return "Bluetooth is turned off. Turn on Bluetooth (along with Wi-Fi) so Nearby Connections can $verb local tables, then retry."
        }
        if (snapshot.sdkInt <= Build.VERSION_CODES.S_V2 && snapshot.locationEnabled == false) {
            return "Location Services are turned off. Android 12 and below require Location ON for local Nearby play."
        }
        if (statusCode == ConnectionsStatusCodes.STATUS_RADIO_ERROR) {
            if (snapshot.locationEnabled == false) {
                return "Local radio could not start (Bluetooth/Wi-Fi/Location). Turn on Bluetooth, Wi-Fi, and Location Services, then tap retry."
            }
            return "Local Bluetooth/Wi-Fi radio is busy or unavailable. Toggle Bluetooth & Wi-Fi off/on (or disable active hotspot/VPN) and retry."
        }
        return "Could not $verb local table: ${fallbackMessage ?: "Check Bluetooth & Wi-Fi permissions."}"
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

        private const val RADIO_SETTLE_DELAY_MS = 250L
        private const val RADIO_RETRY_BACKOFF_1_MS = 450L
        private const val RADIO_RETRY_BACKOFF_2_MS = 900L
        private const val MAX_RADIO_RETRY_ATTEMPT = 2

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
                senderOnlineUid = null,
                noticeMessage = cleanNotice,
            )
        }

        private val HOST_BOUND_PACKET_TYPES = setOf(
            "HELLO",
            "PLAYER_ACTION",
            "GAME_ACTION",
            "PREP_ACTION",
        )

        private val GUEST_BOUND_PACKET_TYPES = setOf(
            "SEAT_ASSIGNED",
            "JOIN_REJECTED",
            "ROSTER_SYNC",
            "PREP_SYNC",
            "STATE_SYNC",
        )

        /**
         * Central transport security gate (SEC-01 / SEC-02):
         * - Enforces strict role & direction isolation (guests may never send host-only control
         *   packets like SEAT_ASSIGNED, JOIN_REJECTED, ROSTER_SYNC, PREP_SYNC, or STATE_SYNC;
         *   non-host endpoints may never send guest-bound packets).
         * - Requires every guest -> host packet (including post-HELLO PLAYER_ACTION/GAME_ACTION/
         *   PREP_ACTION) to come from an authenticated endpoint in [NearbyEndpointAuthRegistry]
         *   and rewrites `senderPlayerId` to the registry's bound seat ID so VMs never trust
         *   spoofable wire sender fields.
         */
        fun filterAuthenticatedIncomingPacket(
            role: NearbyRole,
            hostEndpointId: String?,
            endpointId: String,
            authenticatedPlayerId: String?,
            packet: NearbyWirePacket,
            activeGameId: String? = null,
        ): NearbyWirePacket? {
            if (!activeGameId.isNullOrBlank() && packet.gameId != activeGameId) {
                return null
            }
            return when (packet.type) {
                in HOST_BOUND_PACKET_TYPES -> {
                    if (role != NearbyRole.HOST) return null
                    val boundPid = authenticatedPlayerId?.takeIf { it.isNotBlank() } ?: return null
                    packet.copy(senderPlayerId = boundPid)
                }
                in GUEST_BOUND_PACKET_TYPES -> {
                    if (role != NearbyRole.GUEST) return null
                    if (hostEndpointId.isNullOrBlank() || endpointId != hostEndpointId) return null
                    packet
                }
                else -> null
            }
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
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }
    private val packetAdapter by lazy { moshi.adapter(NearbyWirePacket::class.java) }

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
    private val pendingSessionNonces = mutableMapOf<String, String>()
    private val pendingInMatchFlags = mutableMapOf<String, Boolean>()
    private val endpointAuth = NearbyEndpointAuthRegistry()
    // Host-side one-time 128-bit connection challenges keyed by endpointId (SEC-01)
    private val pendingHostChallenges = java.util.concurrent.ConcurrentHashMap<String, String>()
    // Per-link UKEY2/ECDH channel binding token captured in onConnectionInitiated to block MITM relay (SEC-01)
    private val endpointChannelBindings = java.util.concurrent.ConcurrentHashMap<String, String>()
    // Guest-side pending cached token awaiting host HELLO_CHALLENGE so raw tokens are never sent in plaintext
    @Volatile
    private var pendingGuestChallengeToken: String? = null
    // Buffers a HELLO_CHALLENGE that arrives before onConnectionResult initializes pendingGuestChallengeToken
    @Volatile
    private var pendingIncomingChallenge: Pair<String, String>? = null
    private var guestChallengeRetryJob: Job? = null
    // Guest-side cache of host-issued session tokens keyed by "$gameId|$hostPlayerId|$sessionNonce"
    private val guestSessionTokensByHost = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Bounded voice send channel drops stale queued frames under congestion so voice latency never snowballs
    private val voiceSendChannel = Channel<() -> Unit>(capacity = 3, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private var localPlayerName: String = "Player"
    private var localPlayerId: String = ""
    private var localAvatarId: Int = 0
    private var activeGameId: String = GameCatalog.CHINATOWN_ID
    private var hostSessionNonce: String = ""
    private var connectedHostSessionNonce: String? = null
    private var hostInMatch: Boolean = false
    private var expectedMatchGuestCount: Int = 0
    private var autoReconnectTargetHostId: String? = null
    private var autoReconnectTargetSessionNonce: String? = null
    private var autoReconnectRequested: Boolean = false
    private var radioLifecycleJob: Job? = null
    private var hadActiveNearbyRadio: Boolean = false
    @Volatile
    private var radioOperationToken: Long = 0L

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
                    Log.w(TAG, "Dropped oversized nearby voice frame (${bytes.size} bytes)")
                    return
                }
                handleIncomingVoiceBytes(endpointId, bytes)
                return
            }

            if (!isAllowedPayloadSize(bytes.size, isVoiceFrame = false)) {
                Log.w(TAG, "Dropped oversized nearby wire packet (${bytes.size} bytes)")
                return
            }

            try {
                val jsonBytes = decompressWireJsonIfNeeded(bytes) ?: return
                val json = String(jsonBytes, StandardCharsets.UTF_8)
                val rawPacket = packetAdapter.fromJson(json) ?: return
                val packet = sanitizeIncomingPacket(rawPacket)

                if (packet.type == "HELLO_CHALLENGE_REQ") {
                    if (
                        _state.value.role == NearbyRole.HOST &&
                        endpointId in _state.value.connectedEndpoints &&
                        packet.gameId == activeGameId
                    ) {
                        val challenge = pendingHostChallenges.computeIfAbsent(endpointId) {
                            NearbyEndpointAuthRegistry.generateSecureSessionToken()
                        }
                        sendPacket(
                            endpointId,
                            NearbyWirePacket(
                                type = "HELLO_CHALLENGE",
                                gameId = activeGameId,
                                authChallenge = challenge,
                            ),
                        )
                    }
                    return
                }

                if (packet.type == "HELLO_CHALLENGE") {
                    if (
                        _state.value.role == NearbyRole.GUEST &&
                        packet.gameId == activeGameId
                    ) {
                        val challenge = packet.authChallenge?.takeIf { it.isNotBlank() }
                        val hostEp = _state.value.hostEndpointId
                        val cachedToken = pendingGuestChallengeToken
                        if (challenge != null) {
                            if (hostEp != null && endpointId == hostEp && cachedToken != null) {
                                sendGuestChallengeHello(endpointId, cachedToken, challenge)
                            } else if (hostEp == null || endpointId == hostEp) {
                                // Challenge arrived ahead of onConnectionResult; buffer until token is resolved.
                                pendingIncomingChallenge = endpointId to challenge
                            }
                        }
                    }
                    return
                }

                if (packet.type == "SESSION_TOKEN") {
                    if (
                        _state.value.role == NearbyRole.GUEST &&
                        endpointId == _state.value.hostEndpointId &&
                        packet.gameId == activeGameId
                    ) {
                        val token = packet.sessionToken?.takeIf { it.isNotBlank() }
                        val hostKey = guestHostTokenKey(
                            activeGameId,
                            _state.value.connectedHostPlayerId,
                            connectedHostSessionNonce,
                        )
                        if (token != null && hostKey != null) {
                            if (guestSessionTokensByHost.size >= 16) guestSessionTokensByHost.clear()
                            guestSessionTokensByHost[hostKey] = token
                        }
                    }
                    return
                }

                if (packet.type == "HELLO") {
                    if (_state.value.role == NearbyRole.HOST) {
                        if (packet.gameId.isBlank() || packet.gameId != activeGameId) {
                            Log.w(TAG, "Rejected Nearby HELLO for mismatched/empty gameId=${packet.gameId} (active=$activeGameId)")
                            sendPacket(
                                endpointId,
                                NearbyWirePacket(
                                    type = "JOIN_REJECTED",
                                    gameId = activeGameId,
                                    noticeMessage = "This host table is running a different game.",
                                ),
                            )
                            disconnectEndpoint(endpointId)
                            return
                        }
                        val pid = packet.senderPlayerId?.takeIf { it.isNotBlank() }?.take(64) ?: endpointId
                        val hostChallenge = pendingHostChallenges.remove(endpointId)
                        val channelBinding = endpointChannelBindings[endpointId].orEmpty()
                        when (
                            val auth = endpointAuth.authenticateHello(
                                endpointId = endpointId,
                                claimedPlayerId = pid,
                                presentedToken = null,
                                challenge = hostChallenge,
                                tokenProof = packet.tokenProof,
                                gameId = activeGameId,
                                channelBinding = channelBinding,
                                allowDirectToken = false,
                                requireChannelBinding = true,
                            )
                        ) {
                            is NearbyEndpointAuthRegistry.HelloAuthResult.Rejected -> {
                                Log.w(TAG, "Rejected spoofed/unauthorized Nearby HELLO: ${auth.reason}")
                                sendPacket(
                                    endpointId,
                                    NearbyWirePacket(
                                        type = "JOIN_REJECTED",
                                        gameId = activeGameId,
                                        noticeMessage = "Seat identity verification failed.",
                                    ),
                                )
                                disconnectEndpoint(endpointId)
                                return
                            }
                            is NearbyEndpointAuthRegistry.HelloAuthResult.Accepted -> {
                                auth.replacedEndpointId?.let { staleEp ->
                                    val updatedEndpoints = _state.value.connectedEndpoints - staleEp
                                    _state.value = _state.value.copy(connectedEndpoints = updatedEndpoints)
                                    runCatching { client.disconnectFromEndpoint(staleEp) }
                                }
                                sendPacket(
                                    endpointId,
                                    NearbyWirePacket(
                                        type = "SESSION_TOKEN",
                                        gameId = activeGameId,
                                        assignedPlayerId = auth.playerId,
                                        sessionToken = auth.sessionToken,
                                    ),
                                )
                            }
                        }
                    }
                }

                val currentState = _state.value
                if (packet.type == "VOICE_SIGNAL") {
                    val isAllowedVoicePeer = packet.gameId == activeGameId && when (currentState.role) {
                        NearbyRole.HOST -> endpointAuth.playerForEndpoint(endpointId) != null
                        NearbyRole.GUEST -> currentState.hostEndpointId != null && endpointId == currentState.hostEndpointId
                        else -> false
                    }
                    if (!isAllowedVoicePeer) {
                        Log.w(TAG, "Dropped unauthenticated/misdirected VOICE_SIGNAL")
                        return
                    }
                    packet.voiceSignal?.let { sig ->
                        handleIncomingVoiceSignal(endpointId, sig)
                    }
                    return
                }
                val filteredPacket = filterAuthenticatedIncomingPacket(
                    role = currentState.role,
                    hostEndpointId = currentState.hostEndpointId,
                    endpointId = endpointId,
                    authenticatedPlayerId = endpointAuth.playerForEndpoint(endpointId),
                    packet = packet,
                    activeGameId = activeGameId,
                )
                if (filteredPacket == null) {
                    Log.w(TAG, "Dropped unauthorized/misdirected nearby packet type=${packet.type}")
                    return
                }
                _incomingPackets.tryEmit(endpointId to filteredPacket)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse nearby packet")
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) = Unit
    }

    private fun guestHostTokenKey(
        gameId: String,
        hostPlayerId: String?,
        sessionNonce: String? = null,
    ): String? {
        val host = hostPlayerId?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val nonce = sessionNonce?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return "$gameId|$host|$nonce"
    }

    private fun authenticatedHostEndpoints(excludingEndpointId: String? = null): List<String> {
        val authed = endpointAuth.authenticatedEndpoints()
        return _state.value.connectedEndpoints.keys.filter { ep ->
            ep in authed && ep != excludingEndpointId
        }
    }

    fun authenticatedEndpointIds(): Set<String> = endpointAuth.authenticatedEndpoints()

    fun isEndpointAuthenticated(endpointId: String): Boolean =
        endpointAuth.playerForEndpoint(endpointId) != null

    fun lockMatchSeats(allowedHumanPlayerIds: Set<String>, botPlayerIds: Set<String>) {
        endpointAuth.lockMatchSeats(allowedHumanPlayerIds, botPlayerIds)
    }

    fun clearMatchSeatLock() {
        endpointAuth.clearMatchSeatLock()
    }

    /**
     * Authoritatively associates [playerId] with [newEndpointId] on the host, cleanly disconnects
     * any stale earlier endpoint held by the same player, and delivers the seat's session token
     * to [newEndpointId] so legitimate reconnects stay authenticated.
     *
     * Returns `false` if [playerId] is already token-locked to another device and [presentedToken]
     * does not match (blocking name/avatar seat-hijack attempts).
     */
    fun replacePlayerEndpoint(
        playerId: String,
        newEndpointId: String,
        presentedToken: String? = null,
    ): Boolean {
        val rebound = endpointAuth.rebindAuthoritativeSeat(playerId, newEndpointId, presentedToken)
            ?: return false
        rebound.replacedEndpointId?.let { previousEndpoint ->
            val updatedEndpoints = _state.value.connectedEndpoints - previousEndpoint
            _state.value = _state.value.copy(connectedEndpoints = updatedEndpoints)
            runCatching { client.disconnectFromEndpoint(previousEndpoint) }
        }
        if (_state.value.role == NearbyRole.HOST) {
            sendPacket(
                newEndpointId,
                NearbyWirePacket(
                    type = "SESSION_TOKEN",
                    gameId = activeGameId,
                    assignedPlayerId = rebound.playerId,
                    sessionToken = rebound.sessionToken,
                ),
            )
        }
        return true
    }

    fun authenticatedPlayerIdForEndpoint(endpointId: String): String? =
        endpointAuth.playerForEndpoint(endpointId)

    fun disconnectEndpoint(endpointId: String) {
        pendingHostChallenges.remove(endpointId)
        endpointChannelBindings.remove(endpointId)
        val removedPid = endpointAuth.removeEndpoint(endpointId)
        _state.value = _state.value.copy(
            connectedEndpoints = _state.value.connectedEndpoints - endpointId,
        )
        runCatching { client.disconnectFromEndpoint(endpointId) }
        if (removedPid != null) {
            _disconnectedPlayerIds.tryEmit(removedPid)
        }
        _disconnectedEndpoints.tryEmit(endpointId)
    }

    private fun handleIncomingBinaryPingPong(fromEndpointId: String, rawBytes: ByteArray) {
        val pkt = WalkieTalkieCodec.deserializePingPong(rawBytes) ?: return
        val isHost = _state.value.role == NearbyRole.HOST
        if (isHost) {
            // Never allow binary ping/pong payloads to mutate endpoint<->playerId bindings;
            // verify sender against the authenticated HELLO binding.
            if (endpointAuth.verifyEndpointSender(fromEndpointId, pkt.fromPlayerId) == null) return
        } else {
            val hostEp = _state.value.hostEndpointId
            if (hostEp == null || fromEndpointId != hostEp) return
        }

        val targetId = pkt.toPlayerId
        val forUs = targetId.isNullOrBlank() || targetId == localPlayerId

        // Relay immediately if Host and addressed to another guest (zero re-serialization)
        if (isHost && !targetId.isNullOrBlank() && targetId != localPlayerId) {
            val targetEndpoint = endpointAuth.endpointForPlayer(targetId)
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
        if (_state.value.role == NearbyRole.HOST) {
            // Strictly enforce authenticated sender identity; never rebind from voice frames
            if (endpointAuth.verifyEndpointSender(fromEndpointId, frame.senderPlayerId) == null) return
            if (frame.isPrivate) {
                val targetId = frame.targetPlayerId
                if (targetId == localPlayerId) {
                    _incomingVoiceFrames.tryEmit(frame)
                } else if (!targetId.isNullOrBlank()) {
                    val targetEndpoint = endpointAuth.endpointForPlayer(targetId)
                    if (targetEndpoint != null && targetEndpoint != fromEndpointId) {
                        voiceSendChannel.trySend {
                            client.sendPayload(targetEndpoint, Payload.fromBytes(rawBytes))
                        }
                    }
                }
            } else {
                // Relay to other HELLO-authenticated guests immediately via async voice queue, then deliver locally
                val others = authenticatedHostEndpoints(excludingEndpointId = fromEndpointId)
                if (others.isNotEmpty()) {
                    voiceSendChannel.trySend {
                        client.sendPayload(others, Payload.fromBytes(rawBytes))
                    }
                }
                _incomingVoiceFrames.tryEmit(frame)
            }
        } else {
            val hostEp = _state.value.hostEndpointId
            if (hostEp == null || fromEndpointId != hostEp) return
            if (!frame.isPrivate || frame.targetPlayerId == localPlayerId) {
                _incomingVoiceFrames.tryEmit(frame)
            }
        }
    }

    private fun handleIncomingVoiceSignal(fromEndpointId: String, signal: VoiceSignalPacket) {
        if (_state.value.role == NearbyRole.HOST) {
            // Strictly enforce authenticated sender identity; never rebind from voice signals
            if (endpointAuth.verifyEndpointSender(fromEndpointId, signal.fromPlayerId) == null) return
            val targetId = signal.toPlayerId
            when {
                targetId.isNullOrBlank() -> {
                    _incomingVoiceSignals.tryEmit(signal)
                    val others = authenticatedHostEndpoints(excludingEndpointId = fromEndpointId)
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
                    val targetEndpoint = endpointAuth.endpointForPlayer(targetId)
                    if (targetEndpoint != null && targetEndpoint != fromEndpointId) {
                        sendPacket(
                            targetEndpoint,
                            NearbyWirePacket(type = "VOICE_SIGNAL", gameId = activeGameId, voiceSignal = signal),
                        )
                    }
                }
            }
        } else {
            val hostEp = _state.value.hostEndpointId
            if (hostEp == null || fromEndpointId != hostEp) return
            if (signal.toPlayerId.isNullOrBlank() || signal.toPlayerId == localPlayerId) {
                _incomingVoiceSignals.tryEmit(signal)
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            val friendlyName = NearbyTableBeacon.extractDisplayName(info.endpointName)
            pendingEndpointNames[endpointId] = friendlyName
            endpointChannelBindings[endpointId] = encodeChannelBinding(info)
            val currentCount = _state.value.connectedEndpoints.size
            val maxGuests = (GameCatalog.gameById(activeGameId)?.maxPlayers ?: 5) - 1
            // While a match is live, allow bounded provisional reconnect slots so returning players
            // whose old endpoint hasn't timed out yet can present their token in HELLO, without
            // permitting unbounded provisional connection floods.
            val effectiveMax = if (hostInMatch) (maxGuests * 2 + 2).coerceAtLeast(4) else maxGuests
            if (_state.value.role == NearbyRole.HOST && currentCount >= effectiveMax) {
                endpointChannelBindings.remove(endpointId)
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
            val nonceForEndpoint = pendingSessionNonces.remove(endpointId)
            val targetWasInMatch = pendingInMatchFlags.remove(endpointId) ?: false
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    val updated = _state.value.connectedEndpoints + (endpointId to endpointName)
                    val isGuest = _state.value.role == NearbyRole.GUEST
                    val pinnedNonce = connectedHostSessionNonce
                    val wasReconnecting = _state.value.reconnecting
                    if (isGuest) {
                        autoReconnectRequested = false
                        autoReconnectTargetSessionNonce = null
                        if (!wasReconnecting || pinnedNonce.isNullOrBlank()) {
                            connectedHostSessionNonce = nonceForEndpoint ?: connectedHostSessionNonce
                        }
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
                        val resolvedHostId = hostIdForEndpoint ?: _state.value.connectedHostPlayerId
                        // SEC-01: Never send a cached bearer token in plaintext on HELLO. When
                        // reconnecting to a pinned match nonce with a cached token, wait for the
                        // host's one-time HELLO_CHALLENGE and answer with a SHA-256 proof bound
                        // to that challenge so a spoofed beacon cannot phish or replay the token.
                        val canUseCachedToken = targetWasInMatch &&
                            !pinnedNonce.isNullOrBlank() &&
                            (nonceForEndpoint == null || nonceForEndpoint == pinnedNonce)
                        val cachedToken = if (canUseCachedToken) {
                            guestHostTokenKey(
                                activeGameId,
                                resolvedHostId,
                                pinnedNonce,
                            )?.let { guestSessionTokensByHost[it] }
                        } else {
                            null
                        }
                        if (cachedToken != null) {
                            pendingGuestChallengeToken = cachedToken
                            val buffered = pendingIncomingChallenge
                            if (buffered != null && buffered.first == endpointId) {
                                pendingIncomingChallenge = null
                                sendGuestChallengeHello(endpointId, cachedToken, buffered.second)
                            } else {
                                scheduleGuestChallengeRequestRetries(endpointId)
                            }
                        } else {
                            pendingGuestChallengeToken = null
                            pendingIncomingChallenge = null
                            guestChallengeRetryJob?.cancel()
                            sendPacket(
                                endpointId,
                                NearbyWirePacket(
                                    type = "HELLO",
                                    gameId = activeGameId,
                                    senderName = localPlayerName,
                                    senderPlayerId = localPlayerId,
                                    senderAvatarId = localAvatarId,
                                    senderOnlineUid = null,
                                    sessionToken = null,
                                )
                            )
                        }
                    } else {
                        val challenge = NearbyEndpointAuthRegistry.generateSecureSessionToken()
                        pendingHostChallenges[endpointId] = challenge
                        sendPacket(
                            endpointId,
                            NearbyWirePacket(
                                type = "HELLO_CHALLENGE",
                                gameId = activeGameId,
                                authChallenge = challenge,
                            ),
                        )
                        if (hostInMatch && updated.size >= expectedMatchGuestCount && _state.value.advertising) {
                            // All match guests are connected again — pause advertising to eliminate Wi-Fi/BT ping spikes
                            client.stopAdvertising()
                            _state.value = _state.value.copy(advertising = false)
                        }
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
            pendingHostChallenges.remove(endpointId)
            endpointChannelBindings.remove(endpointId)
            if (lostHost) {
                pendingGuestChallengeToken = null
                pendingIncomingChallenge = null
                guestChallengeRetryJob?.cancel()
            }
            val disconnectInfo = endpointAuth.onEndpointDisconnected(endpointId)
            val removedPid = disconnectInfo.playerId
            val wasStaleReplacedEndpoint = disconnectInfo.wasStaleReplacedEndpoint

            _state.value = _state.value.copy(
                connectedEndpoints = updated,
                hostEndpointId = if (lostHost) null else _state.value.hostEndpointId,
                reconnecting = false,
                statusMessage = if (lostHost) "Disconnected from host table." else "$name disconnected.",
                errorMessage = if (lostHost) "Connection to Host was lost. Tap Reconnect to resume." else null,
            )

            // If a guest dropped mid-match, resume in-match advertising with retry/settle so 1-tap reconnect finds us
            if (_state.value.role == NearbyRole.HOST && hostInMatch && !wasStaleReplacedEndpoint && !_state.value.advertising) {
                val token = ++radioOperationToken
                launchHostBeaconAdvertising(token = token, attempt = 0, initialDelayMs = RADIO_SETTLE_DELAY_MS)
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
                Log.d(TAG, "Ignoring non-GuildHall/stale/self endpoint (service=${info.serviceId})")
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

            // If Guest is actively trying one-tap in-match reconnect, auto-connect ONLY to the
            // exact pinned host identity + session nonce (and active in-match beacon) so a spoofed
            // beacon cannot phish or hijack reconnects.
            val targetHost = autoReconnectTargetHostId
            val targetNonce = autoReconnectTargetSessionNonce
            val shouldAutoConnect = _state.value.role == NearbyRole.GUEST &&
                autoReconnectRequested &&
                _state.value.hostEndpointId == null &&
                parsed.inMatch &&
                !targetHost.isNullOrBlank() &&
                parsed.hostPlayerId == targetHost &&
                (targetNonce.isNullOrBlank() || parsed.sessionNonce == targetNonce)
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
        onlineUid: String? = null,
    ) {
        if (!NearbyRadioHelper.hasAllRequiredPermissions(appContext)) {
            _state.value = _state.value.copy(
                advertising = false,
                errorMessage = "Nearby Bluetooth & Wi-Fi permissions are required to host a local table.",
            )
            return
        }
        val snapshot = NearbyRadioHelper.captureRadioSnapshot(appContext)
        if (snapshot.bluetoothEnabled == false && snapshot.wifiEnabled == false) {
            _state.value = _state.value.copy(
                advertising = false,
                errorMessage = NearbyRadioHelper.diagnoseRadioError(
                    isHosting = true,
                    statusCode = ConnectionsStatusCodes.STATUS_RADIO_ERROR,
                    fallbackMessage = null,
                    snapshot = snapshot,
                ),
            )
            return
        }

        val needsSettleDelay = hasLiveRadioToReset()
        resetSessionStateInternal(resetGmsRadios = needsSettleDelay)
        val token = ++radioOperationToken
        hadActiveNearbyRadio = true

        localPlayerName = hostDisplayName.ifBlank { "Host" }
        localPlayerId = playerId
        endpointAuth.reset(hostPlayerId = playerId)
        localAvatarId = avatarId
        activeGameId = gameId
        hostSessionNonce = NearbyEndpointAuthRegistry.generateSecureSessionToken().take(12)
        hostInMatch = false
        _state.value = NearbyConnectionUiState(
            role = NearbyRole.HOST,
            activeGameId = gameId,
            advertising = true,
            statusMessage = "Broadcasting \"$localPlayerName\" over Bluetooth & Wi-Fi...",
        )
        // If Bluetooth is off while Wi-Fi is on, start directly with NON_DISRUPTIVE to avoid BT radio errors
        val initialAttempt = if (snapshot.bluetoothEnabled == false && snapshot.wifiEnabled == true) 1 else 0
        launchHostBeaconAdvertising(
            token = token,
            attempt = initialAttempt,
            initialDelayMs = if (needsSettleDelay) RADIO_SETTLE_DELAY_MS else 0L,
        )
    }

    /**
     * Updates the advertised beacon phase (Lobby vs In-Match Reconnect) without dropping
     * any currently connected guests.
     *
     * While a match is live and all guests are connected, pauses BLE/Wi-Fi advertising to
     * eliminate periodic radio channel-hopping ping spikes. Advertising auto-resumes the
     * instant any guest disconnects so 1-tap reconnect stays seamless.
     */
    private fun encodeChannelBinding(info: ConnectionInfo): String {
        val raw = runCatching { info.rawAuthenticationToken }.getOrNull()
        if (raw != null && raw.isNotEmpty()) {
            val hex = "0123456789abcdef".toCharArray()
            val chars = CharArray(raw.size * 2)
            for (i in raw.indices) {
                val v = raw[i].toInt() and 0xFF
                chars[i * 2] = hex[v ushr 4]
                chars[i * 2 + 1] = hex[v and 0x0F]
            }
            return String(chars)
        }
        return runCatching { info.authenticationDigits }.getOrNull().orEmpty().trim()
    }

    private fun sendGuestChallengeHello(endpointId: String, cachedToken: String, challenge: String) {
        pendingGuestChallengeToken = null
        pendingIncomingChallenge = null
        guestChallengeRetryJob?.cancel()
        val channelBinding = endpointChannelBindings[endpointId].orEmpty()
        val proof = NearbyEndpointAuthRegistry.computeTokenProof(
            sessionToken = cachedToken,
            challenge = challenge,
            gameId = activeGameId,
            playerId = localPlayerId,
            channelBinding = channelBinding,
        )
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "HELLO",
                gameId = activeGameId,
                senderName = localPlayerName,
                senderPlayerId = localPlayerId,
                senderAvatarId = localAvatarId,
                senderOnlineUid = null,
                sessionToken = null,
                tokenProof = proof,
            ),
        )
    }

    private fun scheduleGuestChallengeRequestRetries(endpointId: String) {
        guestChallengeRetryJob?.cancel()
        guestChallengeRetryJob = ioScope.launch {
            repeat(2) {
                delay(650L)
                if (pendingGuestChallengeToken == null) return@launch
                if (_state.value.role != NearbyRole.GUEST || _state.value.hostEndpointId != endpointId) return@launch
                sendPacket(
                    endpointId,
                    NearbyWirePacket(
                        type = "HELLO_CHALLENGE_REQ",
                        gameId = activeGameId,
                    ),
                )
            }
        }
    }

    fun updateHostMatchStatus(inMatch: Boolean, resumeLobbyAdvertising: Boolean = false) {
        if (_state.value.role != NearbyRole.HOST) return
        hostInMatch = inMatch
        if (inMatch) {
            expectedMatchGuestCount = maxOf(expectedMatchGuestCount, _state.value.connectedEndpoints.size)
            radioLifecycleJob?.cancel()
            runCatching { client.stopAdvertising() }
            _state.value = _state.value.copy(advertising = false)
            if (_state.value.connectedEndpoints.size < expectedMatchGuestCount) {
                val token = ++radioOperationToken
                launchHostBeaconAdvertising(token = token, attempt = 0, initialDelayMs = RADIO_SETTLE_DELAY_MS)
            }
        } else {
            expectedMatchGuestCount = 0
            endpointAuth.clearMatchSeatLock()
            radioLifecycleJob?.cancel()
            runCatching { client.stopAdvertising() }
            _state.value = _state.value.copy(advertising = false)
            if (resumeLobbyAdvertising) {
                hostSessionNonce = NearbyEndpointAuthRegistry.generateSecureSessionToken().take(12)
                val token = ++radioOperationToken
                launchHostBeaconAdvertising(token = token, attempt = 0, initialDelayMs = RADIO_SETTLE_DELAY_MS)
            }
        }
    }

    /**
     * Explicit rematch entry point: rotates the host beacon nonce and resumes lobby discovery
     * after a GAME_OVER teardown when the host returns to the lobby for a new table.
     */
    fun resumeLobbyAdvertisingForRematch() {
        updateHostMatchStatus(inMatch = false, resumeLobbyAdvertising = true)
    }

    private fun buildAdvertisingOptionsForAttempt(attempt: Int): AdvertisingOptions = when (attempt) {
        0 -> AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .setLowPower(false)
            .setConnectionType(ConnectionType.BALANCED)
            .build()
        1 -> AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .setConnectionType(ConnectionType.NON_DISRUPTIVE)
            .build()
        else -> AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .build()
    }

    private fun launchHostBeaconAdvertising(
        token: Long,
        attempt: Int,
        initialDelayMs: Long,
    ) {
        radioLifecycleJob?.cancel()
        radioLifecycleJob = ioScope.launch {
            if (initialDelayMs > 0L) {
                delay(initialDelayMs)
            }
            if (token != radioOperationToken || _state.value.role != NearbyRole.HOST) return@launch
            val options = buildAdvertisingOptionsForAttempt(attempt)
            val beacon = NearbyTableBeacon.encode(
                gameId = activeGameId,
                hostPlayerId = localPlayerId,
                sessionNonce = hostSessionNonce,
                inMatch = hostInMatch,
                displayName = localPlayerName,
            )
            client.startAdvertising(beacon, serviceIdFor(activeGameId), connectionLifecycleCallback, options)
                .addOnSuccessListener {
                    if (token != radioOperationToken) return@addOnSuccessListener
                    hadActiveNearbyRadio = true
                    _state.value = _state.value.copy(
                        advertising = true,
                        statusMessage = "Broadcasting \"$localPlayerName\" over Bluetooth & Wi-Fi...",
                        errorMessage = null,
                    )
                }
                .addOnFailureListener { e ->
                    if (token != radioOperationToken) return@addOnFailureListener
                    val statusCode = (e as? ApiException)?.statusCode
                    Log.w(TAG, "Host advertising attempt ${attempt + 1} failed (status=$statusCode): ${e.message}")
                    if (NearbyRadioHelper.isRetryableRadioError(statusCode) && attempt < MAX_RADIO_RETRY_ATTEMPT) {
                        runCatching { client.stopAdvertising() }
                        runCatching { client.stopDiscovery() }
                        if (_state.value.connectedEndpoints.isEmpty()) {
                            runCatching { client.stopAllEndpoints() }
                        }
                        val nextAttempt = attempt + 1
                        val backoffMs = if (nextAttempt == 1) RADIO_RETRY_BACKOFF_1_MS else RADIO_RETRY_BACKOFF_2_MS
                        _state.value = _state.value.copy(
                            advertising = true,
                            statusMessage = "Resetting local radio (attempt ${nextAttempt + 1}/${MAX_RADIO_RETRY_ATTEMPT + 1})...",
                            errorMessage = null,
                        )
                        launchHostBeaconAdvertising(
                            token = token,
                            attempt = nextAttempt,
                            initialDelayMs = backoffMs,
                        )
                    } else {
                        val snapshot = NearbyRadioHelper.captureRadioSnapshot(appContext)
                        _state.value = _state.value.copy(
                            advertising = false,
                            errorMessage = NearbyRadioHelper.diagnoseRadioError(
                                isHosting = true,
                                statusCode = statusCode,
                                fallbackMessage = e.localizedMessage,
                                snapshot = snapshot,
                            ),
                        )
                    }
                }
        }
    }

    fun startScanning(
        guestDisplayName: String,
        playerId: String,
        avatarId: Int = 0,
        gameId: String = GameCatalog.CHINATOWN_ID,
        onlineUid: String? = null,
    ) {
        if (!NearbyRadioHelper.hasAllRequiredPermissions(appContext)) {
            _state.value = _state.value.copy(
                discovering = false,
                errorMessage = "Nearby Bluetooth & Wi-Fi permissions are required to scan for local tables.",
            )
            return
        }
        val snapshot = NearbyRadioHelper.captureRadioSnapshot(appContext)
        if (snapshot.bluetoothEnabled == false && snapshot.wifiEnabled == false) {
            _state.value = _state.value.copy(
                discovering = false,
                errorMessage = NearbyRadioHelper.diagnoseRadioError(
                    isHosting = false,
                    statusCode = ConnectionsStatusCodes.STATUS_RADIO_ERROR,
                    fallbackMessage = null,
                    snapshot = snapshot,
                ),
            )
            return
        }

        val needsSettleDelay = hasLiveRadioToReset()
        resetSessionStateInternal(resetGmsRadios = needsSettleDelay)
        val token = ++radioOperationToken
        hadActiveNearbyRadio = true

        localPlayerName = guestDisplayName.ifBlank { "Player" }
        localPlayerId = playerId
        localAvatarId = avatarId
        activeGameId = gameId
        autoReconnectTargetHostId = null
        autoReconnectTargetSessionNonce = null
        autoReconnectRequested = false
        _state.value = NearbyConnectionUiState(
            role = NearbyRole.GUEST,
            activeGameId = gameId,
            discovering = true,
            statusMessage = "Scanning nearby Bluetooth & Wi-Fi tables...",
        )
        launchGuestDiscovery(
            token = token,
            gameId = gameId,
            attempt = if (snapshot.bluetoothEnabled == false && snapshot.wifiEnabled == true) 1 else 0,
            initialDelayMs = if (needsSettleDelay) RADIO_SETTLE_DELAY_MS else 0L,
            isQuickReconnect = false,
            knownHostName = null,
        )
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
        onlineUid: String? = null,
    ) {
        val knownHostId = _state.value.connectedHostPlayerId
        val knownHostName = _state.value.connectedHostName
        val needsSettleDelay = hasLiveRadioToReset()
        radioLifecycleJob?.cancel()
        if (needsSettleDelay) {
            runCatching { client.stopAdvertising() }
            runCatching { client.stopDiscovery() }
            runCatching { client.stopAllEndpoints() }
        }
        val token = ++radioOperationToken
        hadActiveNearbyRadio = true

        pendingEndpointNames.clear()
        pendingHostIds.clear()
        pendingSessionNonces.clear()
        pendingInMatchFlags.clear()
        localPlayerName = guestDisplayName.ifBlank { "Player" }
        localPlayerId = playerId
        localAvatarId = avatarId
        activeGameId = gameId
        autoReconnectTargetHostId = knownHostId
        autoReconnectTargetSessionNonce = connectedHostSessionNonce
        autoReconnectRequested = true

        _state.value = _state.value.copy(
            role = NearbyRole.GUEST,
            activeGameId = gameId,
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
        launchGuestDiscovery(
            token = token,
            gameId = gameId,
            attempt = 1,
            initialDelayMs = if (needsSettleDelay) RADIO_SETTLE_DELAY_MS else 0L,
            isQuickReconnect = true,
            knownHostName = knownHostName,
        )
    }

    private fun launchGuestDiscovery(
        token: Long,
        gameId: String,
        attempt: Int,
        initialDelayMs: Long,
        isQuickReconnect: Boolean,
        knownHostName: String?,
    ) {
        radioLifecycleJob?.cancel()
        radioLifecycleJob = ioScope.launch {
            if (initialDelayMs > 0L) {
                delay(initialDelayMs)
            }
            if (token != radioOperationToken || _state.value.role != NearbyRole.GUEST) return@launch
            val options = if (attempt == 0) {
                DiscoveryOptions.Builder()
                    .setStrategy(Strategy.P2P_STAR)
                    .setLowPower(false)
                    .build()
            } else {
                DiscoveryOptions.Builder()
                    .setStrategy(Strategy.P2P_STAR)
                    .build()
            }
            client.startDiscovery(serviceIdFor(gameId), discoveryCallback, options)
                .addOnSuccessListener {
                    if (token != radioOperationToken) return@addOnSuccessListener
                    hadActiveNearbyRadio = true
                    _state.value = _state.value.copy(
                        discovering = true,
                        statusMessage = if (isQuickReconnect && !knownHostName.isNullOrBlank()) {
                            "Reconnecting to $knownHostName's table..."
                        } else {
                            "Scanning nearby Bluetooth & Wi-Fi tables..."
                        },
                        errorMessage = null,
                    )
                }
                .addOnFailureListener { e ->
                    if (token != radioOperationToken) return@addOnFailureListener
                    val statusCode = (e as? ApiException)?.statusCode
                    Log.w(TAG, "Guest discovery attempt ${attempt + 1} failed (status=$statusCode): ${e.message}")
                    if (NearbyRadioHelper.isRetryableRadioError(statusCode) && attempt < MAX_RADIO_RETRY_ATTEMPT) {
                        runCatching { client.stopAdvertising() }
                        runCatching { client.stopDiscovery() }
                        runCatching { client.stopAllEndpoints() }
                        val nextAttempt = attempt + 1
                        val backoffMs = if (nextAttempt == 1) RADIO_RETRY_BACKOFF_1_MS else RADIO_RETRY_BACKOFF_2_MS
                        _state.value = _state.value.copy(
                            discovering = true,
                            statusMessage = "Resetting local radio (attempt ${nextAttempt + 1}/${MAX_RADIO_RETRY_ATTEMPT + 1})...",
                            errorMessage = null,
                        )
                        launchGuestDiscovery(
                            token = token,
                            gameId = gameId,
                            attempt = nextAttempt,
                            initialDelayMs = backoffMs,
                            isQuickReconnect = isQuickReconnect,
                            knownHostName = knownHostName,
                        )
                    } else {
                        autoReconnectRequested = false
                        val snapshot = NearbyRadioHelper.captureRadioSnapshot(appContext)
                        _state.value = _state.value.copy(
                            discovering = false,
                            reconnecting = false,
                            errorMessage = NearbyRadioHelper.diagnoseRadioError(
                                isHosting = false,
                                statusCode = statusCode,
                                fallbackMessage = e.localizedMessage,
                                snapshot = snapshot,
                            ),
                        )
                    }
                }
        }
    }

    private fun hasLiveRadioToReset(): Boolean {
        val cur = _state.value
        return hadActiveNearbyRadio ||
            cur.role != NearbyRole.IDLE ||
            cur.advertising ||
            cur.discovering ||
            cur.connectedEndpoints.isNotEmpty()
    }

    private fun resetSessionStateInternal(resetGmsRadios: Boolean) {
        radioLifecycleJob?.cancel()
        radioLifecycleJob = null
        if (resetGmsRadios) {
            runCatching { client.stopAdvertising() }
            runCatching { client.stopDiscovery() }
            runCatching { client.stopAllEndpoints() }
        }
        pendingEndpointNames.clear()
        pendingHostIds.clear()
        pendingSessionNonces.clear()
        pendingInMatchFlags.clear()
        pendingHostChallenges.clear()
        endpointChannelBindings.clear()
        pendingGuestChallengeToken = null
        pendingIncomingChallenge = null
        guestChallengeRetryJob?.cancel()
        guestChallengeRetryJob = null
        endpointAuth.reset()
        hostInMatch = false
        expectedMatchGuestCount = 0
        hostSessionNonce = ""
        connectedHostSessionNonce = null
        autoReconnectTargetHostId = null
        autoReconnectTargetSessionNonce = null
        autoReconnectRequested = false
    }

    fun connectToTable(endpointId: String, tableName: String, hostPlayerId: String? = null) {
        val discovered = _state.value.discoveredTables.firstOrNull { it.endpointId == endpointId }
        val resolvedHostId = hostPlayerId ?: discovered?.hostPlayerId
        if (!resolvedHostId.isNullOrBlank()) {
            pendingHostIds[endpointId] = resolvedHostId
        }
        val resolvedNonce = discovered?.sessionNonce
        if (!resolvedNonce.isNullOrBlank()) {
            pendingSessionNonces[endpointId] = resolvedNonce
        }
        pendingInMatchFlags[endpointId] = discovered?.inMatch == true
        _state.value = _state.value.copy(
            statusMessage = "Requesting seat at $tableName...",
            errorMessage = null,
        )
        client.requestConnection(localPlayerName, endpointId, connectionLifecycleCallback)
            .addOnFailureListener { e ->
                pendingHostIds.remove(endpointId)
                pendingSessionNonces.remove(endpointId)
                pendingInMatchFlags.remove(endpointId)
                _state.value = _state.value.copy(
                    reconnecting = false,
                    errorMessage = "Failed to connect to $tableName: ${e.localizedMessage}",
                )
            }
    }

    fun broadcastRoster(
        roster: List<LobbySeat>,
        voiceChatEnabled: Boolean = true,
        prepEnabled: Boolean? = null,
        riskOptionsJson: String? = null,
    ) {
        val endpoints = authenticatedHostEndpoints()
        if (endpoints.isEmpty()) return
        val sanitizedRoster = roster.map { it.copy(onlineUid = null) }
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(
                type = "ROSTER_SYNC",
                gameId = activeGameId,
                roster = sanitizedRoster,
                voiceChatEnabled = voiceChatEnabled,
                prepEnabled = prepEnabled,
                riskOptionsJson = riskOptionsJson,
            ),
        )
    }

    fun broadcastPreparationState(
        gameId: String,
        prepStateJson: String?,
        voiceChatEnabled: Boolean? = null,
    ) {
        if (gameId != activeGameId) return
        val endpoints = authenticatedHostEndpoints()
        if (endpoints.isEmpty()) return
        val sanitizedJson = com.example.core.preparation.GamePreparationCodec.sanitizeStateJsonForNearby(prepStateJson)
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(
                type = "PREP_SYNC",
                gameId = gameId,
                prepStateJson = sanitizedJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendPreparationStateToEndpoint(
        endpointId: String,
        gameId: String,
        prepStateJson: String,
        voiceChatEnabled: Boolean? = null,
    ) {
        if (gameId != activeGameId || !isAuthenticatedHostRecipient(endpointId)) return
        val sanitizedJson = com.example.core.preparation.GamePreparationCodec.sanitizeStateJsonForNearby(prepStateJson)
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "PREP_SYNC",
                gameId = gameId,
                prepStateJson = sanitizedJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendPreparationActionToHost(gameId: String, prepActionJson: String) {
        val hostId = _state.value.hostEndpointId ?: return
        sendPacket(
            hostId,
            NearbyWirePacket(
                type = "PREP_ACTION",
                gameId = gameId,
                senderPlayerId = localPlayerId,
                prepActionJson = prepActionJson,
            ),
        )
    }

    fun broadcastGameState(gameState: GameState, voiceChatEnabled: Boolean? = null) {
        val endpoints = authenticatedHostEndpoints()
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

    fun revokeSeatAndDisconnect(playerId: String) {
        val endpointId = endpointAuth.revokePlayerToken(playerId)
        if (endpointId != null) {
            disconnectEndpoint(endpointId)
        }
    }

    private fun isAuthenticatedHostRecipient(endpointId: String): Boolean =
        _state.value.role == NearbyRole.HOST && endpointAuth.playerForEndpoint(endpointId) != null

    fun sendGameStateToEndpoint(endpointId: String, gameState: GameState, voiceChatEnabled: Boolean? = null) {
        if (!isAuthenticatedHostRecipient(endpointId)) return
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
        val endpoints = authenticatedHostEndpoints()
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
        if (!isAuthenticatedHostRecipient(endpointId)) return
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

    fun broadcastMarsState(marsStateJson: String, voiceChatEnabled: Boolean? = null) {
        val endpoints = authenticatedHostEndpoints()
        if (endpoints.isEmpty()) return
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = GameCatalog.MARS_ID,
                marsStateJson = marsStateJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendMarsStateToEndpoint(endpointId: String, marsStateJson: String, voiceChatEnabled: Boolean? = null) {
        if (!isAuthenticatedHostRecipient(endpointId)) return
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = GameCatalog.MARS_ID,
                marsStateJson = marsStateJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendMarsActionToHost(marsActionJson: String) {
        val hostId = _state.value.hostEndpointId ?: return
        sendPacket(
            hostId,
            NearbyWirePacket(type = "PLAYER_ACTION", gameId = GameCatalog.MARS_ID, marsActionJson = marsActionJson),
        )
    }

    fun broadcastDowState(dowStateJson: String, voiceChatEnabled: Boolean? = null) {
        val endpoints = authenticatedHostEndpoints()
        if (endpoints.isEmpty()) return
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                dowStateJson = dowStateJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendDowStateToEndpoint(endpointId: String, dowStateJson: String, voiceChatEnabled: Boolean? = null) {
        if (!isAuthenticatedHostRecipient(endpointId)) return
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                dowStateJson = dowStateJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendDowActionToHost(dowActionJson: String) {
        val hostId = _state.value.hostEndpointId ?: return
        sendPacket(
            hostId,
            NearbyWirePacket(type = "PLAYER_ACTION", gameId = GameCatalog.DEAD_OF_WINTER_ID, dowActionJson = dowActionJson),
        )
    }

    fun broadcastGameStateJson(gameId: String, stateJson: String, voiceChatEnabled: Boolean? = null) {
        val endpoints = authenticatedHostEndpoints()
        if (endpoints.isEmpty()) return
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = gameId,
                stateJson = stateJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendGameStateJsonToEndpoint(
        endpointId: String,
        gameId: String,
        stateJson: String,
        voiceChatEnabled: Boolean? = null,
    ) {
        if (!isAuthenticatedHostRecipient(endpointId)) return
        sendPacket(
            endpointId,
            NearbyWirePacket(
                type = "STATE_SYNC",
                gameId = gameId,
                stateJson = stateJson,
                voiceChatEnabled = voiceChatEnabled,
            ),
        )
    }

    fun sendGameActionJsonToHost(gameId: String, actionJson: String) {
        val hostId = _state.value.hostEndpointId ?: return
        sendPacket(
            hostId,
            NearbyWirePacket(
                type = "PLAYER_ACTION",
                gameId = gameId,
                actionJson = actionJson,
            ),
        )
    }

    fun sendVoiceFrame(frame: WalkieVoiceFrame) {
        val raw = WalkieTalkieCodec.serializeFrame(frame)
        val current = _state.value
        when (current.role) {
            NearbyRole.HOST -> {
                if (frame.isPrivate) {
                    val targetId = frame.targetPlayerId ?: return
                    val endpoint = endpointAuth.endpointForPlayer(targetId) ?: return
                    voiceSendChannel.trySend {
                        client.sendPayload(endpoint, Payload.fromBytes(raw))
                    }
                } else {
                    val endpoints = authenticatedHostEndpoints()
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
                        val endpoints = authenticatedHostEndpoints()
                        if (endpoints.isNotEmpty()) {
                            ioScope.launch { runCatching { client.sendPayload(endpoints, Payload.fromBytes(raw)) } }
                        }
                    } else {
                        val endpoint = endpointAuth.endpointForPlayer(targetId) ?: return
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
                    val endpoints = authenticatedHostEndpoints()
                    if (endpoints.isNotEmpty()) sendPacketToMany(endpoints, packet)
                } else {
                    val endpoint = endpointAuth.endpointForPlayer(targetId) ?: return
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
        ++radioOperationToken
        val shouldReset = hasLiveRadioToReset()
        resetSessionStateInternal(resetGmsRadios = shouldReset)
        guestSessionTokensByHost.clear()
        hadActiveNearbyRadio = false
        _state.value = NearbyConnectionUiState()
    }
}
