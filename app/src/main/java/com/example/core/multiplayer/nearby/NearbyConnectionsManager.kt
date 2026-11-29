package com.example.core.multiplayer.nearby

import android.content.Context
import android.util.Log
import com.example.core.registry.GameCatalog
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.model.PlayerAction
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets

@JsonClass(generateAdapter = true)
data class NearbyWirePacket(
    val type: String, // "ROSTER_SYNC", "STATE_SYNC", "PLAYER_ACTION", "HELLO"
    val gameId: String = GameCatalog.CHINATOWN_ID,
    val senderName: String? = null,
    val senderPlayerId: String? = null,
    val senderAvatarId: Int? = null,
    val roster: List<LobbySeat>? = null,
    val gameState: GameState? = null,
    val action: PlayerAction? = null,
    val riskStateJson: String? = null,
    val riskActionJson: String? = null,
)

data class DiscoveredTable(
    val endpointId: String,
    val tableName: String,
    val gameId: String = GameCatalog.CHINATOWN_ID,
)

enum class NearbyRole { IDLE, HOST, GUEST }

data class NearbyConnectionUiState(
    val role: NearbyRole = NearbyRole.IDLE,
    val advertising: Boolean = false,
    val discovering: Boolean = false,
    val discoveredTables: List<DiscoveredTable> = emptyList(),
    val connectedEndpoints: Map<String, String> = emptyMap(), // endpointId -> name
    val hostEndpointId: String? = null,
    val statusMessage: String = "Ready to host or scan nearby Bluetooth / Wi-Fi tables.",
    val errorMessage: String? = null,
)

/**
 * Local Bluetooth + Wi-Fi Direct / LAN transport powered by Google Play Services Nearby Connections (P2P_STAR).
 * Host advertises a table; up to 4 guests discover and connect without internet or manual IP entry.
 */
class NearbyConnectionsManager(context: Context) {

    companion object {
        private const val TAG = "NearbyGuildHall"
        private const val SERVICE_ID_PREFIX = "com.aistudio.guildhall.nearby."
    }

    private fun serviceIdFor(gameId: String): String = "$SERVICE_ID_PREFIX$gameId"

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

    private val pendingEndpointNames = mutableMapOf<String, String>()
    private var localPlayerName: String = "Player"
    private var localPlayerId: String = ""
    private var localAvatarId: Int = 0
    private var activeGameId: String = GameCatalog.CHINATOWN_ID

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type != Payload.Type.BYTES) return
            val bytes = payload.asBytes() ?: return
            try {
                val json = String(bytes, StandardCharsets.UTF_8)
                val packet = packetAdapter.fromJson(json) ?: return
                _incomingPackets.tryEmit(endpointId to packet)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse nearby packet: ${e.message}")
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) = Unit
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            pendingEndpointNames[endpointId] = info.endpointName
            val currentCount = _state.value.connectedEndpoints.size
            val maxGuests = (GameCatalog.gameById(activeGameId)?.maxPlayers ?: 5) - 1
            if (_state.value.role == NearbyRole.HOST && currentCount >= maxGuests) {
                client.rejectConnection(endpointId)
                return
            }
            client.acceptConnection(endpointId, payloadCallback)
            _state.value = _state.value.copy(
                statusMessage = "Connecting with ${info.endpointName} (${info.authenticationDigits})...",
                errorMessage = null,
            )
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            val endpointName = pendingEndpointNames.remove(endpointId) ?: "Nearby Player"
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    val updated = _state.value.connectedEndpoints + (endpointId to endpointName)
                    val isGuest = _state.value.role == NearbyRole.GUEST
                    _state.value = _state.value.copy(
                        connectedEndpoints = updated,
                        hostEndpointId = if (isGuest) endpointId else _state.value.hostEndpointId,
                        discovering = if (isGuest) false else _state.value.discovering,
                        statusMessage = if (isGuest) {
                            "Connected to $endpointName's table!"
                        } else {
                            val maxP = GameCatalog.gameById(activeGameId)?.maxPlayers ?: 5
                            "$endpointName joined the table (${updated.size + 1}/$maxP)."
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
                    }
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    _state.value = _state.value.copy(
                        errorMessage = "Connection to $endpointName was rejected (table may be full)."
                    )
                }
                else -> {
                    _state.value = _state.value.copy(
                        errorMessage = "Connection to $endpointName failed. Try again."
                    )
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            val name = _state.value.connectedEndpoints[endpointId] ?: "Player"
            val updated = _state.value.connectedEndpoints - endpointId
            val lostHost = _state.value.hostEndpointId == endpointId
            _state.value = _state.value.copy(
                connectedEndpoints = updated,
                hostEndpointId = if (lostHost) null else _state.value.hostEndpointId,
                statusMessage = if (lostHost) "Disconnected from host table." else "$name disconnected (Smart Bot replacing).",
                errorMessage = if (lostHost) "Connection to Host was lost. Reconnect to resume." else null,
            )
            _disconnectedEndpoints.tryEmit(endpointId)
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val existing = _state.value.discoveredTables.filterNot { it.endpointId == endpointId }
            _state.value = _state.value.copy(
                discoveredTables = existing + DiscoveredTable(endpointId, info.endpointName, activeGameId),
                statusMessage = "Found nearby table: ${info.endpointName}",
            )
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
        val options = AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .build()
        _state.value = NearbyConnectionUiState(
            role = NearbyRole.HOST,
            advertising = true,
            statusMessage = "Broadcasting \"$localPlayerName\" over Bluetooth & Wi-Fi...",
        )
        client.startAdvertising(localPlayerName, serviceIdFor(gameId), connectionLifecycleCallback, options)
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
        val options = DiscoveryOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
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

    fun connectToTable(endpointId: String, tableName: String) {
        _state.value = _state.value.copy(
            statusMessage = "Requesting seat at $tableName...",
            errorMessage = null,
        )
        client.requestConnection(localPlayerName, endpointId, connectionLifecycleCallback)
            .addOnFailureListener { e ->
                _state.value = _state.value.copy(
                    errorMessage = "Failed to connect to $tableName: ${e.localizedMessage}"
                )
            }
    }

    fun broadcastRoster(roster: List<LobbySeat>) {
        val endpoints = _state.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        sendPacketToMany(endpoints, NearbyWirePacket(type = "ROSTER_SYNC", gameId = activeGameId, roster = roster))
    }

    fun broadcastGameState(gameState: GameState) {
        val endpoints = _state.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        sendPacketToMany(endpoints, NearbyWirePacket(type = "STATE_SYNC", gameId = GameCatalog.CHINATOWN_ID, gameState = gameState))
    }

    fun sendActionToHost(action: PlayerAction) {
        val hostId = _state.value.hostEndpointId ?: return
        sendPacket(hostId, NearbyWirePacket(type = "PLAYER_ACTION", gameId = GameCatalog.CHINATOWN_ID, action = action))
    }

    fun broadcastRiskState(riskStateJson: String) {
        val endpoints = _state.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        sendPacketToMany(
            endpoints,
            NearbyWirePacket(type = "STATE_SYNC", gameId = GameCatalog.RISK_ID, riskStateJson = riskStateJson),
        )
    }

    fun sendRiskActionToHost(riskActionJson: String) {
        val hostId = _state.value.hostEndpointId ?: return
        sendPacket(
            hostId,
            NearbyWirePacket(type = "PLAYER_ACTION", gameId = GameCatalog.RISK_ID, riskActionJson = riskActionJson),
        )
    }

    private fun sendPacket(endpointId: String, packet: NearbyWirePacket) {
        val bytes = packetAdapter.toJson(packet).toByteArray(StandardCharsets.UTF_8)
        client.sendPayload(endpointId, Payload.fromBytes(bytes))
    }

    private fun sendPacketToMany(endpoints: List<String>, packet: NearbyWirePacket) {
        val bytes = packetAdapter.toJson(packet).toByteArray(StandardCharsets.UTF_8)
        client.sendPayload(endpoints, Payload.fromBytes(bytes))
    }

    fun stopAll() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        pendingEndpointNames.clear()
        _state.value = NearbyConnectionUiState()
    }
}
