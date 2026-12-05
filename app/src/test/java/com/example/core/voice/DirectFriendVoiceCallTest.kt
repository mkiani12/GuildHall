package com.example.core.voice

import android.Manifest
import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.firebase.DirectCallRecord
import com.example.core.multiplayer.firebase.DirectCallStatus
import com.example.core.theme.GuildHallTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DirectFriendVoiceCallTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeTransport : WalkieTransport {
        val sentFrames = mutableListOf<WalkieVoiceFrame>()
        val sentSignals = mutableListOf<VoiceSignalPacket>()

        override fun sendVoiceFrame(frame: WalkieVoiceFrame) {
            sentFrames.add(frame)
        }

        override fun sendVoiceSignal(signal: VoiceSignalPacket) {
            sentSignals.add(signal)
        }
    }

    private fun tsAt(epochMs: Long): Timestamp = Timestamp(Date(epochMs))

    @Test
    fun `sortable call id sorts newest first ahead of legacy call_ ids and satisfies firestore rules`() {
        val idRegex = Regex("^[a-zA-Z0-9_\\-]+$")
        val olderId = DirectCallLogic.generateSortableCallId(nowEpochMs = 1_760_000_000_000L, randomSuffix = "aaaa1111")
        val newerId = DirectCallLogic.generateSortableCallId(nowEpochMs = 1_760_000_005_000L, randomSuffix = "zzzz9999")
        val legacyId = "call_0000000000000000"

        assertTrue(olderId.matches(idRegex))
        assertTrue(newerId.matches(idRegex))
        assertTrue("Newer call ID $newerId must sort before older call ID $olderId", newerId < olderId)
        assertTrue("Sortable call ID $olderId must sort before legacy $legacyId", olderId < legacyId)
    }

    @Test
    fun `reconcile accepts pending timestamps and clock-skewed live rings while expiring stale initial rings`() {
        val nowMs = 1_760_000_000_000L

        // 1. Cold-start initial snapshot: pending 0L ring accepted; 10-minute old ring flagged stale
        val pendingIncoming = DirectCallRecord(
            callId = "0_pending_in",
            callerUid = "u_friend",
            callerName = "Friend",
            calleeUid = "u_me",
            calleeName = "Me",
            participantUids = listOf("u_friend", "u_me"),
            status = DirectCallStatus.RINGING,
            createdAt = null,
            updatedAt = null,
        )
        val staleInitial = DirectCallRecord(
            callId = "0_stale_in",
            callerUid = "u_old",
            callerName = "Old",
            calleeUid = "u_me",
            calleeName = "Me",
            participantUids = listOf("u_old", "u_me"),
            status = DirectCallStatus.RINGING,
            createdAt = tsAt(nowMs - 600_000L),
            updatedAt = tsAt(nowMs - 600_000L),
        )

        val initRes = DirectCallLogic.reconcileSnapshot(
            myUid = "u_me",
            calls = listOf(pendingIncoming, staleInitial),
            nowMs = nowMs,
            prevActive = null,
            prevOutgoing = null,
            blockedUids = emptySet(),
            callBannedUids = emptySet(),
            inMatchDnd = false,
            currentlyInMatch = false,
            hasInitializedSnapshot = false,
            firstSeenRingMs = emptyMap(),
            knownLiveCallIds = emptySet(),
            handledTerminalCallIds = emptySet(),
        )
        assertEquals("0_pending_in", initRes.incomingCall?.callId)
        assertTrue("0_stale_in" in initRes.callIdsToEndAsStale)
        assertTrue("0_stale_in" in initRes.newlyHandledTerminalIds)

        // 2. Post-initial snapshot: new live ring arrives with 2-hour clock skew -> STILL accepted!
        val skewedLiveIncoming = DirectCallRecord(
            callId = "0_skewed_live",
            callerUid = "u_friend",
            callerName = "Friend",
            calleeUid = "u_me",
            calleeName = "Me",
            participantUids = listOf("u_friend", "u_me"),
            status = DirectCallStatus.RINGING,
            createdAt = tsAt(nowMs - 7_200_000L),
            updatedAt = tsAt(nowMs - 7_200_000L),
        )
        val liveRes = DirectCallLogic.reconcileSnapshot(
            myUid = "u_me",
            calls = listOf(skewedLiveIncoming),
            nowMs = nowMs + 1_000L,
            prevActive = null,
            prevOutgoing = null,
            blockedUids = emptySet(),
            callBannedUids = emptySet(),
            inMatchDnd = false,
            currentlyInMatch = false,
            hasInitializedSnapshot = true,
            firstSeenRingMs = emptyMap(),
            knownLiveCallIds = initRes.newlyHandledTerminalIds,
            handledTerminalCallIds = initRes.newlyHandledTerminalIds,
        )
        assertEquals("0_skewed_live", liveRes.incomingCall?.callId)
    }

    @Test
    fun `reconcile cleans zombie active calls while protecting known live calls and grace windows`() {
        val nowMs = 1_760_000_000_000L

        // Old ACTIVE call left behind by a crashed session (>3m old, NOT in knownLiveCallIds) + new incoming ring
        val zombieActive = DirectCallRecord(
            callId = "0_zombie_active",
            callerUid = "u_friend",
            callerName = "Friend",
            calleeUid = "u_me",
            calleeName = "Me",
            participantUids = listOf("u_friend", "u_me"),
            status = DirectCallStatus.ACTIVE,
            createdAt = tsAt(nowMs - 900_000L),
            updatedAt = tsAt(nowMs - 900_000L),
        )
        val newIncoming = DirectCallRecord(
            callId = "0_fresh_ring",
            callerUid = "u_friend",
            callerName = "Friend",
            calleeUid = "u_me",
            calleeName = "Me",
            participantUids = listOf("u_friend", "u_me"),
            status = DirectCallStatus.RINGING,
            createdAt = tsAt(nowMs - 1_000L),
            updatedAt = tsAt(nowMs - 1_000L),
        )

        val zombieRes = DirectCallLogic.reconcileSnapshot(
            myUid = "u_me",
            calls = listOf(zombieActive, newIncoming),
            nowMs = nowMs,
            prevActive = null,
            prevOutgoing = null,
            blockedUids = emptySet(),
            callBannedUids = emptySet(),
            inMatchDnd = false,
            currentlyInMatch = false,
            hasInitializedSnapshot = false,
            firstSeenRingMs = emptyMap(),
            knownLiveCallIds = emptySet(),
            handledTerminalCallIds = emptySet(),
        )
        assertNull(zombieRes.activeCall)
        assertTrue("0_zombie_active" in zombieRes.callIdsToEndAsStale)
        assertEquals("0_fresh_ring", zombieRes.incomingCall?.callId)
        assertTrue(zombieRes.statusUpdatesToSend.isEmpty())

        // Known live call older than 30 minutes must NEVER be terminated as a zombie
        val longLiveCall = zombieActive.copy(
            callId = "0_long_live",
            createdAt = tsAt(nowMs - 1_800_000L),
            updatedAt = tsAt(nowMs - 1_800_000L),
        )
        val liveRes = DirectCallLogic.reconcileSnapshot(
            myUid = "u_me",
            calls = listOf(longLiveCall),
            nowMs = nowMs,
            prevActive = longLiveCall,
            prevOutgoing = null,
            blockedUids = emptySet(),
            callBannedUids = emptySet(),
            inMatchDnd = false,
            currentlyInMatch = false,
            hasInitializedSnapshot = true,
            firstSeenRingMs = emptyMap(),
            knownLiveCallIds = setOf("0_long_live"),
            handledTerminalCallIds = emptySet(),
        )
        assertEquals("0_long_live", liveRes.activeCall?.callId)

        // Pending outgoing call within 6s propagation grace window is preserved even if missing from early snapshot
        val pendingOut = DirectCallRecord(
            callId = "0_pending_out",
            callerUid = "u_me",
            callerName = "Me",
            calleeUid = "u_friend",
            calleeName = "Friend",
            participantUids = listOf("u_me", "u_friend"),
            status = DirectCallStatus.RINGING,
        )
        val graceRes = DirectCallLogic.reconcileSnapshot(
            myUid = "u_me",
            calls = emptyList(),
            nowMs = nowMs,
            prevActive = null,
            prevOutgoing = pendingOut,
            blockedUids = emptySet(),
            callBannedUids = emptySet(),
            inMatchDnd = false,
            currentlyInMatch = false,
            hasInitializedSnapshot = true,
            firstSeenRingMs = emptyMap(),
            knownLiveCallIds = setOf("0_pending_out"),
            handledTerminalCallIds = emptySet(),
            pendingOutgoingCall = pendingOut,
            pendingOutgoingSetAtMs = nowMs - 1_500L,
        )
        assertEquals("0_pending_out", graceRes.outgoingCall?.callId)
        assertFalse(graceRes.clearPendingOutgoing)
    }

    @Test
    fun `reconcile preserves just-answered pendingActiveCall against in-flight RINGING snapshot`() {
        val nowMs = 1_760_000_000_000L
        val inFlightRingingSelf = DirectCallRecord(
            callId = "0_pending_active_self",
            callerUid = "u_friend",
            callerName = "Friend",
            calleeUid = "u_me",
            calleeName = "Me",
            participantUids = listOf("u_friend", "u_me"),
            status = DirectCallStatus.RINGING,
            createdAt = tsAt(nowMs - 2_000L),
            updatedAt = tsAt(nowMs - 2_000L),
        )
        val pendingActive = inFlightRingingSelf.copy(status = DirectCallStatus.ACTIVE)
        val answerGraceRes = DirectCallLogic.reconcileSnapshot(
            myUid = "u_me",
            calls = listOf(inFlightRingingSelf),
            nowMs = nowMs,
            prevActive = null,
            prevOutgoing = null,
            blockedUids = emptySet(),
            callBannedUids = emptySet(),
            inMatchDnd = false,
            currentlyInMatch = false,
            hasInitializedSnapshot = true,
            firstSeenRingMs = emptyMap(),
            knownLiveCallIds = setOf("0_pending_active_self"),
            handledTerminalCallIds = emptySet(),
            pendingActiveCall = pendingActive,
            pendingActiveSetAtMs = nowMs - 800L,
        )
        assertEquals("0_pending_active_self", answerGraceRes.activeCall?.callId)
        assertNull(answerGraceRes.incomingCall)
        assertTrue(answerGraceRes.statusUpdatesToSend.isEmpty())
        assertTrue(answerGraceRes.newlyHandledTerminalIds.isEmpty())
    }

    @Test
    fun `reconcile prunes old and excess terminal calls while keeping recent ones for notice delivery`() {
        val nowMs = 1_760_000_000_000L
        val calls = (0 until 6).map { idx ->
            val ageMs = if (idx < 4) idx * 5_000L else 45_000L + idx * 5_000L
            DirectCallRecord(
                callId = "0_term_$idx",
                callerUid = "u_me",
                callerName = "Me",
                calleeUid = "u_friend",
                calleeName = "Friend",
                participantUids = listOf("u_me", "u_friend"),
                status = DirectCallStatus.ENDED,
                endedByUid = "u_friend",
                createdAt = tsAt(nowMs - ageMs),
                updatedAt = tsAt(nowMs - ageMs),
            )
        }
        val prevActive = calls[0].copy(status = DirectCallStatus.ACTIVE)

        val res = DirectCallLogic.reconcileSnapshot(
            myUid = "u_me",
            calls = calls,
            nowMs = nowMs,
            prevActive = prevActive,
            prevOutgoing = null,
            blockedUids = emptySet(),
            callBannedUids = emptySet(),
            inMatchDnd = false,
            currentlyInMatch = false,
            hasInitializedSnapshot = true,
            firstSeenRingMs = emptyMap(),
            knownLiveCallIds = setOf("0_term_0"),
            handledTerminalCallIds = emptySet(),
        )
        assertNotNull(res.noticeEn)
        assertEquals(listOf("0_term_4", "0_term_5"), res.terminalCallIdsToDelete)
    }

    @Test
    fun `walkie packet filter accepts direct call packets without clock filter and skips initial room backlog`() {
        // Direct calls accept every unseen packet immediately (no wall-clock filter)
        val directFilter = FirestoreWalkiePacketFilter(isDirectCall = true)
        assertEquals(listOf("p1", "p2"), directFilter.filterAddedPacketIds(listOf("p1", "p2")))
        assertEquals(listOf("p3"), directFilter.filterAddedPacketIds(listOf("p2", "p3")))

        // Online rooms skip initial pre-existing snapshot backlog, then deliver all subsequent packets
        val roomFilter = FirestoreWalkiePacketFilter(isDirectCall = false)
        assertEquals(emptyList<String>(), roomFilter.filterAddedPacketIds(listOf("old1", "old2")))
        assertEquals(listOf("live1"), roomFilter.filterAddedPacketIds(listOf("old2", "live1")))
    }

    @Test
    fun `adaptive bitrate and signal quality handle realistic online latencies cleanly`() {
        val tel = WalkieDeviceTelemetry(
            batteryPercent = 85,
            isCharging = false,
            isPowerSaveMode = false,
            linkBandwidthKbps = 25_000,
        )

        // Realistic 480ms Firestore online latency -> GOOD signal & MEDIUM 32k bitrate (NOT LOW_POWER Eco)
        val goodOnlineHealth = WalkieConnectionHealth(
            quality = WalkieSignalQuality.fromLatencyMs(480, isStale = false, isOnline = true),
            latencyMs = 480,
            isStale = false,
        )
        assertEquals(WalkieSignalQuality.GOOD, goodOnlineHealth.quality)
        val medPick = WalkieBitrateSelector.select(
            telemetry = tel,
            health = goodOnlineHealth,
            peerCount = 1,
            currentProfile = WalkieBitrateProfile.MEDIUM,
            isOnline = true,
        )
        assertEquals(WalkieBitrateProfile.MEDIUM, medPick.profile)

        // Severe >1600ms online latency -> POOR signal & LOW_POWER fallback
        val poorOnlineHealth = WalkieConnectionHealth(
            quality = WalkieSignalQuality.fromLatencyMs(1_750, isStale = false, isOnline = true),
            latencyMs = 1_750,
            isStale = false,
        )
        assertEquals(WalkieSignalQuality.POOR, poorOnlineHealth.quality)
        val ecoPick = WalkieBitrateSelector.select(
            telemetry = tel,
            health = poorOnlineHealth,
            peerCount = 1,
            currentProfile = WalkieBitrateProfile.MEDIUM,
            isOnline = true,
        )
        assertEquals(WalkieBitrateProfile.LOW_POWER, ecoPick.profile)
    }

    @Test
    fun `controller pause and resume restore hands-free direct call mic when permission is granted`() {
        val transport = FakeTransport()
        val ctrl = WalkieTalkieController(audioEngine = null, soundManager = null)
        try {
            ctrl.attachDirectCallForTest(
                customTransport = transport,
                callId = "0_call_1",
                localPlayerId = "u_me",
                localDisplayName = "Me",
                partnerPeer = WalkiePeer("u_friend", "Friend", avatarId = 3, onlineUid = "u_friend"),
            )
            ctrl.setHandsFreeMic(true)
            assertTrue(ctrl.uiState.value.isHandsFreeMicOn)
            assertTrue(ctrl.uiState.value.isTransmitting)

            ctrl.pauseForLifecycleBackground()
            assertFalse(ctrl.uiState.value.isTransmitting)
            assertFalse(ctrl.uiState.value.isHandsFreeMicOn)

            ctrl.resumeFromLifecycleForeground(hasMicPermission = true)
            assertTrue(ctrl.uiState.value.isHandsFreeMicOn)
            assertTrue(ctrl.uiState.value.isTransmitting)

            // If permission was revoked while paused, stay muted
            ctrl.pauseForLifecycleBackground()
            ctrl.resumeFromLifecycleForeground(hasMicPermission = false)
            assertFalse(ctrl.uiState.value.isHandsFreeMicOn)
            assertFalse(ctrl.uiState.value.isTransmitting)
        } finally {
            ctrl.release()
        }
    }

    @Test
    fun `floating overlay auto-starts hands-free mic on direct call connect and supports mute and hangup`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)

        val setHandsFreeCalls = mutableListOf<Boolean>()
        var toggleCount = 0
        var hangUpCount = 0
        var overlayState by mutableStateOf(
            WalkieUiState(
                isSessionActive = true,
                transportMode = WalkieTransportMode.ONLINE_SERVER,
                localPlayerId = "u_me",
                localDisplayName = "Me",
                peers = listOf(WalkiePeer("u_friend", "Friend", avatarId = 2, onlineUid = "u_friend")),
                channelMode = WalkieChannelMode.PrivateCall("u_friend", "Friend", partnerAvatarId = 2),
                isDirectFriendCall = true,
                directCallId = "0_direct_ui_call",
                directCallStartedAtMs = 1_760_000_000_000L,
            ),
        )

        composeRule.setContent {
            GuildHallTheme {
                WalkieTalkieFloatingOverlay(
                    uiState = overlayState,
                    isPersian = false,
                    onStartTransmit = {},
                    onStopTransmit = {},
                    onSetMenuOpen = {},
                    onCallPeer = {},
                    onCancelOutgoingCall = {},
                    onAnswerIncomingCall = {},
                    onDeclineIncomingCall = {},
                    onHangUpPrivateCall = { hangUpCount++ },
                    onToggleMutePeer = {},
                    onToggleDeafen = {},
                    onToggleRadioSfx = {},
                    onToggleHandsFreeMic = {
                        toggleCount++
                        overlayState = overlayState.copy(isHandsFreeMicOn = !overlayState.isHandsFreeMicOn)
                    },
                    onSetHandsFreeMic = { enabled ->
                        setHandsFreeCalls.add(enabled)
                        overlayState = overlayState.copy(isHandsFreeMicOn = enabled, isTransmitting = enabled)
                    },
                )
            }
        }

        composeRule.waitForIdle()
        assertEquals(listOf(true), setHandsFreeCalls)
        assertTrue(overlayState.isHandsFreeMicOn)

        composeRule.onNodeWithTag("walkie_hands_free_toggle_pill").assertIsDisplayed().performClick()
        assertEquals(1, toggleCount)
        assertFalse(overlayState.isHandsFreeMicOn)

        composeRule.onNodeWithTag("walkie_quick_hangup_button").assertIsDisplayed().performClick()
        assertEquals(1, hangUpCount)
    }
}
