package com.example.core.voice

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

/**
 * Lightweight control signals relayed over Nearby Connections for 1-to-1 ringing
 * and talk-state synchronization.
 */
enum class VoiceSignalType {
    CALL_REQUEST,
    CALL_ACCEPT,
    CALL_DECLINE,
    CALL_CANCEL,
    CALL_BUSY,
    CALL_END,
    TALK_STOP,
    PING,
    PONG,
}

@Immutable
@JsonClass(generateAdapter = true)
data class VoiceSignalPacket(
    val signalType: String, // VoiceSignalType.name
    val fromPlayerId: String,
    val fromName: String,
    val fromAvatarId: Int = 0,
    val toPlayerId: String? = null, // null for ALL-channel notifications (e.g. TALK_STOP)
    val timestampMs: Long? = null, // echoed by PONG for real RTT latency measurement
) {
    fun typeEnum(): VoiceSignalType? =
        VoiceSignalType.entries.firstOrNull { it.name == signalType }
}

/**
 * Signal quality classification derived from real local-network RTT latency measurements.
 */
enum class WalkieSignalQuality(
    val activeBars: Int,
    val labelEn: String,
    val labelFa: String,
) {
    CONNECTING(0, "Checking...", "بررسی اتصال..."),
    POOR(1, "Weak", "ضعیف"),
    FAIR(2, "Fair", "متوسط"),
    GOOD(3, "Good", "خوب"),
    EXCELLENT(4, "Strong", "عالی");

    fun label(isPersian: Boolean): String = if (isPersian) labelFa else labelEn

    companion object {
        fun fromLatencyMs(
            latencyMs: Int?,
            isStale: Boolean = false,
            isOnline: Boolean = false,
        ): WalkieSignalQuality {
            if (isStale) return POOR
            if (latencyMs == null) return CONNECTING
            return if (isOnline) {
                when {
                    latencyMs <= 350 -> EXCELLENT
                    latencyMs <= 750 -> GOOD
                    latencyMs <= 1_400 -> FAIR
                    else -> POOR
                }
            } else {
                when {
                    latencyMs <= 45 -> EXCELLENT
                    latencyMs <= 110 -> GOOD
                    latencyMs <= 220 -> FAIR
                    else -> POOR
                }
            }
        }
    }
}

@Immutable
data class WalkieConnectionHealth(
    val quality: WalkieSignalQuality = WalkieSignalQuality.CONNECTING,
    val latencyMs: Int? = null,
    val lastMeasuredAtMs: Long? = null,
    val isStale: Boolean = false,
)

/**
 * Adaptive bitrate tiers for Local Network Walkie-Talkie voice streaming.
 * Scales dynamically with real network bandwidth, RTT latency, peer count, and battery state.
 */
enum class WalkieBitrateProfile(
    val sampleRateHz: Int,
    val frameDurationMs: Int,
    val targetKbps: Int,
    val enableVadSilenceSuppression: Boolean,
    val badgeEn: String,
    val badgeFa: String,
) {
    HIGH(
        sampleRateHz = 16_000,
        frameDurationMs = 20,
        targetKbps = 64,
        enableVadSilenceSuppression = false,
        badgeEn = "HD · 64 kbps",
        badgeFa = "کیفیت بالا · ۶۴k",
    ),
    MEDIUM(
        sampleRateHz = 8_000,
        frameDurationMs = 40,
        targetKbps = 32,
        enableVadSilenceSuppression = false,
        badgeEn = "Balanced · 32 kbps",
        badgeFa = "متعادل · ۳۲k",
    ),
    LOW_POWER(
        sampleRateHz = 8_000,
        frameDurationMs = 60,
        targetKbps = 20,
        enableVadSilenceSuppression = true,
        badgeEn = "Eco · 20 kbps",
        badgeFa = "کم‌مصرف · ۲۰k",
    );

    fun badge(isPersian: Boolean): String = if (isPersian) badgeFa else badgeEn
}

@Immutable
data class WalkieDeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val linkBandwidthKbps: Int? = null,
)

@Immutable
data class WalkieAdaptiveBitrateState(
    val profile: WalkieBitrateProfile = WalkieBitrateProfile.HIGH,
    val reasonEn: String = "Optimal Wi-Fi & battery",
    val reasonFa: String = "وای‌فای و باتری بهینه",
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val linkBandwidthKbps: Int? = null,
) {
    fun reason(isPersian: Boolean): String = if (isPersian) reasonFa else reasonEn
}

enum class WalkieTransportMode {
    LOCAL_NEARBY,
    ONLINE_SERVER,
}

enum class WalkieVoiceSessionTarget {
    LOCAL_NEARBY_CHINATOWN,
    LOCAL_NEARBY_RISK,
    LOCAL_NEARBY_MARS,
    LOCAL_NEARBY_POWERGRID,
    DIRECT_ONLINE_CALL,
    ONLINE_ROOM,
    NONE,
}

/**
 * Pure priority resolver ensuring that whenever the user is connected locally to nearby friends
 * (and not actively inside an online room match/lounge), voice chat ALWAYS uses the Local Nearby
 * P2P connection rather than routing through the cloud server.
 */
object WalkieSessionPriorityResolver {
    fun resolve(
        chinatownLocalActive: Boolean,
        riskLocalActive: Boolean,
        hasActiveDirectOnlineCall: Boolean,
        onlineRoomVoiceActive: Boolean,
        marsLocalActive: Boolean = false,
        powerGridLocalActive: Boolean = false,
    ): WalkieVoiceSessionTarget = when {
        chinatownLocalActive -> WalkieVoiceSessionTarget.LOCAL_NEARBY_CHINATOWN
        riskLocalActive -> WalkieVoiceSessionTarget.LOCAL_NEARBY_RISK
        marsLocalActive -> WalkieVoiceSessionTarget.LOCAL_NEARBY_MARS
        powerGridLocalActive -> WalkieVoiceSessionTarget.LOCAL_NEARBY_POWERGRID
        hasActiveDirectOnlineCall -> WalkieVoiceSessionTarget.DIRECT_ONLINE_CALL
        onlineRoomVoiceActive -> WalkieVoiceSessionTarget.ONLINE_ROOM
        else -> WalkieVoiceSessionTarget.NONE
    }
}

@Immutable
data class WalkiePeer(
    val playerId: String,
    val displayName: String,
    val avatarId: Int = 0,
    val isHost: Boolean = false,
    val onlineUid: String? = null,
)

/**
 * Active voice routing channel state for the local player.
 * Outside of an accepted 1-to-1 private call, communication defaults back to [All].
 */
@Immutable
sealed class WalkieChannelMode {
    data object All : WalkieChannelMode()

    data class OutgoingRing(
        val targetPeerId: String,
        val targetName: String,
        val targetAvatarId: Int = 0,
        val startedAtMs: Long = System.currentTimeMillis(),
    ) : WalkieChannelMode()

    data class IncomingRing(
        val callerPeerId: String,
        val callerName: String,
        val callerAvatarId: Int = 0,
        val receivedAtMs: Long = System.currentTimeMillis(),
    ) : WalkieChannelMode()

    data class PrivateCall(
        val partnerPeerId: String,
        val partnerName: String,
        val partnerAvatarId: Int = 0,
    ) : WalkieChannelMode()
}

@Immutable
data class WalkieActiveSpeaker(
    val playerId: String,
    val displayName: String,
    val avatarId: Int = 0,
    val isPrivate: Boolean = false,
    val lastHeardAtMs: Long = System.currentTimeMillis(),
)

@Immutable
data class WalkieUiState(
    val isSessionActive: Boolean = false,
    val transportMode: WalkieTransportMode = WalkieTransportMode.LOCAL_NEARBY,
    val localPlayerId: String = "",
    val localDisplayName: String = "",
    val peers: List<WalkiePeer> = emptyList(),
    val channelMode: WalkieChannelMode = WalkieChannelMode.All,
    val mutedPeerIds: Set<String> = emptySet(),
    val isDeafened: Boolean = false,
    val radioSfxEnabled: Boolean = true,
    val voiceVolume: Float = DEFAULT_VOICE_VOLUME,
    val micBoost: Float = DEFAULT_MIC_BOOST,
    val noiseCancelEnabled: Boolean = DEFAULT_NOISE_CANCEL_ENABLED,
    val isTransmitting: Boolean = false,
    val isHandsFreeMicOn: Boolean = false,
    val isDirectFriendCall: Boolean = false,
    val directCallId: String? = null,
    val directCallStartedAtMs: Long? = null,
    val micLevel: Float = 0f,
    val activeSpeakers: List<WalkieActiveSpeaker> = emptyList(),
    val connectionHealth: WalkieConnectionHealth = WalkieConnectionHealth(),
    val adaptiveBitrate: WalkieAdaptiveBitrateState = WalkieAdaptiveBitrateState(),
    val statusNoticeEn: String? = null,
    val statusNoticeFa: String? = null,
    val isMenuOpen: Boolean = false,
) {
    companion object {
        const val MIN_VOICE_VOLUME = 0.0f
        const val MAX_VOICE_VOLUME = 2.0f
        const val DEFAULT_VOICE_VOLUME = 1.35f

        const val MIN_MIC_BOOST = 0.5f
        const val MAX_MIC_BOOST = 3.0f
        const val DEFAULT_MIC_BOOST = 1.80f

        const val DEFAULT_NOISE_CANCEL_ENABLED = true
    }

    fun statusNotice(isPersian: Boolean): String? =
        if (isPersian) statusNoticeFa ?: statusNoticeEn else statusNoticeEn
}
