package com.example.core.voice

import com.example.core.multiplayer.firebase.CallExceptionRule
import com.example.core.multiplayer.firebase.CallPrivacyPolicyEvaluator
import com.example.core.multiplayer.firebase.CallPrivacyWhoCanCall
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbySeatReconciler
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class WalkieTalkieTest {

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

    @Test
    fun adpcmCodecCompressesFourToOneAndPreservesSpeechSineWave() {
        val samples = ShortArray(WalkieTalkieCodec.FRAME_SAMPLES) { i ->
            val t = i.toDouble() / WalkieTalkieCodec.SAMPLE_RATE
            (sin(2.0 * PI * 440.0 * t) * 14_000.0).toInt().toShort()
        }

        val encoded = WalkieTalkieCodec.encodeAdpcm(samples)
        // 640 samples (1280 bytes raw PCM) -> 320 bytes ADPCM (~4:1 compression)
        assertEquals(320, encoded.payload.size)
        assertEquals(samples[0], encoded.initialPredictor)

        val decoded = WalkieTalkieCodec.decodeAdpcm(
            initialPredictor = encoded.initialPredictor,
            initialStepIndex = encoded.initialStepIndex,
            adpcm = encoded.payload,
            expectedSamples = samples.size,
        )
        assertEquals(samples.size, decoded.size)

        var totalError = 0.0
        for (i in samples.indices) {
            totalError += abs(samples[i].toInt() - decoded[i].toInt())
        }
        val meanError = totalError / samples.size
        assertTrue("ADPCM mean reconstruction error should be low, was $meanError", meanError < 950.0)
    }

    @Test
    fun binaryVoiceFrameRoundTripsForAllAndPrivateScopes() {
        val payload = byteArrayOf(0x12, 0x34, 0x56, 0x78, 0x7F, -12, 42)
        val allFrame = WalkieVoiceFrame(
            isPrivate = false,
            senderPlayerId = "player_alice",
            targetPlayerId = null,
            sequence = 1234,
            predictor = -2450,
            stepIndex = 17,
            adpcmPayload = payload,
        )
        val rawAll = WalkieTalkieCodec.serializeFrame(allFrame)
        assertTrue(WalkieTalkieCodec.isVoiceFramePayload(rawAll))
        val parsedAll = WalkieTalkieCodec.deserializeFrame(rawAll)
        assertNotNull(parsedAll)
        assertEquals(allFrame, parsedAll)

        val privateFrame = WalkieVoiceFrame(
            isPrivate = true,
            senderPlayerId = "player_alice",
            targetPlayerId = "player_bob",
            sequence = 65001,
            predictor = 9876,
            stepIndex = 44,
            adpcmPayload = payload,
        )
        val rawPrivate = WalkieTalkieCodec.serializeFrame(privateFrame)
        assertTrue(WalkieTalkieCodec.isVoiceFramePayload(rawPrivate))
        val parsedPrivate = WalkieTalkieCodec.deserializeFrame(rawPrivate)
        assertEquals(privateFrame, parsedPrivate)

        // Regular JSON packet must NOT be detected as a binary voice frame
        val jsonBytes = "{\"type\":\"HELLO\"}".toByteArray()
        assertFalse(WalkieTalkieCodec.isVoiceFramePayload(jsonBytes))
        assertNull(WalkieTalkieCodec.deserializeFrame(jsonBytes))
    }

    @Test
    fun multiSpeakerMixerCombinesConcurrentStreamsWithoutClipping() {
        val speakerA = ShortArray(WalkieTalkieCodec.FRAME_SAMPLES) { 26_000 }
        val speakerB = ShortArray(WalkieTalkieCodec.FRAME_SAMPLES) { 26_000 }
        val speakerC = ShortArray(WalkieTalkieCodec.FRAME_SAMPLES) { -10_000 }

        val mixed = WalkieTalkieCodec.mixPcmFrames(listOf(speakerA, speakerB, speakerC))
        assertEquals(WalkieTalkieCodec.FRAME_SAMPLES, mixed.size)
        // (26000 + 26000 - 10000) / sqrt(3) ≈ 24248 (well within Short bounds, no wraparound)
        assertTrue("Mixed value should be positive and unclipped, was ${mixed[0]}", mixed[0] in 20_000..30_000)

        // Extreme peak saturation clamps safely to Short.MAX_VALUE
        val loud1 = ShortArray(64) { Short.MAX_VALUE }
        val loud2 = ShortArray(64) { Short.MAX_VALUE }
        val clamped = WalkieTalkieCodec.mixPcmFrames(listOf(loud1, loud2), sampleCount = 64)
        assertEquals(Short.MAX_VALUE, clamped[0])
    }

    @Test
    fun oneToOneCallLifecycleRingAcceptPrivateFilterAndHangUpWorks() {
        val transportA = FakeTransport()
        val transportB = FakeTransport()

        val peerA = WalkiePeer("p1", "Alice", avatarId = 1, isHost = true)
        val peerB = WalkiePeer("p2", "Bob", avatarId = 2, isHost = false)
        val peerC = WalkiePeer("p3", "Charlie", avatarId = 3, isHost = false)

        val ctrlA = WalkieTalkieController(audioEngine = null, soundManager = null)
        val ctrlB = WalkieTalkieController(audioEngine = null, soundManager = null)
        try {
            ctrlA.attachCustomTransportForTest(transportA, "p1", "Alice", listOf(peerA, peerB, peerC))
            ctrlB.attachCustomTransportForTest(transportB, "p2", "Bob", listOf(peerA, peerB, peerC))

            // Initially both are in ALL mode
            assertEquals(WalkieChannelMode.All, ctrlA.uiState.value.channelMode)
            assertEquals(WalkieChannelMode.All, ctrlB.uiState.value.channelMode)

            // Alice initiates 1-to-1 call to Bob
            ctrlA.requestPrivateCall("p2")
            assertTrue(ctrlA.uiState.value.channelMode is WalkieChannelMode.OutgoingRing)
            val reqSig = transportA.sentSignals.last()
            assertEquals(VoiceSignalType.CALL_REQUEST.name, reqSig.signalType)
            assertEquals("p2", reqSig.toPlayerId)

            // Bob receives CALL_REQUEST -> enters IncomingRing
            ctrlB.handleIncomingSignal(reqSig)
            val bobRing = ctrlB.uiState.value.channelMode as? WalkieChannelMode.IncomingRing
            assertNotNull(bobRing)
            assertEquals("p1", bobRing!!.callerPeerId)

            // If Charlie tries to ring Bob while Bob is already ringing, Bob auto-replies CALL_BUSY
            ctrlB.handleIncomingSignal(
                VoiceSignalPacket(
                    signalType = VoiceSignalType.CALL_REQUEST.name,
                    fromPlayerId = "p3",
                    fromName = "Charlie",
                    toPlayerId = "p2",
                ),
            )
            assertEquals(VoiceSignalType.CALL_BUSY.name, transportB.sentSignals.last().signalType)
            assertEquals("p3", transportB.sentSignals.last().toPlayerId)

            // Bob answers Alice's call -> Bob enters PrivateCall and sends CALL_ACCEPT
            ctrlB.answerIncomingCall()
            assertTrue(ctrlB.uiState.value.channelMode is WalkieChannelMode.PrivateCall)
            val acceptSig = transportB.sentSignals.last()
            assertEquals(VoiceSignalType.CALL_ACCEPT.name, acceptSig.signalType)

            // Alice receives CALL_ACCEPT -> enters PrivateCall with Bob
            ctrlA.handleIncomingSignal(acceptSig)
            val aliceCall = ctrlA.uiState.value.channelMode as? WalkieChannelMode.PrivateCall
            assertNotNull(aliceCall)
            assertEquals("p2", aliceCall!!.partnerPeerId)

            // While in PrivateCall with Bob, Alice ignores ALL frames from Charlie and accepts PRIVATE frames from Bob
            ctrlA.handleIncomingFrame(
                WalkieVoiceFrame(false, "p3", null, 1, 0, 0, byteArrayOf(1, 2, 3)),
            )
            assertTrue("Charlie ALL voice should not interrupt 1-to-1 private call", ctrlA.uiState.value.activeSpeakers.isEmpty())

            ctrlA.handleIncomingFrame(
                WalkieVoiceFrame(true, "p2", "p1", 2, 0, 0, byteArrayOf(1, 2, 3)),
            )
            assertEquals(1, ctrlA.uiState.value.activeSpeakers.size)
            assertEquals("p2", ctrlA.uiState.value.activeSpeakers.first().playerId)

            // Bob hangs up -> both return cleanly to ALL mode
            ctrlB.hangUpPrivateCall()
            assertEquals(WalkieChannelMode.All, ctrlB.uiState.value.channelMode)
            val endSig = transportB.sentSignals.last()
            assertEquals(VoiceSignalType.CALL_END.name, endSig.signalType)

            ctrlA.handleIncomingSignal(endSig)
            assertEquals(WalkieChannelMode.All, ctrlA.uiState.value.channelMode)
        } finally {
            ctrlA.release()
            ctrlB.release()
        }
    }

    @Test
    fun mutePeerDeafenDeclineAndDisconnectReturnCleanlyToAll() {
        val transportA = FakeTransport()
        val peerB = WalkiePeer("p2", "Bob", avatarId = 2)
        val peerC = WalkiePeer("p3", "Charlie", avatarId = 3)
        val ctrl = WalkieTalkieController(audioEngine = null, soundManager = null)
        try {
            ctrl.attachCustomTransportForTest(transportA, "p1", "Alice", listOf(peerB, peerC))

            // Multi-speaker ALL mode tracks both Bob and Charlie simultaneously
            ctrl.handleIncomingFrame(WalkieVoiceFrame(false, "p2", null, 1, 0, 0, byteArrayOf(1, 2)))
            ctrl.handleIncomingFrame(WalkieVoiceFrame(false, "p3", null, 2, 0, 0, byteArrayOf(1, 2)))
            assertEquals(2, ctrl.uiState.value.activeSpeakers.size)

            // Muting Bob immediately removes Bob from active speakers and drops future frames
            ctrl.toggleMutePeer("p2")
            assertEquals(listOf("p3"), ctrl.uiState.value.activeSpeakers.map { it.playerId })
            ctrl.handleIncomingFrame(WalkieVoiceFrame(false, "p2", null, 3, 0, 0, byteArrayOf(1, 2)))
            assertEquals(listOf("p3"), ctrl.uiState.value.activeSpeakers.map { it.playerId })

            // Deafen silences everyone
            ctrl.toggleDeafen()
            assertTrue(ctrl.uiState.value.isDeafened)
            assertTrue(ctrl.uiState.value.activeSpeakers.isEmpty())
            ctrl.toggleDeafen()

            // Outgoing call declined returns to ALL
            ctrl.requestPrivateCall("p3")
            assertTrue(ctrl.uiState.value.channelMode is WalkieChannelMode.OutgoingRing)
            ctrl.handleIncomingSignal(
                VoiceSignalPacket(VoiceSignalType.CALL_DECLINE.name, "p3", "Charlie", toPlayerId = "p1"),
            )
            assertEquals(WalkieChannelMode.All, ctrl.uiState.value.channelMode)

            // Disconnect while in outgoing ring resets to ALL cleanly
            ctrl.requestPrivateCall("p3")
            ctrl.handlePeerDisconnected("p3")
            assertEquals(WalkieChannelMode.All, ctrl.uiState.value.channelMode)
        } finally {
            ctrl.release()
        }
    }

    @Test
    fun signalStrengthPingPongRttAndStaleDetectionWorkAccurately() {
        assertEquals(WalkieSignalQuality.CONNECTING, WalkieSignalQuality.fromLatencyMs(null))
        assertEquals(WalkieSignalQuality.EXCELLENT, WalkieSignalQuality.fromLatencyMs(24))
        assertEquals(WalkieSignalQuality.GOOD, WalkieSignalQuality.fromLatencyMs(80))
        assertEquals(WalkieSignalQuality.FAIR, WalkieSignalQuality.fromLatencyMs(180))
        assertEquals(WalkieSignalQuality.POOR, WalkieSignalQuality.fromLatencyMs(320))
        assertEquals(WalkieSignalQuality.POOR, WalkieSignalQuality.fromLatencyMs(18, isStale = true))

        var fakeNow = 10_000L
        val transportA = FakeTransport()
        val transportB = FakeTransport()
        val peerA = WalkiePeer("p1", "Alice", isHost = true)
        val peerB = WalkiePeer("p2", "Bob", isHost = false)

        val ctrlA = WalkieTalkieController(audioEngine = null, soundManager = null, clockMs = { fakeNow })
        val ctrlB = WalkieTalkieController(audioEngine = null, soundManager = null, clockMs = { fakeNow })
        try {
            ctrlA.attachCustomTransportForTest(transportA, "p1", "Alice", listOf(peerA, peerB))
            ctrlB.attachCustomTransportForTest(transportB, "p2", "Bob", listOf(peerA, peerB))

            // Initial state is CONNECTING with null latency
            assertEquals(WalkieSignalQuality.CONNECTING, ctrlA.uiState.value.connectionHealth.quality)
            assertNull(ctrlA.uiState.value.connectionHealth.latencyMs)

            // Alice sends PING at t = 10_000ms
            ctrlA.sendPingProbeNow()
            val ping = transportA.sentSignals.last()
            assertEquals(VoiceSignalType.PING.name, ping.signalType)
            assertEquals(10_000L, ping.timestampMs)

            // Bob receives PING and immediately echoes PONG
            fakeNow = 10_014L
            ctrlB.handleIncomingSignal(ping)
            val pong = transportB.sentSignals.last()
            assertEquals(VoiceSignalType.PONG.name, pong.signalType)
            assertEquals(10_000L, pong.timestampMs)

            // Alice receives PONG at t = 10_028ms -> 28ms RTT (EXCELLENT)
            fakeNow = 10_028L
            ctrlA.handleIncomingSignal(pong)
            assertEquals(28, ctrlA.uiState.value.connectionHealth.latencyMs)
            assertEquals(WalkieSignalQuality.EXCELLENT, ctrlA.uiState.value.connectionHealth.quality)
            assertFalse(ctrlA.uiState.value.connectionHealth.isStale)

            // Second probe with higher latency (180ms) smooths via EMA: 28*0.65 + 180*0.35 = 81ms (GOOD)
            fakeNow = 13_000L
            ctrlA.sendPingProbeNow()
            val ping2 = transportA.sentSignals.last()
            ctrlB.handleIncomingSignal(ping2)
            val pong2 = transportB.sentSignals.last()
            fakeNow = 13_180L
            ctrlA.handleIncomingSignal(pong2)
            assertEquals(81, ctrlA.uiState.value.connectionHealth.latencyMs)
            assertEquals(WalkieSignalQuality.GOOD, ctrlA.uiState.value.connectionHealth.quality)

            // If no PONG arrives for > SIGNAL_STALE_MS, next probe marks signal stale -> POOR
            fakeNow += WalkieTalkieController.SIGNAL_STALE_MS + 500L
            ctrlA.sendPingProbeNow()
            assertTrue(ctrlA.uiState.value.connectionHealth.isStale)
            assertEquals(WalkieSignalQuality.POOR, ctrlA.uiState.value.connectionHealth.quality)
        } finally {
            ctrlA.release()
            ctrlB.release()
        }
    }

    @Test
    fun adaptiveDownsampleUpsampleAndLowPowerFramingRoundTrip() {
        // 60ms at 16 kHz = 960 samples -> 8 kHz = 480 samples -> 240 bytes ADPCM (3.3x fewer packets/sec & 2x smaller per ms)
        val samples16k = ShortArray(960) { i ->
            val t = i.toDouble() / WalkieTalkieCodec.SAMPLE_RATE
            (sin(2.0 * PI * 320.0 * t) * 12_000.0).toInt().toShort()
        }
        val pcm8k = WalkieTalkieCodec.downsample16kTo8k(samples16k, samples16k.size)
        assertEquals(480, pcm8k.size)

        val encoded8k = WalkieTalkieCodec.encodeAdpcm(pcm8k, pcm8k.size)
        assertEquals(240, encoded8k.payload.size)

        val ecoFrame = WalkieVoiceFrame(
            isPrivate = true,
            senderPlayerId = "p1",
            targetPlayerId = "p2",
            sequence = 77,
            predictor = encoded8k.initialPredictor,
            stepIndex = encoded8k.initialStepIndex,
            adpcmPayload = encoded8k.payload,
            sampleRateHz = WalkieBitrateProfile.LOW_POWER.sampleRateHz,
            frameDurationMs = WalkieBitrateProfile.LOW_POWER.frameDurationMs,
        )
        val wire = WalkieTalkieCodec.serializeFrame(ecoFrame)
        val parsed = WalkieTalkieCodec.deserializeFrame(wire)
        assertNotNull(parsed)
        assertEquals(ecoFrame, parsed)
        assertEquals(8_000, parsed!!.sampleRateHz)
        assertEquals(60, parsed.frameDurationMs)

        // Decode + upsample back to 16 kHz for uniform 20ms-slice playback mixer
        val decoded8k = WalkieTalkieCodec.decodeAdpcm(
            initialPredictor = parsed.predictor,
            initialStepIndex = parsed.stepIndex,
            adpcm = parsed.adpcmPayload,
            expectedSamples = 480,
        )
        val restored16k = WalkieTalkieCodec.upsample8kTo16k(decoded8k, targetSamples = 960)
        assertEquals(960, restored16k.size)
        var totalErr = 0.0
        for (i in 4 until 956) {
            totalErr += abs(samples16k[i].toInt() - restored16k[i].toInt())
        }
        val meanErr = totalErr / 952.0
        assertTrue("8kHz round-trip upsampled speech error should stay low, was $meanErr", meanErr < 1_500.0)
    }

    @Test
    fun adaptiveBitrateSelectorScalesForBatteryPowerSaveBandwidthLatencyAndHysteresis() {
        val optimalHealth = WalkieConnectionHealth(quality = WalkieSignalQuality.EXCELLENT, latencyMs = 22, isStale = false)
        val optimalTel = WalkieDeviceTelemetry(batteryPercent = 84, isCharging = false, isPowerSaveMode = false, linkBandwidthKbps = 54_000)

        // 1. Optimal Wi-Fi + healthy battery -> HIGH (64 kbps)
        val high = WalkieBitrateSelector.select(optimalTel, optimalHealth, peerCount = 2, currentProfile = WalkieBitrateProfile.HIGH)
        assertEquals(WalkieBitrateProfile.HIGH, high.profile)

        // 2. Moderate battery (<=30%) -> MEDIUM (32 kbps)
        val modBat = WalkieBitrateSelector.select(
            optimalTel.copy(batteryPercent = 26),
            optimalHealth,
            peerCount = 2,
            currentProfile = WalkieBitrateProfile.HIGH,
        )
        assertEquals(WalkieBitrateProfile.MEDIUM, modBat.profile)

        // 3. Large table (4+ peers) -> MEDIUM (32 kbps) to protect multi-speaker headroom
        val largeTable = WalkieBitrateSelector.select(optimalTel, optimalHealth, peerCount = 4, currentProfile = WalkieBitrateProfile.HIGH)
        assertEquals(WalkieBitrateProfile.MEDIUM, largeTable.profile)

        // 4. Critical battery (<=15%) -> LOW_POWER (20 kbps + VAD)
        val critBat = WalkieBitrateSelector.select(
            optimalTel.copy(batteryPercent = 12),
            optimalHealth,
            peerCount = 2,
            currentProfile = WalkieBitrateProfile.HIGH,
        )
        assertEquals(WalkieBitrateProfile.LOW_POWER, critBat.profile)

        // 5. Charging overrides low battery & Power Saver -> back to HIGH
        val charging = WalkieBitrateSelector.select(
            WalkieDeviceTelemetry(batteryPercent = 10, isCharging = true, isPowerSaveMode = true, linkBandwidthKbps = 54_000),
            optimalHealth,
            peerCount = 2,
            currentProfile = WalkieBitrateProfile.LOW_POWER,
        )
        assertEquals(WalkieBitrateProfile.HIGH, charging.profile)

        // 6. Low local Wi-Fi bandwidth (<=1500 Kbps) or high RTT (>180ms) or stale link -> LOW_POWER
        val lowBw = WalkieBitrateSelector.select(
            optimalTel.copy(linkBandwidthKbps = 900),
            optimalHealth,
            peerCount = 1,
            currentProfile = WalkieBitrateProfile.HIGH,
        )
        assertEquals(WalkieBitrateProfile.LOW_POWER, lowBw.profile)

        val highRtt = WalkieBitrateSelector.select(
            optimalTel,
            WalkieConnectionHealth(quality = WalkieSignalQuality.POOR, latencyMs = 240, isStale = false),
            peerCount = 1,
            currentProfile = WalkieBitrateProfile.HIGH,
        )
        assertEquals(WalkieBitrateProfile.LOW_POWER, highRtt.profile)

        // 7. Hysteresis: while at MEDIUM, RTT of 65ms holds MEDIUM instead of flapping up to HIGH until <= 55ms
        val holdMed = WalkieBitrateSelector.select(
            optimalTel,
            WalkieConnectionHealth(quality = WalkieSignalQuality.GOOD, latencyMs = 65, isStale = false),
            peerCount = 1,
            currentProfile = WalkieBitrateProfile.MEDIUM,
        )
        assertEquals(WalkieBitrateProfile.MEDIUM, holdMed.profile)

        val upgradeHigh = WalkieBitrateSelector.select(
            optimalTel,
            WalkieConnectionHealth(quality = WalkieSignalQuality.EXCELLENT, latencyMs = 40, isStale = false),
            peerCount = 1,
            currentProfile = WalkieBitrateProfile.MEDIUM,
        )
        assertEquals(WalkieBitrateProfile.HIGH, upgradeHigh.profile)
    }

    @Test
    fun controllerDynamicallyUpdatesAdaptiveBitrateWithTelemetryAndRtt() {
        var fakeNow = 50_000L
        var telemetry = WalkieDeviceTelemetry(batteryPercent = 90, isCharging = false, isPowerSaveMode = false, linkBandwidthKbps = 40_000)
        val transportA = FakeTransport()
        val transportB = FakeTransport()
        val peerA = WalkiePeer("p1", "Alice", isHost = true)
        val peerB = WalkiePeer("p2", "Bob")

        val ctrlA = WalkieTalkieController(
            audioEngine = null,
            soundManager = null,
            telemetryProvider = { telemetry },
            clockMs = { fakeNow },
        )
        val ctrlB = WalkieTalkieController(audioEngine = null, soundManager = null, clockMs = { fakeNow })
        try {
            ctrlA.attachCustomTransportForTest(transportA, "p1", "Alice", listOf(peerA, peerB))
            ctrlB.attachCustomTransportForTest(transportB, "p2", "Bob", listOf(peerA, peerB))
            assertEquals(WalkieBitrateProfile.HIGH, ctrlA.uiState.value.adaptiveBitrate.profile)

            // Simulate a 230ms RTT spike -> controller scales down to LOW_POWER automatically on PONG
            ctrlA.sendPingProbeNow()
            val ping = transportA.sentSignals.last()
            ctrlB.handleIncomingSignal(ping)
            val pong = transportB.sentSignals.last()
            fakeNow += 230L
            ctrlA.handleIncomingSignal(pong)
            assertEquals(WalkieBitrateProfile.LOW_POWER, ctrlA.uiState.value.adaptiveBitrate.profile)

            // Simulate battery dropping to 22% while link recovers to fast 20ms RTT -> holds at MEDIUM for battery conservation
            telemetry = telemetry.copy(batteryPercent = 22)
            repeat(5) {
                fakeNow += 3_000L
                ctrlA.sendPingProbeNow()
                val p = transportA.sentSignals.last()
                ctrlB.handleIncomingSignal(p)
                val r = transportB.sentSignals.last()
                fakeNow += 20L
                ctrlA.handleIncomingSignal(r)
            }
            assertEquals(WalkieBitrateProfile.MEDIUM, ctrlA.uiState.value.adaptiveBitrate.profile)
            assertEquals(22, ctrlA.uiState.value.adaptiveBitrate.batteryPercent)
        } finally {
            ctrlA.release()
            ctrlB.release()
        }
    }

    @Test
    fun micDspBoostsQuietSpeechAppliesSoftLimiterAndRespectsNoiseCancelToggle() {
        // 1. Quiet 500 Hz speech (~1800 peak) gets boosted significantly with 2.4x Mic Boost
        val quietSpeech = ShortArray(WalkieTalkieCodec.FRAME_SAMPLES) { i ->
            val t = i.toDouble() / WalkieTalkieCodec.SAMPLE_RATE
            (sin(2.0 * PI * 500.0 * t) * 1_800.0).toInt().toShort()
        }
        val beforeRms = WalkieTalkieCodec.computeNormalizedRms(quietSpeech)
        WalkieTalkieCodec.processMicFrame(
            pcm = quietSpeech,
            micBoost = 2.4f,
            noiseCancelEnabled = true,
            filterState = WalkieTalkieCodec.MicFilterState(),
        )
        val afterRms = WalkieTalkieCodec.computeNormalizedRms(quietSpeech)
        assertTrue("Mic boost should clearly raise quiet speech RMS ($beforeRms -> $afterRms)", afterRms > beforeRms * 1.9f)

        // 2. Soft-knee limiter compresses extreme peaks smoothly without wrapping or exceeding Short bounds
        val limitedHigh = WalkieTalkieCodec.softLimitSample(95_000f)
        val limitedLow = WalkieTalkieCodec.softLimitSample(-95_000f)
        assertTrue("Positive soft-limited peak should stay below hard ceiling, was $limitedHigh", limitedHigh in 26_000..32_600)
        assertTrue("Negative soft-limited peak should mirror symmetrically, was $limitedLow", limitedLow in -32_600..-26_000)

        // 3. Per-user Noise Canceling ON suppresses low-frequency DC rumble + quiet ambient hiss,
        //    whereas OFF preserves raw pickup
        val dcHumWithNc = ShortArray(WalkieTalkieCodec.FRAME_SAMPLES) { 120 }
        val dcHumWithoutNc = ShortArray(WalkieTalkieCodec.FRAME_SAMPLES) { 120 }
        val filterState = WalkieTalkieCodec.MicFilterState()
        repeat(4) {
            dcHumWithNc.fill(120)
            WalkieTalkieCodec.processMicFrame(dcHumWithNc, micBoost = 1.5f, noiseCancelEnabled = true, filterState = filterState)
        }
        WalkieTalkieCodec.processMicFrame(dcHumWithoutNc, micBoost = 1.5f, noiseCancelEnabled = false)

        val avgNc = dcHumWithNc.map { abs(it.toInt()) }.average()
        val avgRaw = dcHumWithoutNc.map { abs(it.toInt()) }.average()
        assertTrue("Noise canceling ON should heavily attenuate DC/rumble ($avgNc vs raw $avgRaw)", avgNc < avgRaw * 0.25)
    }

    @Test
    fun playbackGainScalesLoudspeakerOutputSafelyAndMutesAtZero() {
        val pcm = ShortArray(320) { i ->
            val t = i.toDouble() / WalkieTalkieCodec.SAMPLE_RATE
            (sin(2.0 * PI * 440.0 * t) * 8_000.0).toInt().toShort()
        }
        val boosted = WalkieTalkieCodec.applyPlaybackGain(pcm, voiceVolume = 1.8f)
        val origPeak = pcm.maxOf { abs(it.toInt()) }
        val boostedPeak = boosted.maxOf { abs(it.toInt()) }
        assertTrue("180% Voice Volume should significantly amplify incoming speech ($origPeak -> $boostedPeak)", boostedPeak > origPeak * 1.5)

        val muted = WalkieTalkieCodec.applyPlaybackGain(pcm, voiceVolume = 0f)
        assertEquals(0, muted.maxOf { abs(it.toInt()) })
    }

    @Test
    fun controllerClampsAudioSettingsAndPreservesThemAcrossDetach() {
        val transport = FakeTransport()
        val ctrl = WalkieTalkieController(audioEngine = null, soundManager = null)
        try {
            ctrl.attachCustomTransportForTest(
                customTransport = transport,
                localPlayerId = "p1",
                localDisplayName = "Alice",
                peers = listOf(WalkiePeer("p1", "Alice", isHost = true), WalkiePeer("p2", "Bob")),
            )

            // Out-of-range values clamp cleanly to safe bounds
            ctrl.setVoiceVolume(5.0f)
            ctrl.setMicBoost(0.1f)
            ctrl.setNoiseCancelEnabled(false)
            assertEquals(WalkieUiState.MAX_VOICE_VOLUME, ctrl.uiState.value.voiceVolume, 0.001f)
            assertEquals(WalkieUiState.MIN_MIC_BOOST, ctrl.uiState.value.micBoost, 0.001f)
            assertFalse(ctrl.uiState.value.noiseCancelEnabled)

            // When Host disables voice chat or user leaves room, detachSession resets session
            // while preserving personal audio preferences
            ctrl.detachSession()
            assertFalse(ctrl.uiState.value.isSessionActive)
            assertEquals(WalkieUiState.MAX_VOICE_VOLUME, ctrl.uiState.value.voiceVolume, 0.001f)
            assertEquals(WalkieUiState.MIN_MIC_BOOST, ctrl.uiState.value.micBoost, 0.001f)
            assertFalse(ctrl.uiState.value.noiseCancelEnabled)
        } finally {
            ctrl.release()
        }
    }

    @Test
    fun fast20msVoiceFrameAndBinaryPingPongRoundTripCompactly() {
        // 1. HIGH bitrate profile uses 20ms low-latency framing (320 samples @ 16kHz -> 160 bytes ADPCM)
        assertEquals(WalkieTalkieCodec.FAST_FRAME_DURATION_MS, WalkieBitrateProfile.HIGH.frameDurationMs)
        val pcm20ms = ShortArray(WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES) { i ->
            val t = i.toDouble() / WalkieTalkieCodec.SAMPLE_RATE
            (sin(2.0 * PI * 440.0 * t) * 10_000.0).toInt().toShort()
        }
        val enc = WalkieTalkieCodec.encodeAdpcm(pcm20ms, pcm20ms.size)
        assertEquals(160, enc.payload.size)

        val fastFrame = WalkieVoiceFrame(
            isPrivate = false,
            senderPlayerId = "p1",
            targetPlayerId = null,
            sequence = 99,
            predictor = enc.initialPredictor,
            stepIndex = enc.initialStepIndex,
            adpcmPayload = enc.payload,
            sampleRateHz = WalkieBitrateProfile.HIGH.sampleRateHz,
            frameDurationMs = WalkieBitrateProfile.HIGH.frameDurationMs,
        )
        val raw = WalkieTalkieCodec.serializeFrame(fastFrame)
        val parsed = WalkieTalkieCodec.deserializeFrame(raw)
        assertNotNull(parsed)
        assertEquals(20, parsed!!.frameDurationMs)
        assertEquals(16_000, parsed.sampleRateHz)
        assertEquals(fastFrame, parsed)

        // 2. Binary "WP" Ping/Pong framing is ultra-compact (< 35 bytes) and round-trips accurately
        val pingBytes = WalkieTalkieCodec.serializePingPong(
            isPong = false,
            timestampMs = 1_735_000_123_456L,
            fromPlayerId = "p_guest",
            toPlayerId = "p_host",
        )
        assertTrue("Binary ping packet should be tiny, was ${pingBytes.size} bytes", pingBytes.size < 35)
        assertTrue(WalkieTalkieCodec.isPingPongPayload(pingBytes))
        assertFalse(WalkieTalkieCodec.isVoiceFramePayload(pingBytes))

        val decodedPing = WalkieTalkieCodec.deserializePingPong(pingBytes)
        assertNotNull(decodedPing)
        assertFalse(decodedPing!!.isPong)
        assertEquals(1_735_000_123_456L, decodedPing.timestampMs)
        assertEquals("p_guest", decodedPing.fromPlayerId)
        assertEquals("p_host", decodedPing.toPlayerId)

        val pongBytes = WalkieTalkieCodec.serializePingPong(
            isPong = true,
            timestampMs = decodedPing.timestampMs,
            fromPlayerId = "p_host",
            toPlayerId = decodedPing.fromPlayerId,
        )
        val decodedPong = WalkieTalkieCodec.deserializePingPong(pongBytes)
        assertNotNull(decodedPong)
        assertTrue(decodedPong!!.isPong)
        assertEquals(decodedPing.timestampMs, decodedPong.timestampMs)
        assertEquals("p_host", decodedPong.fromPlayerId)
        assertEquals("p_guest", decodedPong.toPlayerId)
    }

    @Test
    fun nearbyWireGzipCompressionShrinksLargeStatePacketsAndPassesSmallJsonThrough() {
        // Small JSON stays uncompressed
        val smallJson = "{\"type\":\"PING\",\"seq\":1}".toByteArray(Charsets.UTF_8)
        val smallOut = NearbyConnectionsManager.compressWireJsonIfBeneficial(smallJson)
        assertArrayEquals(smallJson, smallOut)
        assertArrayEquals(smallJson, NearbyConnectionsManager.decompressWireJsonIfNeeded(smallOut))

        // Large Chinatown-like JSON state compresses > 5x and restores bit-for-bit identically
        val largeJson = buildString {
            append("{\"type\":\"STATE_SYNC\",\"plots\":[")
            repeat(85) { idx ->
                if (idx > 0) append(',')
                append("{\"id\":$idx,\"block\":\"A\",\"owner\":\"player_1\",\"shopType\":\"RESTAURANT\",\"connected\":true}")
            }
            append("]}")
        }.toByteArray(Charsets.UTF_8)

        val compressed = NearbyConnectionsManager.compressWireJsonIfBeneficial(largeJson)
        assertTrue(
            "Expected >5x compression on large JSON (${largeJson.size} -> ${compressed.size})",
            compressed.size * 5 < largeJson.size,
        )
        val restored = NearbyConnectionsManager.decompressWireJsonIfNeeded(compressed)
        assertNotNull(restored)
        assertArrayEquals(largeJson, restored)
    }

    @Test
    fun zeroAllocCodecHelpersOnlineCapAndRecompositionFreeSpeakerTrackingWork() {
        // 1. Online mode caps bitrate selector to MEDIUM (32 kbps) for faster Firestore uploads
        val optimalHealth = WalkieConnectionHealth(quality = WalkieSignalQuality.EXCELLENT, latencyMs = 20, isStale = false)
        val optimalTel = WalkieDeviceTelemetry(batteryPercent = 95, isCharging = true, isPowerSaveMode = false, linkBandwidthKbps = 80_000)
        val onlinePick = WalkieBitrateSelector.select(
            telemetry = optimalTel,
            health = optimalHealth,
            peerCount = 1,
            currentProfile = WalkieBitrateProfile.HIGH,
            isOnline = true,
        )
        assertEquals(WalkieBitrateProfile.MEDIUM, onlinePick.profile)

        // 2. Repeated incoming voice frames from the same speaker do NOT mutate WalkieUiState reference
        var fakeNow = 20_000L
        val transport = FakeTransport()
        val ctrl = WalkieTalkieController(audioEngine = null, soundManager = null, clockMs = { fakeNow })
        try {
            ctrl.attachCustomTransportForTest(
                customTransport = transport,
                localPlayerId = "p1",
                localDisplayName = "Alice",
                peers = listOf(WalkiePeer("p1", "Alice", isHost = true), WalkiePeer("p2", "Bob")),
            )
            ctrl.handleIncomingFrame(WalkieVoiceFrame(false, "p2", null, 1, 0, 0, byteArrayOf(1, 2, 3), 16_000, 20))
            val stateAfterFirstFrame = ctrl.uiState.value
            assertEquals(1, stateAfterFirstFrame.activeSpeakers.size)

            fakeNow += 20L
            ctrl.handleIncomingFrame(WalkieVoiceFrame(false, "p2", null, 2, 0, 0, byteArrayOf(1, 2, 3), 16_000, 20))
            fakeNow += 20L
            ctrl.handleIncomingFrame(WalkieVoiceFrame(false, "p2", null, 3, 0, 0, byteArrayOf(1, 2, 3), 16_000, 20))

            assertSame(
                "Consecutive frames from an already-active speaker should not emit redundant UI state copies",
                stateAfterFirstFrame,
                ctrl.uiState.value,
            )
        } finally {
            ctrl.release()
        }

        // 3. Zero-allocation downsample & mixer match allocating variants exactly
        val src16k = ShortArray(320) { (it * 37).toShort() }
        val dst8k = ShortArray(160)
        val written = WalkieTalkieCodec.downsample16kTo8kInto(src16k, src16k.size, dst8k)
        assertEquals(160, written)
        assertArrayEquals(WalkieTalkieCodec.downsample16kTo8k(src16k), dst8k)

        val mixDst = ShortArray(160)
        WalkieTalkieCodec.mixPcmFramesInto(listOf(dst8k, dst8k), mixDst, 160)
        WalkieTalkieCodec.applyPlaybackGainInPlace(mixDst, 1.5f, 160)
        val allocMix = WalkieTalkieCodec.applyPlaybackGain(
            WalkieTalkieCodec.mixPcmFrames(listOf(dst8k, dst8k), 160),
            1.5f,
            160,
        )
        assertArrayEquals(allocMix, mixDst)
    }

    @Test
    fun handsFreeLiveMicPersistsAcrossPttReleaseAndClearsOnToggleOrDetach() {
        val transport = FakeTransport()
        val peerA = WalkiePeer("p1", "Alice", avatarId = 1, isHost = true)
        val peerB = WalkiePeer("p2", "Bob", avatarId = 2)
        val ctrl = WalkieTalkieController(audioEngine = null, soundManager = null)
        try {
            ctrl.attachCustomTransportForTest(transport, "p1", "Alice", listOf(peerA, peerB))

            // Enable Hands-Free Live Mic -> latches transmit ON
            ctrl.toggleHandsFreeMic()
            assertTrue(ctrl.uiState.value.isHandsFreeMicOn)
            assertTrue(ctrl.uiState.value.isTransmitting)

            // Regular Push-to-Talk release (force = false) must NOT turn off latched Hands-Free Live Mic
            ctrl.stopTransmit(playRogerBeep = false)
            assertTrue(ctrl.uiState.value.isHandsFreeMicOn)
            assertTrue(ctrl.uiState.value.isTransmitting)

            // Toggling Hands-Free OFF cleanly stops transmission
            ctrl.toggleHandsFreeMic()
            assertFalse(ctrl.uiState.value.isHandsFreeMicOn)
            assertFalse(ctrl.uiState.value.isTransmitting)

            // Detaching session (e.g., direct call hang-up) always resets Hands-Free + transmit
            ctrl.setHandsFreeMic(true)
            assertTrue(ctrl.uiState.value.isHandsFreeMicOn)
            assertTrue(ctrl.uiState.value.isTransmitting)

            ctrl.detachSession()
            assertFalse(ctrl.uiState.value.isSessionActive)
            assertFalse(ctrl.uiState.value.isHandsFreeMicOn)
            assertFalse(ctrl.uiState.value.isTransmitting)
        } finally {
            ctrl.release()
        }
    }

    @Test
    fun callPrivacyPolicyEvaluatorEnforcesTelegramTiersExceptionsDndAndBlockPrecedence() {
        // 1. Default FRIENDS tier allows accepted friends and rejects non-friends
        assertTrue(
            CallPrivacyPolicyEvaluator.canFriendCallUser(
                isBlockedBetween = false,
                isAcceptedFriend = true,
                whoCanCall = CallPrivacyWhoCanCall.FRIENDS,
                exceptionRule = null,
                inMatchDnd = false,
                isUserInMatch = false,
            ),
        )
        assertFalse(
            CallPrivacyPolicyEvaluator.canFriendCallUser(
                isBlockedBetween = false,
                isAcceptedFriend = false,
                whoCanCall = CallPrivacyWhoCanCall.FRIENDS,
                exceptionRule = null,
                inMatchDnd = false,
                isUserInMatch = false,
            ),
        )

        // 2. NOBODY tier rejects ordinary friends, but allows ALWAYS_ALLOW exception
        assertFalse(
            CallPrivacyPolicyEvaluator.canFriendCallUser(
                isBlockedBetween = false,
                isAcceptedFriend = true,
                whoCanCall = CallPrivacyWhoCanCall.NOBODY,
                exceptionRule = null,
                inMatchDnd = false,
                isUserInMatch = false,
            ),
        )
        assertTrue(
            CallPrivacyPolicyEvaluator.canFriendCallUser(
                isBlockedBetween = false,
                isAcceptedFriend = true,
                whoCanCall = CallPrivacyWhoCanCall.NOBODY,
                exceptionRule = CallExceptionRule.ALWAYS_ALLOW,
                inMatchDnd = false,
                isUserInMatch = false,
            ),
        )

        // 3. NEVER_ALLOW (call-ban without blocking) overrides FRIENDS tier
        assertFalse(
            CallPrivacyPolicyEvaluator.canFriendCallUser(
                isBlockedBetween = false,
                isAcceptedFriend = true,
                whoCanCall = CallPrivacyWhoCanCall.FRIENDS,
                exceptionRule = CallExceptionRule.NEVER_ALLOW,
                inMatchDnd = false,
                isUserInMatch = false,
            ),
        )

        // 4. In-Match DND silences calls only when user is actively in a match
        assertFalse(
            CallPrivacyPolicyEvaluator.canFriendCallUser(
                isBlockedBetween = false,
                isAcceptedFriend = true,
                whoCanCall = CallPrivacyWhoCanCall.FRIENDS,
                exceptionRule = CallExceptionRule.ALWAYS_ALLOW,
                inMatchDnd = true,
                isUserInMatch = true,
            ),
        )
        assertTrue(
            CallPrivacyPolicyEvaluator.canFriendCallUser(
                isBlockedBetween = false,
                isAcceptedFriend = true,
                whoCanCall = CallPrivacyWhoCanCall.FRIENDS,
                exceptionRule = null,
                inMatchDnd = true,
                isUserInMatch = false,
            ),
        )

        // 5. Blocking ALWAYS overrides everything, including ALWAYS_ALLOW
        assertFalse(
            CallPrivacyPolicyEvaluator.canFriendCallUser(
                isBlockedBetween = true,
                isAcceptedFriend = true,
                whoCanCall = CallPrivacyWhoCanCall.FRIENDS,
                exceptionRule = CallExceptionRule.ALWAYS_ALLOW,
                inMatchDnd = false,
                isUserInMatch = false,
            ),
        )
    }

    @Test
    fun localNearbyVoiceAlwaysTakesPriorityOverServerTransportsAndMatchesNearbyFriendUid() {
        // 1. Local Nearby (Chinatown or Risk) ALWAYS beats server Direct Call and Online Room
        assertEquals(
            WalkieVoiceSessionTarget.LOCAL_NEARBY_CHINATOWN,
            WalkieSessionPriorityResolver.resolve(
                chinatownLocalActive = true,
                riskLocalActive = false,
                hasActiveDirectOnlineCall = true,
                onlineRoomVoiceActive = true,
            ),
        )
        assertEquals(
            WalkieVoiceSessionTarget.LOCAL_NEARBY_RISK,
            WalkieSessionPriorityResolver.resolve(
                chinatownLocalActive = false,
                riskLocalActive = true,
                hasActiveDirectOnlineCall = true,
                onlineRoomVoiceActive = true,
            ),
        )
        assertEquals(
            WalkieVoiceSessionTarget.LOCAL_NEARBY_POWERGRID,
            WalkieSessionPriorityResolver.resolve(
                chinatownLocalActive = false,
                riskLocalActive = false,
                hasActiveDirectOnlineCall = true,
                onlineRoomVoiceActive = true,
                powerGridLocalActive = true,
            ),
        )

        // 2. When NOT connected locally, direct online calls and online rooms resolve normally
        assertEquals(
            WalkieVoiceSessionTarget.DIRECT_ONLINE_CALL,
            WalkieSessionPriorityResolver.resolve(
                chinatownLocalActive = false,
                riskLocalActive = false,
                hasActiveDirectOnlineCall = true,
                onlineRoomVoiceActive = true,
            ),
        )
        assertEquals(
            WalkieVoiceSessionTarget.ONLINE_ROOM,
            WalkieSessionPriorityResolver.resolve(
                chinatownLocalActive = false,
                riskLocalActive = false,
                hasActiveDirectOnlineCall = false,
                onlineRoomVoiceActive = true,
            ),
        )
        assertEquals(
            WalkieVoiceSessionTarget.NONE,
            WalkieSessionPriorityResolver.resolve(
                chinatownLocalActive = false,
                riskLocalActive = false,
                hasActiveDirectOnlineCall = false,
                onlineRoomVoiceActive = false,
            ),
        )

        // 3. Local Nearby session matches friends by onlineUid so calls stay on local P2P
        val seats = NearbySeatReconciler.upsertLobbySeat(
            currentSeats = emptyList(),
            incomingPlayerId = "local_bob",
            incomingName = "Bob",
            incomingAvatarId = 4,
            maxPlayers = 5,
            incomingOnlineUid = "firebase_uid_bob",
        )
        assertEquals("firebase_uid_bob", seats.single().onlineUid)

        val transport = FakeTransport()
        val ctrl = WalkieTalkieController(audioEngine = null, soundManager = null)
        try {
            ctrl.attachCustomTransportForTest(
                customTransport = transport,
                localPlayerId = "local_alice",
                localDisplayName = "Alice",
                peers = listOf(
                    WalkiePeer("local_alice", "Alice", isHost = true, onlineUid = "firebase_uid_alice"),
                    WalkiePeer("local_bob", "Bob", avatarId = 4, onlineUid = "firebase_uid_bob"),
                ),
            )
            assertEquals(WalkieTransportMode.LOCAL_NEARBY, ctrl.uiState.value.transportMode)
            val matched = ctrl.findLocalPeerForOnlineUid("firebase_uid_bob")
            assertNotNull(matched)
            assertEquals("local_bob", matched!!.playerId)
            assertNull(ctrl.findLocalPeerForOnlineUid("firebase_uid_remote_only"))

            // Requesting private call to matched peer routes strictly through local transport
            ctrl.requestPrivateCall(matched.playerId)
            assertEquals(VoiceSignalType.CALL_REQUEST.name, transport.sentSignals.last().signalType)
            assertEquals("local_bob", transport.sentSignals.last().toPlayerId)
        } finally {
            ctrl.release()
        }
    }
}
