package com.example.core.voice

import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildSoundManager
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Transport abstraction so [WalkieTalkieController] can run seamlessly over
 * [NearbyConnectionsManager] in production and over in-memory transports in JVM unit tests.
 */
interface WalkieTransport {
    fun sendVoiceFrame(frame: WalkieVoiceFrame)
    fun sendVoiceSignal(signal: VoiceSignalPacket)
}

/**
 * Shared, game-agnostic Walkie-Talkie Push-to-Talk & 1-to-1 Call Coordinator.
 *
 * Manages:
 * - Default multi-speaker ALL channel
 * - 1-to-1 private call initiation, ringing, answer, decline, cancel, busy, 20s timeout, and hang-up
 * - Per-peer muting and master Deafen toggle
 * - Active speaker badge expiration
 * - Procedural walkie-talkie radio cues (squelch click, roger beep, brass call chime)
 */
class WalkieTalkieController(
    private val audioEngine: WalkieTalkieAudioEngine? = WalkieTalkieAudioEngine(),
    private val soundManager: GuildSoundManager? = null,
    private val telemetryProvider: (() -> WalkieDeviceTelemetry)? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default,
) {
    companion object {
        const val CALL_RING_TIMEOUT_MS = 20_000L
        const val PING_INTERVAL_MS = 3_000L
        const val SIGNAL_STALE_MS = 9_500L
        const val SIGNAL_STALE_ONLINE_MS = 16_000L
        private const val SPEAKER_BADGE_TIMEOUT_MS = 450L
        private const val RING_CHIME_INTERVAL_MS = 2_200L
        private const val NOTICE_DURATION_MS = 3_200L
        private const val MIC_LEVEL_UI_MIN_INTERVAL_MS = 65L
        private const val MIC_LEVEL_UI_MIN_DELTA = 0.06f
    }

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private val _uiState = MutableStateFlow(WalkieUiState())
    val uiState: StateFlow<WalkieUiState> = _uiState.asStateFlow()

    private var activeManager: NearbyConnectionsManager? = null
    private var activeOnlineTransport: FirestoreWalkieTransport? = null
    private var transport: WalkieTransport? = null
    private var localAvatarId: Int = 0
    private var probeRoundRobinIndex: Int = 0

    // Tracks last-heard timestamps off StateFlow so 50 Hz audio frames don't trigger UI recompositions
    private val speakerLastHeardMs = ConcurrentHashMap<String, Long>()
    @Volatile
    private var lastMicLevelUiEmitMs: Long = 0L
    @Volatile
    private var lastMicLevelUiValue: Float = 0f

    private var managerJobs: MutableList<Job> = mutableListOf()
    private var speakerSweepJob: Job? = null
    private var pingProbeJob: Job? = null
    private var ringTimerJob: Job? = null
    private var ringChimeJob: Job? = null
    private var noticeJob: Job? = null
    private var isDuckingMusic: Boolean = false
    private var resumeHandsFreeAfterBackground: Boolean = false

    private fun updateVoiceDucking(isTransmitting: Boolean = _uiState.value.isTransmitting, hasSpeakers: Boolean = _uiState.value.activeSpeakers.isNotEmpty()) {
        val shouldDuck = isTransmitting || hasSpeakers
        if (shouldDuck != isDuckingMusic) {
            isDuckingMusic = shouldDuck
            soundManager?.setVoiceDucking(shouldDuck)
        }
    }

    /**
     * Attaches the walkie-talkie to the currently active Nearby game session (Chinatown, Risk, etc.).
     * Safe to call repeatedly whenever the roster updates — reuses the live audio session seamlessly
     * when transitioning from a Nearby Lobby into an active Match!
     */
    fun syncNearbySession(
        manager: NearbyConnectionsManager?,
        localPlayerId: String,
        localDisplayName: String,
        localAvatarId: Int,
        peers: List<WalkiePeer>,
    ) {
        if (manager == null || localPlayerId.isBlank() || peers.isEmpty()) {
            detachSession()
            return
        }

        this.localAvatarId = localAvatarId

        val managerChanged = activeManager !== manager || activeOnlineTransport != null
        if (managerChanged) {
            stopTransmit(playRogerBeep = false, force = true)
            stopRingTimers()
            activeOnlineTransport?.close()
            activeOnlineTransport = null
            cancelManagerCollectors()
            activeManager = manager
            transport = object : WalkieTransport {
                override fun sendVoiceFrame(frame: WalkieVoiceFrame) = manager.sendVoiceFrame(frame)
                override fun sendVoiceSignal(signal: VoiceSignalPacket) = manager.sendVoiceSignal(signal)
            }
            startManagerCollectors(manager)
            audioEngine?.setOnlineMode(false)
            audioEngine?.ensurePlaybackStarted()
            ensureSpeakerSweepRunning()
            ensurePingProbeRunning()
        }

        val remotePeers = peers.filter { it.playerId != localPlayerId }
        if (remotePeers.isEmpty()) {
            detachSession()
            return
        }

        // If our 1-to-1 partner disappeared from the roster, gracefully return to ALL mode
        val currentMode = _uiState.value.channelMode
        val validPeerIds = remotePeers.map { it.playerId }.toSet()
        val partnerMissing = when (currentMode) {
            is WalkieChannelMode.PrivateCall -> currentMode.partnerPeerId !in validPeerIds
            is WalkieChannelMode.OutgoingRing -> currentMode.targetPeerId !in validPeerIds
            is WalkieChannelMode.IncomingRing -> currentMode.callerPeerId !in validPeerIds
            WalkieChannelMode.All -> false
        }

        _uiState.update { state ->
            state.copy(
                isSessionActive = true,
                transportMode = WalkieTransportMode.LOCAL_NEARBY,
                localPlayerId = localPlayerId,
                localDisplayName = localDisplayName.ifBlank { "Player" },
                peers = remotePeers,
                mutedPeerIds = state.mutedPeerIds.intersect(validPeerIds),
                activeSpeakers = state.activeSpeakers.filter { it.playerId in validPeerIds },
                channelMode = if (partnerMissing || state.isDirectFriendCall) WalkieChannelMode.All else state.channelMode,
                isDirectFriendCall = false,
                directCallId = null,
                directCallStartedAtMs = null,
                connectionHealth = if (managerChanged) WalkieConnectionHealth() else state.connectionHealth,
            )
        }
        if (partnerMissing) {
            stopRingTimers()
            stopTransmit(playRogerBeep = false, force = true)
            postNotice(
                en = "Partner left — returned to All channel.",
                fa = "طرف مقابل خارج شد — بازگشت به کانال همگانی.",
            )
        }
        refreshAdaptiveBitrate()
    }

    /**
     * Attaches the exact same Walkie-Talkie PTT & 1-to-1 private call engine to a Live Online Room
     * via [FirestoreWalkieTransport]. Blocked peers are filtered both from the peer list and incoming audio.
     */
    fun syncOnlineSession(
        context: android.content.Context,
        roomCode: String?,
        localPlayerId: String,
        localDisplayName: String,
        localAvatarId: Int,
        peers: List<WalkiePeer>,
        blockedUidsProvider: () -> Set<String>,
    ) {
        val cleanCode = roomCode?.trim()?.uppercase().orEmpty()
        val blocked = blockedUidsProvider()
        val remotePeers = peers.filter { it.playerId != localPlayerId && it.playerId !in blocked }
        if (cleanCode.isBlank() || localPlayerId.isBlank() || remotePeers.isEmpty()) {
            detachSession()
            return
        }

        this.localAvatarId = localAvatarId

        val expectedKey = "onlineRooms/$cleanCode"
        val roomChanged = activeOnlineTransport?.transportKey != expectedKey || activeManager != null
        var newOnlineTransport: FirestoreWalkieTransport? = null
        if (roomChanged) {
            stopTransmit(playRogerBeep = false, force = true)
            cancelManagerCollectors()
            activeManager = null
            activeOnlineTransport?.close()
            val onlineTransport = FirestoreWalkieTransport(
                context = context,
                roomCode = cleanCode,
                localUid = localPlayerId,
                blockedUidsProvider = blockedUidsProvider,
                onIncomingFrame = ::handleIncomingFrame,
                onIncomingSignal = ::handleIncomingSignal,
            )
            activeOnlineTransport = onlineTransport
            transport = onlineTransport
            newOnlineTransport = onlineTransport
        }

        val currentMode = _uiState.value.channelMode
        val validPeerIds = remotePeers.map { it.playerId }.toSet()
        val partnerMissing = when (currentMode) {
            is WalkieChannelMode.PrivateCall -> currentMode.partnerPeerId !in validPeerIds
            is WalkieChannelMode.OutgoingRing -> currentMode.targetPeerId !in validPeerIds
            is WalkieChannelMode.IncomingRing -> currentMode.callerPeerId !in validPeerIds
            WalkieChannelMode.All -> false
        }

        _uiState.update { state ->
            state.copy(
                isSessionActive = true,
                transportMode = WalkieTransportMode.ONLINE_SERVER,
                localPlayerId = localPlayerId,
                localDisplayName = localDisplayName.ifBlank { "Player" },
                peers = remotePeers,
                mutedPeerIds = state.mutedPeerIds.intersect(validPeerIds),
                activeSpeakers = state.activeSpeakers.filter { it.playerId in validPeerIds },
                channelMode = if (partnerMissing || state.isDirectFriendCall) WalkieChannelMode.All else state.channelMode,
                isDirectFriendCall = false,
                directCallId = null,
                directCallStartedAtMs = null,
                connectionHealth = if (roomChanged) WalkieConnectionHealth() else state.connectionHealth,
            )
        }
        if (newOnlineTransport != null) {
            audioEngine?.setOnlineMode(true)
            audioEngine?.ensurePlaybackStarted()
            newOnlineTransport.startListening()
            ensureSpeakerSweepRunning()
            ensurePingProbeRunning()
        }
        if (partnerMissing) {
            stopRingTimers()
            stopTransmit(playRogerBeep = false, force = true)
            postNotice(
                en = "Partner left — returned to All channel.",
                fa = "طرف مقابل خارج شد — بازگشت به کانال همگانی.",
            )
        }
        refreshAdaptiveBitrate()
    }

    /**
     * Attaches the voice engine to a live 1-to-1 Direct Online Friend Call (`/directCalls/{callId}/voicePackets`).
     * Supports both Push-to-Talk and automatic Hands-Free Live Mic mode.
     */
    fun syncDirectCallSession(
        context: android.content.Context,
        callId: String?,
        localPlayerId: String,
        localDisplayName: String,
        localAvatarId: Int,
        partnerPeer: WalkiePeer?,
        blockedUidsProvider: () -> Set<String>,
    ) {
        val cleanCallId = callId?.trim().orEmpty()
        if (cleanCallId.isBlank() || localPlayerId.isBlank() || partnerPeer == null) {
            detachSession()
            return
        }

        this.localAvatarId = localAvatarId
        val expectedKey = "directCalls/$cleanCallId"
        val callChanged = activeOnlineTransport?.transportKey != expectedKey || activeManager != null
        var newDirectTransport: FirestoreWalkieTransport? = null
        if (callChanged) {
            stopTransmit(playRogerBeep = false, force = true)
            stopRingTimers()
            cancelManagerCollectors()
            activeManager = null
            activeOnlineTransport?.close()
            val directTransport = FirestoreWalkieTransport.forDirectCall(
                context = context,
                callId = cleanCallId,
                localUid = localPlayerId,
                blockedUidsProvider = blockedUidsProvider,
                onIncomingFrame = ::handleIncomingFrame,
                onIncomingSignal = ::handleIncomingSignal,
            )
            activeOnlineTransport = directTransport
            transport = directTransport
            newDirectTransport = directTransport
        }

        val now = clockMs()
        _uiState.update { state ->
            state.copy(
                isSessionActive = true,
                transportMode = WalkieTransportMode.ONLINE_SERVER,
                localPlayerId = localPlayerId,
                localDisplayName = localDisplayName.ifBlank { "Player" },
                peers = listOf(partnerPeer),
                channelMode = WalkieChannelMode.PrivateCall(
                    partnerPeerId = partnerPeer.playerId,
                    partnerName = partnerPeer.displayName,
                    partnerAvatarId = partnerPeer.avatarId,
                ),
                isDirectFriendCall = true,
                directCallId = cleanCallId,
                directCallStartedAtMs = if (callChanged || state.directCallId != cleanCallId) now else state.directCallStartedAtMs ?: now,
                isDeafened = if (callChanged) false else state.isDeafened,
                mutedPeerIds = state.mutedPeerIds - partnerPeer.playerId,
                isHandsFreeMicOn = if (callChanged) false else state.isHandsFreeMicOn,
                connectionHealth = if (callChanged) WalkieConnectionHealth() else state.connectionHealth,
            )
        }
        if (newDirectTransport != null) {
            audioEngine?.setOnlineMode(true)
            audioEngine?.setDeafened(false)
            audioEngine?.ensurePlaybackStarted()
            newDirectTransport.startListening()
            ensureSpeakerSweepRunning()
            ensurePingProbeRunning()
            if (_uiState.value.radioSfxEnabled) {
                soundManager?.play(BoardSfx.WALKIE_KEY_ON, volumeScale = 0.85f)
            }
        }
        refreshAdaptiveBitrate()
    }

    /**
     * Returns the connected local Nearby peer matching [onlineUid], if and only if the controller
     * is currently attached to a Local Nearby P2P connection (never a server session).
     */
    fun findLocalPeerForOnlineUid(onlineUid: String?): WalkiePeer? {
        val clean = onlineUid?.trim().orEmpty()
        if (clean.isEmpty()) return null
        val state = _uiState.value
        if (!state.isSessionActive || state.transportMode != WalkieTransportMode.LOCAL_NEARBY) return null
        return state.peers.firstOrNull { it.onlineUid == clean }
    }

    /** Direct test hook for pure JVM unit testing without NearbyConnectionsManager. */
    internal fun attachCustomTransportForTest(
        customTransport: WalkieTransport,
        localPlayerId: String,
        localDisplayName: String,
        peers: List<WalkiePeer>,
    ) {
        transport = customTransport
        _uiState.update {
            it.copy(
                isSessionActive = true,
                localPlayerId = localPlayerId,
                localDisplayName = localDisplayName,
                peers = peers.filter { p -> p.playerId != localPlayerId },
            )
        }
        refreshAdaptiveBitrate()
    }

    /** Direct test hook for pure JVM unit testing of Direct Online Friend Calls. */
    internal fun attachDirectCallForTest(
        customTransport: WalkieTransport,
        callId: String,
        localPlayerId: String,
        localDisplayName: String,
        partnerPeer: WalkiePeer,
    ) {
        transport = customTransport
        _uiState.update {
            it.copy(
                isSessionActive = true,
                transportMode = WalkieTransportMode.ONLINE_SERVER,
                localPlayerId = localPlayerId,
                localDisplayName = localDisplayName,
                peers = listOf(partnerPeer),
                channelMode = WalkieChannelMode.PrivateCall(
                    partnerPeerId = partnerPeer.playerId,
                    partnerName = partnerPeer.displayName,
                    partnerAvatarId = partnerPeer.avatarId,
                ),
                isDirectFriendCall = true,
                directCallId = callId,
                directCallStartedAtMs = clockMs(),
            )
        }
        refreshAdaptiveBitrate()
    }

    /**
     * Re-evaluates optimal voice bitrate profile based on real device battery/power-save state,
     * local Wi-Fi bandwidth, measured RTT latency, and table peer count, pushing the tier directly
     * to [WalkieTalkieAudioEngine] without interrupting active capture.
     */
    fun refreshAdaptiveBitrate() {
        val state = _uiState.value
        val telemetry = runCatching { telemetryProvider?.invoke() }.getOrNull() ?: WalkieDeviceTelemetry()
        val isOnline = activeOnlineTransport != null
        val next = WalkieBitrateSelector.select(
            telemetry = telemetry,
            health = state.connectionHealth,
            peerCount = state.peers.size,
            currentProfile = state.adaptiveBitrate.profile,
            isOnline = isOnline,
        )
        audioEngine?.setBitrateProfile(next.profile)
        if (next != state.adaptiveBitrate) {
            _uiState.update { it.copy(adaptiveBitrate = next) }
        }
    }

    fun detachSession() {
        resumeHandsFreeAfterBackground = false
        stopTransmit(playRogerBeep = false, force = true)
        stopRingTimers()
        cancelManagerCollectors()
        speakerSweepJob?.cancel()
        speakerSweepJob = null
        pingProbeJob?.cancel()
        pingProbeJob = null
        speakerLastHeardMs.clear()
        activeManager = null
        activeOnlineTransport?.close()
        activeOnlineTransport = null
        transport = null
        audioEngine?.setOnlineMode(false)
        audioEngine?.stopPlayback()
        updateVoiceDucking(isTransmitting = false, hasSpeakers = false)
        _uiState.update {
            WalkieUiState(
                radioSfxEnabled = it.radioSfxEnabled,
                voiceVolume = it.voiceVolume,
                micBoost = it.micBoost,
                noiseCancelEnabled = it.noiseCancelEnabled,
            )
        }
    }

    // ==================== PUSH-TO-TALK TRANSMIT ====================

    fun startTransmit() {
        val state = _uiState.value
        if (!state.isSessionActive || state.isTransmitting) return
        // Do not transmit while an incoming ring is awaiting Answer/Decline
        if (state.channelMode is WalkieChannelMode.IncomingRing) return

        val (isPrivate, targetId) = when (val mode = state.channelMode) {
            is WalkieChannelMode.PrivateCall -> true to mode.partnerPeerId
            else -> false to null
        }

        // Ensure audio capture begins with the latest battery & network adaptive bitrate tier
        refreshAdaptiveBitrate()

        if (state.radioSfxEnabled) {
            soundManager?.play(BoardSfx.WALKIE_KEY_ON, volumeScale = 0.85f)
        }
        lastMicLevelUiEmitMs = 0L
        lastMicLevelUiValue = 0.12f
        _uiState.update { it.copy(isTransmitting = true, micLevel = 0.12f) }
        updateVoiceDucking(isTransmitting = true, hasSpeakers = state.activeSpeakers.isNotEmpty())

        audioEngine?.startCapture(
            senderPlayerId = state.localPlayerId,
            isPrivate = isPrivate,
            targetPlayerId = targetId,
            onMicLevel = { level ->
                val now = clockMs()
                val elapsed = now - lastMicLevelUiEmitMs
                val delta = abs(level - lastMicLevelUiValue)
                if (level == 0f || elapsed >= MIC_LEVEL_UI_MIN_INTERVAL_MS || delta >= MIC_LEVEL_UI_MIN_DELTA) {
                    lastMicLevelUiEmitMs = now
                    lastMicLevelUiValue = level
                    _uiState.update { cur ->
                        if (cur.isTransmitting) cur.copy(micLevel = level) else cur
                    }
                }
            },
            onFrameReady = { frame ->
                transport?.sendVoiceFrame(frame)
            },
            onError = { msg ->
                _uiState.update { it.copy(isTransmitting = false, isHandsFreeMicOn = false, micLevel = 0f) }
                updateVoiceDucking()
                postNotice(en = msg, fa = "دسترسی به میکروفون برای واکی‌تاکی لازم است.")
            },
        )
    }

    fun stopTransmit(playRogerBeep: Boolean = true, force: Boolean = false) {
        val state = _uiState.value
        if (!force && state.isHandsFreeMicOn) return
        if (!state.isTransmitting) {
            if (force && state.isHandsFreeMicOn) {
                _uiState.update { it.copy(isHandsFreeMicOn = false) }
            }
            return
        }
        audioEngine?.stopCapture()

        val targetId = (state.channelMode as? WalkieChannelMode.PrivateCall)?.partnerPeerId
        transport?.sendVoiceSignal(
            VoiceSignalPacket(
                signalType = VoiceSignalType.TALK_STOP.name,
                fromPlayerId = state.localPlayerId,
                fromName = state.localDisplayName,
                fromAvatarId = localAvatarId,
                toPlayerId = targetId,
            ),
        )
        if (playRogerBeep && state.radioSfxEnabled) {
            soundManager?.play(BoardSfx.WALKIE_ROGER_BEEP, volumeScale = 0.80f)
        }
        _uiState.update {
            it.copy(
                isTransmitting = false,
                isHandsFreeMicOn = if (force) false else it.isHandsFreeMicOn,
                micLevel = 0f,
            )
        }
        updateVoiceDucking()
    }

    /**
     * Toggles continuous Hands-Free Live Mic mode (primarily used during Direct Online Friend Calls
     * alongside Push-to-Talk). Uses the existing IMA-ADPCM + DTX silence suppression pipeline.
     */
    fun toggleHandsFreeMic() {
        setHandsFreeMic(!_uiState.value.isHandsFreeMicOn)
    }

    fun setHandsFreeMic(enabled: Boolean) {
        resumeHandsFreeAfterBackground = false
        val state = _uiState.value
        if (!state.isSessionActive) return
        if (state.channelMode is WalkieChannelMode.IncomingRing) return
        if (enabled) {
            _uiState.update { it.copy(isHandsFreeMicOn = true) }
            if (!state.isTransmitting) {
                startTransmit()
            }
        } else {
            _uiState.update { it.copy(isHandsFreeMicOn = false) }
            stopTransmit(playRogerBeep = false, force = true)
        }
    }

    /**
     * Releases hardware microphone on Activity pause without permanently erasing the user's
     * Hands-Free Live Mic state during a 1-to-1 direct friend call (e.g., permission prompt).
     */
    fun pauseForLifecycleBackground() {
        val state = _uiState.value
        resumeHandsFreeAfterBackground =
            state.isSessionActive && state.isDirectFriendCall && state.isHandsFreeMicOn
        stopTransmit(playRogerBeep = false, force = true)
    }

    /**
     * Restores Hands-Free Live Mic when returning to foreground if it was active prior to pause
     * and microphone permission is granted.
     */
    fun resumeFromLifecycleForeground(hasMicPermission: Boolean) {
        val shouldResume = resumeHandsFreeAfterBackground
        resumeHandsFreeAfterBackground = false
        val state = _uiState.value
        if (shouldResume && hasMicPermission && state.isSessionActive && state.isDirectFriendCall) {
            setHandsFreeMic(true)
        }
    }

    // ==================== 1-TO-1 PRIVATE CALL SIGNALING ====================

    fun requestPrivateCall(targetPeerId: String) {
        val state = _uiState.value
        if (!state.isSessionActive) return
        val peer = state.peers.firstOrNull { it.playerId == targetPeerId } ?: return

        // If already in a private call with someone else, end that first
        if (state.channelMode is WalkieChannelMode.PrivateCall) {
            if (state.channelMode.partnerPeerId == targetPeerId) {
                setMenuOpen(false)
                return
            }
            hangUpPrivateCall(silent = true)
        } else if (state.channelMode is WalkieChannelMode.OutgoingRing) {
            cancelOutgoingRing(silent = true)
        } else if (state.channelMode is WalkieChannelMode.IncomingRing) {
            declineIncomingCall()
        }

        stopTransmit(playRogerBeep = false)
        val now = clockMs()
        _uiState.update {
            it.copy(
                channelMode = WalkieChannelMode.OutgoingRing(
                    targetPeerId = peer.playerId,
                    targetName = peer.displayName,
                    targetAvatarId = peer.avatarId,
                    startedAtMs = now,
                ),
                isMenuOpen = false,
            )
        }
        transport?.sendVoiceSignal(
            VoiceSignalPacket(
                signalType = VoiceSignalType.CALL_REQUEST.name,
                fromPlayerId = state.localPlayerId,
                fromName = state.localDisplayName,
                fromAvatarId = localAvatarId,
                toPlayerId = peer.playerId,
            ),
        )
        startOutgoingTimeout(peer.playerId, peer.displayName)
    }

    fun cancelOutgoingRing(silent: Boolean = false) {
        val state = _uiState.value
        val ring = state.channelMode as? WalkieChannelMode.OutgoingRing ?: return
        stopRingTimers()
        transport?.sendVoiceSignal(
            VoiceSignalPacket(
                signalType = VoiceSignalType.CALL_CANCEL.name,
                fromPlayerId = state.localPlayerId,
                fromName = state.localDisplayName,
                fromAvatarId = localAvatarId,
                toPlayerId = ring.targetPeerId,
            ),
        )
        _uiState.update { it.copy(channelMode = WalkieChannelMode.All) }
        if (!silent) {
            postNotice(
                en = "Call cancelled — All channel active.",
                fa = "تماس لغو شد — کانال همگانی فعال است.",
            )
        }
    }

    fun answerIncomingCall() {
        val state = _uiState.value
        val ring = state.channelMode as? WalkieChannelMode.IncomingRing ?: return
        stopRingTimers()
        stopTransmit(playRogerBeep = false)
        // Automatically unmute partner if previously muted so user can hear them immediately
        val updatedMutes = state.mutedPeerIds - ring.callerPeerId
        _uiState.update {
            it.copy(
                channelMode = WalkieChannelMode.PrivateCall(
                    partnerPeerId = ring.callerPeerId,
                    partnerName = ring.callerName,
                    partnerAvatarId = ring.callerAvatarId,
                ),
                mutedPeerIds = updatedMutes,
                isDeafened = false,
                isMenuOpen = false,
            )
        }
        audioEngine?.setDeafened(false)
        if (state.radioSfxEnabled) {
            soundManager?.play(BoardSfx.WALKIE_KEY_ON, volumeScale = 0.90f)
        }
        transport?.sendVoiceSignal(
            VoiceSignalPacket(
                signalType = VoiceSignalType.CALL_ACCEPT.name,
                fromPlayerId = state.localPlayerId,
                fromName = state.localDisplayName,
                fromAvatarId = localAvatarId,
                toPlayerId = ring.callerPeerId,
            ),
        )
        postNotice(
            en = "Private 1-to-1 channel open with ${ring.callerName}.",
            fa = "کانال خصوصی یک‌به‌یک با ${ring.callerName} برقرار شد.",
        )
    }

    fun declineIncomingCall() {
        val state = _uiState.value
        val ring = state.channelMode as? WalkieChannelMode.IncomingRing ?: return
        stopRingTimers()
        transport?.sendVoiceSignal(
            VoiceSignalPacket(
                signalType = VoiceSignalType.CALL_DECLINE.name,
                fromPlayerId = state.localPlayerId,
                fromName = state.localDisplayName,
                fromAvatarId = localAvatarId,
                toPlayerId = ring.callerPeerId,
            ),
        )
        _uiState.update { it.copy(channelMode = WalkieChannelMode.All) }
    }

    fun hangUpPrivateCall(silent: Boolean = false) {
        val state = _uiState.value
        val call = state.channelMode as? WalkieChannelMode.PrivateCall ?: return
        stopTransmit(playRogerBeep = false, force = true)
        stopRingTimers()
        transport?.sendVoiceSignal(
            VoiceSignalPacket(
                signalType = VoiceSignalType.CALL_END.name,
                fromPlayerId = state.localPlayerId,
                fromName = state.localDisplayName,
                fromAvatarId = localAvatarId,
                toPlayerId = call.partnerPeerId,
            ),
        )
        if (!silent && state.radioSfxEnabled) {
            soundManager?.play(BoardSfx.WALKIE_ROGER_BEEP, volumeScale = 0.80f)
        }
        _uiState.update { it.copy(channelMode = WalkieChannelMode.All, isHandsFreeMicOn = false) }
        if (!silent) {
            postNotice(
                en = "Returned to All channel.",
                fa = "بازگشت به کانال همگانی.",
            )
        }
    }

    // ==================== MUTE / DEAFEN / UI CONTROLS ====================

    fun toggleMutePeer(peerId: String) {
        _uiState.update { state ->
            val next = if (peerId in state.mutedPeerIds) {
                state.mutedPeerIds - peerId
            } else {
                audioEngine?.clearPeerBuffer(peerId)
                speakerLastHeardMs.remove(peerId)
                state.mutedPeerIds + peerId
            }
            state.copy(
                mutedPeerIds = next,
                activeSpeakers = state.activeSpeakers.filterNot { it.playerId in next },
            )
        }
    }

    fun toggleDeafen() {
        _uiState.update { state ->
            val nextDeafen = !state.isDeafened
            audioEngine?.setDeafened(nextDeafen)
            if (nextDeafen) {
                speakerLastHeardMs.clear()
            }
            state.copy(
                isDeafened = nextDeafen,
                activeSpeakers = if (nextDeafen) emptyList() else state.activeSpeakers,
            )
        }
        updateVoiceDucking()
    }

    fun toggleRadioSfx() {
        _uiState.update { it.copy(radioSfxEnabled = !it.radioSfxEnabled) }
    }

    fun setVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(WalkieUiState.MIN_VOICE_VOLUME, WalkieUiState.MAX_VOICE_VOLUME)
        audioEngine?.setVoiceVolume(clamped)
        _uiState.update { it.copy(voiceVolume = clamped) }
    }

    fun setMicBoost(boost: Float) {
        val clamped = boost.coerceIn(WalkieUiState.MIN_MIC_BOOST, WalkieUiState.MAX_MIC_BOOST)
        audioEngine?.setMicBoost(clamped)
        _uiState.update { it.copy(micBoost = clamped) }
    }

    fun setNoiseCancelEnabled(enabled: Boolean) {
        audioEngine?.setNoiseCancelEnabled(enabled)
        _uiState.update { it.copy(noiseCancelEnabled = enabled) }
    }

    fun applyAudioSettings(voiceVolume: Float, micBoost: Float, noiseCancelEnabled: Boolean) {
        val clampedVol = voiceVolume.coerceIn(WalkieUiState.MIN_VOICE_VOLUME, WalkieUiState.MAX_VOICE_VOLUME)
        val clampedBoost = micBoost.coerceIn(WalkieUiState.MIN_MIC_BOOST, WalkieUiState.MAX_MIC_BOOST)
        audioEngine?.setVoiceVolume(clampedVol)
        audioEngine?.setMicBoost(clampedBoost)
        audioEngine?.setNoiseCancelEnabled(noiseCancelEnabled)
        _uiState.update {
            it.copy(
                voiceVolume = clampedVol,
                micBoost = clampedBoost,
                noiseCancelEnabled = noiseCancelEnabled,
            )
        }
    }

    fun setMenuOpen(open: Boolean) {
        _uiState.update { it.copy(isMenuOpen = open) }
    }

    fun clearStatusNotice() {
        noticeJob?.cancel()
        _uiState.update { it.copy(statusNoticeEn = null, statusNoticeFa = null) }
    }

    // ==================== INCOMING AUDIO & SIGNALS ====================

    fun handleIncomingFrame(frame: WalkieVoiceFrame) {
        val state = _uiState.value
        if (!state.isSessionActive || state.isDeafened) return
        if (frame.senderPlayerId == state.localPlayerId) return
        if (frame.senderPlayerId in state.mutedPeerIds) return

        // Enforce strict channel separation:
        // - During a Private 1-to-1 call, play only private frames from our partner
        // - Outside a Private call, drop stray private frames
        when (val mode = state.channelMode) {
            is WalkieChannelMode.PrivateCall -> {
                if (!frame.isPrivate || frame.senderPlayerId != mode.partnerPeerId) return
            }
            else -> {
                if (frame.isPrivate) return
            }
        }

        audioEngine?.enqueueIncomingFrame(frame)

        val now = clockMs()
        speakerLastHeardMs[frame.senderPlayerId] = now

        // Only emit a UI state update when the speaker joins or switches channel scope, avoiding
        // 25-50 Hz Compose recomposition storms during active speech.
        val existingSpeaker = state.activeSpeakers.firstOrNull { it.playerId == frame.senderPlayerId }
        if (existingSpeaker == null || existingSpeaker.isPrivate != frame.isPrivate) {
            val peer = state.peers.firstOrNull { it.playerId == frame.senderPlayerId }
            val displayName = peer?.displayName ?: "Player"
            val avatarId = peer?.avatarId ?: 0
            _uiState.update { cur ->
                val updated = cur.activeSpeakers
                    .filterNot { it.playerId == frame.senderPlayerId } +
                    WalkieActiveSpeaker(
                        playerId = frame.senderPlayerId,
                        displayName = displayName,
                        avatarId = avatarId,
                        isPrivate = frame.isPrivate,
                        lastHeardAtMs = now,
                    )
                cur.copy(activeSpeakers = updated)
            }
            updateVoiceDucking()
        }
    }

    fun handleIncomingSignal(signal: VoiceSignalPacket) {
        val state = _uiState.value
        if (!state.isSessionActive || signal.fromPlayerId == state.localPlayerId) return
        val type = signal.typeEnum() ?: return

        when (type) {
            VoiceSignalType.TALK_STOP -> {
                speakerLastHeardMs.remove(signal.fromPlayerId)
                if (state.activeSpeakers.any { it.playerId == signal.fromPlayerId }) {
                    _uiState.update { cur ->
                        cur.copy(activeSpeakers = cur.activeSpeakers.filterNot { it.playerId == signal.fromPlayerId })
                    }
                    updateVoiceDucking()
                }
            }

            VoiceSignalType.CALL_REQUEST -> {
                if (signal.toPlayerId != state.localPlayerId) return
                // If already in a private call or ringing another peer, reply BUSY
                if (state.channelMode !is WalkieChannelMode.All) {
                    transport?.sendVoiceSignal(
                        VoiceSignalPacket(
                            signalType = VoiceSignalType.CALL_BUSY.name,
                            fromPlayerId = state.localPlayerId,
                            fromName = state.localDisplayName,
                            fromAvatarId = localAvatarId,
                            toPlayerId = signal.fromPlayerId,
                        ),
                    )
                    return
                }
                stopTransmit(playRogerBeep = false)
                val peer = state.peers.firstOrNull { it.playerId == signal.fromPlayerId }
                val callerName = peer?.displayName ?: signal.fromName.ifBlank { "Player" }
                val callerAvatar = peer?.avatarId ?: signal.fromAvatarId
                _uiState.update {
                    it.copy(
                        channelMode = WalkieChannelMode.IncomingRing(
                            callerPeerId = signal.fromPlayerId,
                            callerName = callerName,
                            callerAvatarId = callerAvatar,
                            receivedAtMs = clockMs(),
                        ),
                        isMenuOpen = false,
                    )
                }
                startIncomingRingAlerts(signal.fromPlayerId)
            }

            VoiceSignalType.CALL_ACCEPT -> {
                val outgoing = state.channelMode as? WalkieChannelMode.OutgoingRing ?: return
                if (outgoing.targetPeerId != signal.fromPlayerId) return
                stopRingTimers()
                if (state.radioSfxEnabled) {
                    soundManager?.play(BoardSfx.WALKIE_KEY_ON, volumeScale = 0.90f)
                }
                _uiState.update {
                    it.copy(
                        channelMode = WalkieChannelMode.PrivateCall(
                            partnerPeerId = outgoing.targetPeerId,
                            partnerName = outgoing.targetName,
                            partnerAvatarId = outgoing.targetAvatarId,
                        ),
                        mutedPeerIds = it.mutedPeerIds - outgoing.targetPeerId,
                        isDeafened = false,
                    )
                }
                audioEngine?.setDeafened(false)
                postNotice(
                    en = "${outgoing.targetName} answered! Hold PTT for 1-to-1 talk.",
                    fa = "${outgoing.targetName} پاسخ داد! برای گفت‌وگوی خصوصی دکمه را نگه دارید.",
                )
            }

            VoiceSignalType.CALL_DECLINE -> {
                val outgoing = state.channelMode as? WalkieChannelMode.OutgoingRing ?: return
                if (outgoing.targetPeerId != signal.fromPlayerId) return
                stopRingTimers()
                _uiState.update { it.copy(channelMode = WalkieChannelMode.All) }
                postNotice(
                    en = "${outgoing.targetName} declined — back to All channel.",
                    fa = "${outgoing.targetName} تماس را رد کرد — بازگشت به کانال همگانی.",
                )
            }

            VoiceSignalType.CALL_BUSY -> {
                val outgoing = state.channelMode as? WalkieChannelMode.OutgoingRing ?: return
                if (outgoing.targetPeerId != signal.fromPlayerId) return
                stopRingTimers()
                _uiState.update { it.copy(channelMode = WalkieChannelMode.All) }
                postNotice(
                    en = "${outgoing.targetName} is busy on another private channel.",
                    fa = "${outgoing.targetName} در یک کانال خصوصی دیگر مشغول است.",
                )
            }

            VoiceSignalType.CALL_CANCEL -> {
                val incoming = state.channelMode as? WalkieChannelMode.IncomingRing ?: return
                if (incoming.callerPeerId != signal.fromPlayerId) return
                stopRingTimers()
                _uiState.update { it.copy(channelMode = WalkieChannelMode.All) }
                postNotice(
                    en = "${incoming.callerName} cancelled the call.",
                    fa = "${incoming.callerName} تماس را لغو کرد.",
                )
            }

            VoiceSignalType.CALL_END -> {
                val activeCall = state.channelMode as? WalkieChannelMode.PrivateCall ?: return
                if (activeCall.partnerPeerId != signal.fromPlayerId) return
                stopTransmit(playRogerBeep = false)
                stopRingTimers()
                if (state.radioSfxEnabled) {
                    soundManager?.play(BoardSfx.WALKIE_ROGER_BEEP, volumeScale = 0.80f)
                }
                _uiState.update { it.copy(channelMode = WalkieChannelMode.All) }
                postNotice(
                    en = "${activeCall.partnerName} ended 1-to-1 — back to All channel.",
                    fa = "${activeCall.partnerName} تماس خصوصی را قطع کرد — کانال همگانی فعال شد.",
                )
            }

            VoiceSignalType.PING -> {
                if (signal.toPlayerId != null && signal.toPlayerId != state.localPlayerId) return
                transport?.sendVoiceSignal(
                    VoiceSignalPacket(
                        signalType = VoiceSignalType.PONG.name,
                        fromPlayerId = state.localPlayerId,
                        fromName = state.localDisplayName,
                        fromAvatarId = localAvatarId,
                        toPlayerId = signal.fromPlayerId,
                        timestampMs = signal.timestampMs,
                    ),
                )
            }

            VoiceSignalType.PONG -> {
                if (signal.toPlayerId != state.localPlayerId) return
                val sentAt = signal.timestampMs ?: return
                val now = clockMs()
                val rawRtt = (now - sentAt).coerceIn(1L, 9_999L).toInt()
                val isOnline = state.transportMode == WalkieTransportMode.ONLINE_SERVER
                _uiState.update { cur ->
                    val prev = cur.connectionHealth.latencyMs
                    val smoothed = if (prev == null) {
                        rawRtt
                    } else {
                        (prev * 0.65f + rawRtt * 0.35f).toInt().coerceAtLeast(1)
                    }
                    cur.copy(
                        connectionHealth = WalkieConnectionHealth(
                            quality = WalkieSignalQuality.fromLatencyMs(smoothed, isStale = false, isOnline = isOnline),
                            latencyMs = smoothed,
                            lastMeasuredAtMs = now,
                            isStale = false,
                        ),
                    )
                }
                refreshAdaptiveBitrate()
            }
        }
    }

    fun handlePeerDisconnected(peerId: String) {
        audioEngine?.clearPeerBuffer(peerId)
        speakerLastHeardMs.remove(peerId)
        val state = _uiState.value
        val affected = when (val mode = state.channelMode) {
            is WalkieChannelMode.PrivateCall -> mode.partnerPeerId == peerId
            is WalkieChannelMode.OutgoingRing -> mode.targetPeerId == peerId
            is WalkieChannelMode.IncomingRing -> mode.callerPeerId == peerId
            WalkieChannelMode.All -> false
        }
        if (affected) {
            stopTransmit(playRogerBeep = false)
            stopRingTimers()
            _uiState.update {
                it.copy(
                    channelMode = WalkieChannelMode.All,
                    activeSpeakers = it.activeSpeakers.filterNot { s -> s.playerId == peerId },
                )
            }
            postNotice(
                en = "Partner disconnected — back to All channel.",
                fa = "ارتباط طرف مقابل قطع شد — بازگشت به کانال همگانی.",
            )
        } else {
            _uiState.update {
                it.copy(activeSpeakers = it.activeSpeakers.filterNot { s -> s.playerId == peerId })
            }
        }
    }

    // ==================== INTERNAL COROUTINES ====================

    private fun startManagerCollectors(manager: NearbyConnectionsManager) {
        managerJobs.add(
            scope.launch {
                manager.incomingVoiceFrames.collect { frame ->
                    handleIncomingFrame(frame)
                }
            },
        )
        managerJobs.add(
            scope.launch {
                manager.incomingVoiceSignals.collect { signal ->
                    handleIncomingSignal(signal)
                }
            },
        )
        managerJobs.add(
            scope.launch {
                manager.disconnectedPlayerIds.collect { peerId ->
                    handlePeerDisconnected(peerId)
                }
            },
        )
    }

    private fun cancelManagerCollectors() {
        managerJobs.forEach { it.cancel() }
        managerJobs.clear()
    }

    private fun ensureSpeakerSweepRunning() {
        if (speakerSweepJob?.isActive == true) return
        speakerSweepJob = scope.launch {
            while (isActive) {
                delay(200L)
                val now = clockMs()
                val cur = _uiState.value.activeSpeakers
                if (cur.isNotEmpty() && cur.any {
                        val lastSeen = speakerLastHeardMs[it.playerId] ?: it.lastHeardAtMs
                        now - lastSeen > SPEAKER_BADGE_TIMEOUT_MS
                    }
                ) {
                    _uiState.update { st ->
                        val active = st.activeSpeakers.filter { speaker ->
                            val lastSeen = speakerLastHeardMs[speaker.playerId] ?: speaker.lastHeardAtMs
                            val keep = now - lastSeen <= SPEAKER_BADGE_TIMEOUT_MS
                            if (!keep) speakerLastHeardMs.remove(speaker.playerId)
                            keep
                        }
                        st.copy(activeSpeakers = active)
                    }
                    updateVoiceDucking()
                }
            }
        }
    }

    /**
     * Sends a single real-time PING probe to the active private partner (or next connected peer)
     * and checks whether the existing latency measurement has gone stale.
     */
    fun sendPingProbeNow() {
        val state = _uiState.value
        if (!state.isSessionActive || state.peers.isEmpty()) return
        val now = clockMs()

        // Mark link stale if we haven't heard back from any probe within stale threshold
        val isOnline = state.transportMode == WalkieTransportMode.ONLINE_SERVER
        val staleThresholdMs = if (isOnline) SIGNAL_STALE_ONLINE_MS else SIGNAL_STALE_MS
        val lastMeasured = state.connectionHealth.lastMeasuredAtMs
        if (lastMeasured != null && now - lastMeasured > staleThresholdMs && !state.connectionHealth.isStale) {
            _uiState.update { cur ->
                cur.copy(
                    connectionHealth = cur.connectionHealth.copy(
                        quality = WalkieSignalQuality.fromLatencyMs(
                            cur.connectionHealth.latencyMs,
                            isStale = true,
                            isOnline = isOnline,
                        ),
                        isStale = true,
                    ),
                )
            }
        }
        refreshAdaptiveBitrate()

        val targetId = when (val mode = state.channelMode) {
            is WalkieChannelMode.PrivateCall -> mode.partnerPeerId
            else -> {
                val hostPeer = state.peers.firstOrNull { it.isHost }
                if (hostPeer != null) {
                    hostPeer.playerId
                } else {
                    val idx = probeRoundRobinIndex % state.peers.size
                    probeRoundRobinIndex++
                    state.peers[idx].playerId
                }
            }
        }

        transport?.sendVoiceSignal(
            VoiceSignalPacket(
                signalType = VoiceSignalType.PING.name,
                fromPlayerId = state.localPlayerId,
                fromName = state.localDisplayName,
                fromAvatarId = localAvatarId,
                toPlayerId = targetId,
                timestampMs = now,
            ),
        )
    }

    private fun ensurePingProbeRunning() {
        if (pingProbeJob?.isActive == true) return
        pingProbeJob = scope.launch {
            delay(150L) // Brief settle right after connect before initial RTT measurement
            while (isActive) {
                sendPingProbeNow()
                delay(PING_INTERVAL_MS)
            }
        }
    }

    private fun startOutgoingTimeout(targetPeerId: String, targetName: String) {
        stopRingTimers()
        ringTimerJob = scope.launch {
            delay(CALL_RING_TIMEOUT_MS)
            val current = _uiState.value.channelMode
            if (current is WalkieChannelMode.OutgoingRing && current.targetPeerId == targetPeerId) {
                cancelOutgoingRing(silent = true)
                postNotice(
                    en = "No answer from $targetName — back to All channel.",
                    fa = "$targetName پاسخ نداد — بازگشت به کانال همگانی.",
                )
            }
        }
    }

    private fun startIncomingRingAlerts(callerPeerId: String) {
        stopRingTimers()
        ringChimeJob = scope.launch {
            while (isActive) {
                val st = _uiState.value
                if (st.channelMode !is WalkieChannelMode.IncomingRing) break
                if (st.radioSfxEnabled && !st.isDeafened) {
                    soundManager?.play(BoardSfx.WALKIE_CALL_RING, volumeScale = 0.90f)
                }
                delay(RING_CHIME_INTERVAL_MS)
            }
        }
        ringTimerJob = scope.launch {
            delay(CALL_RING_TIMEOUT_MS)
            val current = _uiState.value.channelMode
            if (current is WalkieChannelMode.IncomingRing && current.callerPeerId == callerPeerId) {
                _uiState.update { it.copy(channelMode = WalkieChannelMode.All) }
                stopRingTimers()
            }
        }
    }

    private fun stopRingTimers() {
        ringTimerJob?.cancel()
        ringTimerJob = null
        ringChimeJob?.cancel()
        ringChimeJob = null
    }

    private fun postNotice(en: String, fa: String) {
        noticeJob?.cancel()
        _uiState.update { it.copy(statusNoticeEn = en, statusNoticeFa = fa) }
        noticeJob = scope.launch {
            delay(NOTICE_DURATION_MS)
            _uiState.update { it.copy(statusNoticeEn = null, statusNoticeFa = null) }
        }
    }

    fun release() {
        detachSession()
        audioEngine?.release()
        scope.cancel()
    }
}
