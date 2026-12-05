package com.example.core.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Process
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Real-time Android voice audio engine for Local Network & Online Walkie-Talkie chat.
 *
 * - Capture: 16 kHz mono 16-bit PCM via [AudioRecord] using tabletop-friendly
 *   `VOICE_RECOGNITION` (with `MIC` fallback) so Android doesn't hijack speaker routing
 *   or crush distant speech. Supports hardware AGC, optional per-user Noise Canceling
 *   (hardware NS/AEC + software 110 Hz high-pass & gentle noise expander), gentle DTX
 *   silence suppression, user Mic Boost with soft-knee anti-clipping limiter, and
 *   adaptive bitrate tiers (20ms 64 kbps HD / 40ms 32 kbps Balanced / 60ms 20 kbps Eco).
 * - Playback: Event-driven, zero-idle-CPU multi-speaker 20ms-slice jitter-buffered PCM
 *   mixer feeding a low-latency [AudioTrack] configured with `USAGE_MEDIA` +
 *   `CONTENT_TYPE_SPEECH`. Automatically recovers from `ERROR_DEAD_OBJECT` route changes.
 */
class WalkieTalkieAudioEngine {

    companion object {
        private const val TAG = "WalkieAudioEngine"
        private const val MAX_QUEUED_SLICES_LOCAL_FAST = 6 // 120ms ceiling for snappy local voice
        private const val MAX_QUEUED_SLICES_BUFFERED = 24 // 480ms ceiling for online jitter tolerance
        private const val MIN_PREROLL_LOCAL_FAST = 1 // 20ms instant playback start on local HD
        private const val MIN_PREROLL_BUFFERED = 2 // 40ms pre-roll on online / slower links
        private const val IDLE_DRAIN_SILENCE_SLICES = 2
        private const val IDLE_PAUSE_TICKS = 28 // ~340ms quiet tail before parking track at 0% CPU
        private const val VAD_ECO_RMS_THRESHOLD = 0.032f
        private const val VAD_GENTLE_DTX_RMS_THRESHOLD = 0.016f
        private const val VAD_HANGOVER_MS = 360
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sequenceCounter = AtomicInteger(0)

    private val captureGeneration = AtomicInteger(0)
    private val captureLock = Any()
    private var captureJob: Job? = null

    private val playbackRunning = AtomicBoolean(false)
    private val playbackGeneration = AtomicInteger(0)
    private val playbackLock = Any()
    private var playbackJob: Job? = null
    private val peerQueues = ConcurrentHashMap<String, ConcurrentLinkedQueue<ShortArray>>()
    private val playbackWakeSignal = Channel<Unit>(Channel.CONFLATED)

    @Volatile
    private var deafened: Boolean = false

    @Volatile
    private var onlineMode: Boolean = false

    @Volatile
    private var bitrateProfile: WalkieBitrateProfile = WalkieBitrateProfile.HIGH

    @Volatile
    private var voiceVolume: Float = WalkieUiState.DEFAULT_VOICE_VOLUME

    @Volatile
    private var micBoost: Float = WalkieUiState.DEFAULT_MIC_BOOST

    @Volatile
    private var noiseCancelEnabled: Boolean = WalkieUiState.DEFAULT_NOISE_CANCEL_ENABLED

    fun setOnlineMode(isOnline: Boolean) {
        onlineMode = isOnline
    }

    fun setBitrateProfile(profile: WalkieBitrateProfile) {
        bitrateProfile = profile
    }

    fun setVoiceVolume(volume: Float) {
        voiceVolume = volume.coerceIn(WalkieUiState.MIN_VOICE_VOLUME, WalkieUiState.MAX_VOICE_VOLUME)
    }

    fun setMicBoost(boost: Float) {
        micBoost = boost.coerceIn(WalkieUiState.MIN_MIC_BOOST, WalkieUiState.MAX_MIC_BOOST)
    }

    fun setNoiseCancelEnabled(enabled: Boolean) {
        noiseCancelEnabled = enabled
    }

    fun setDeafened(isDeafened: Boolean) {
        deafened = isDeafened
        if (isDeafened) {
            peerQueues.clear()
        }
    }

    fun clearPeerBuffer(peerId: String) {
        peerQueues.remove(peerId)
    }

    fun clearAllBuffers() {
        peerQueues.clear()
    }

    fun ensurePlaybackStarted() {
        synchronized(playbackLock) {
            if (playbackJob?.isActive == true && playbackRunning.get()) return
            val prevJob = playbackJob
            val myGen = playbackGeneration.incrementAndGet()
            playbackRunning.set(true)
            playbackJob = scope.launch {
                runCatching { prevJob?.cancelAndJoin() }
                if (!isActive || playbackGeneration.get() != myGen) return@launch
                runPlaybackLoop(myGen)
            }
        }
    }

    fun stopPlayback() {
        synchronized(playbackLock) {
            playbackGeneration.incrementAndGet()
            playbackRunning.set(false)
            playbackJob?.cancel()
            playbackJob = null
            peerQueues.clear()
        }
    }

    fun enqueueIncomingFrame(frame: WalkieVoiceFrame) {
        if (deafened || frame.adpcmPayload.isEmpty()) return
        val durationMs = when {
            frame.frameDurationMs >= WalkieTalkieCodec.LOW_POWER_FRAME_DURATION_MS ->
                WalkieTalkieCodec.LOW_POWER_FRAME_DURATION_MS
            frame.frameDurationMs <= WalkieTalkieCodec.FAST_FRAME_DURATION_MS ->
                WalkieTalkieCodec.FAST_FRAME_DURATION_MS
            else -> WalkieTalkieCodec.FRAME_DURATION_MS
        }
        val rateHz = if (frame.sampleRateHz <= WalkieTalkieCodec.LOW_SAMPLE_RATE) {
            WalkieTalkieCodec.LOW_SAMPLE_RATE
        } else {
            WalkieTalkieCodec.SAMPLE_RATE
        }
        val expectedDecodedSamples = rateHz * durationMs / 1000
        val decoded = WalkieTalkieCodec.decodeAdpcm(
            initialPredictor = frame.predictor,
            initialStepIndex = frame.stepIndex,
            adpcm = frame.adpcmPayload,
            expectedSamples = expectedDecodedSamples,
        )
        val target16kSamples = WalkieTalkieCodec.SAMPLE_RATE * durationMs / 1000
        val pcm16k = if (rateHz <= WalkieTalkieCodec.LOW_SAMPLE_RATE) {
            WalkieTalkieCodec.upsample8kTo16k(decoded, target16kSamples)
        } else {
            decoded
        }

        val maxQueued = if (!onlineMode && bitrateProfile == WalkieBitrateProfile.HIGH) {
            MAX_QUEUED_SLICES_LOCAL_FAST
        } else {
            MAX_QUEUED_SLICES_BUFFERED
        }

        // Slice into uniform 20ms (320-sample) chunks so 20ms, 40ms & 60ms peers mix seamlessly
        val sliceSize = WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES
        val queue = peerQueues.getOrPut(frame.senderPlayerId) { ConcurrentLinkedQueue() }
        if (pcm16k.size == sliceSize) {
            // Fast path: 20ms 16kHz frame fits one playback slice directly with zero extra copy
            while (queue.size >= maxQueued) {
                queue.poll()
            }
            queue.offer(pcm16k)
        } else {
            var offset = 0
            while (offset + sliceSize <= pcm16k.size) {
                val slice = ShortArray(sliceSize)
                System.arraycopy(pcm16k, offset, slice, 0, sliceSize)
                while (queue.size >= maxQueued) {
                    queue.poll()
                }
                queue.offer(slice)
                offset += sliceSize
            }
        }

        // Wake the playback loop immediately (sub-millisecond latency from zero-CPU idle sleep)
        playbackWakeSignal.trySend(Unit)

        // Self-heal: if playback loop previously exited or wasn't running yet, restart immediately
        if (!playbackRunning.get()) {
            ensurePlaybackStarted()
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(bufferSize: Int): AudioRecord? {
        val preferredSources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        for (source in preferredSources) {
            val candidate = runCatching {
                AudioRecord(
                    source,
                    WalkieTalkieCodec.SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                )
            }.getOrNull()
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                return candidate
            }
            runCatching { candidate?.release() }
        }
        return null
    }

    @SuppressLint("MissingPermission")
    fun startCapture(
        senderPlayerId: String,
        isPrivate: Boolean,
        targetPlayerId: String?,
        onMicLevel: (Float) -> Unit,
        onFrameReady: (WalkieVoiceFrame) -> Unit,
        onError: (String) -> Unit,
    ) {
        synchronized(captureLock) {
            val prevJob = captureJob
            val myGen = captureGeneration.incrementAndGet()

            captureJob = scope.launch {
                runCatching { prevJob?.cancelAndJoin() }
                if (!isActive || captureGeneration.get() != myGen) return@launch

                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
                var record: AudioRecord? = null
                var agc: AutomaticGainControl? = null
                var echoCanceler: AcousticEchoCanceler? = null
                var noiseSuppressor: NoiseSuppressor? = null

                try {
                    val minBuf = AudioRecord.getMinBufferSize(
                        WalkieTalkieCodec.SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    )
                    if (minBuf == AudioRecord.ERROR || minBuf == AudioRecord.ERROR_BAD_VALUE) {
                        onError("Microphone hardware unavailable on this device.")
                        return@launch
                    }
                    val maxFrameSamples = WalkieTalkieCodec.SAMPLE_RATE * WalkieTalkieCodec.LOW_POWER_FRAME_DURATION_MS / 1000
                    // Tighter 2x max-frame ring buffer trims capture HAL latency while staying glitch-free
                    val bufferSize = maxOf(minBuf, maxFrameSamples * 2 * 2)

                    record = createAudioRecord(bufferSize)
                    if (record == null) {
                        onError("Could not initialize microphone.")
                        return@launch
                    }

                    val sessionId = record.audioSessionId
                    var appliedNoiseCancel = noiseCancelEnabled

                    if (AutomaticGainControl.isAvailable()) {
                        agc = runCatching {
                            AutomaticGainControl.create(sessionId)?.apply { enabled = true }
                        }.getOrNull()
                    }
                    if (AcousticEchoCanceler.isAvailable()) {
                        echoCanceler = runCatching {
                            AcousticEchoCanceler.create(sessionId)?.apply { enabled = appliedNoiseCancel }
                        }.getOrNull()
                    }
                    if (NoiseSuppressor.isAvailable()) {
                        noiseSuppressor = runCatching {
                            NoiseSuppressor.create(sessionId)?.apply { enabled = appliedNoiseCancel }
                        }.getOrNull()
                    }

                    val pcmBuf = ShortArray(maxFrameSamples)
                    val pcm8kBuf = ShortArray(maxFrameSamples / 2)
                    val micFilterState = WalkieTalkieCodec.MicFilterState()
                    var sentInitialFrames = 0
                    var vadHangoverFrames = 4
                    record.startRecording()

                    while (isActive && captureGeneration.get() == myGen) {
                        val profile = bitrateProfile
                        val target16kSamples = (WalkieTalkieCodec.SAMPLE_RATE * profile.frameDurationMs / 1000)
                            .coerceAtMost(pcmBuf.size)

                        val desiredNoiseCancel = noiseCancelEnabled
                        if (desiredNoiseCancel != appliedNoiseCancel) {
                            appliedNoiseCancel = desiredNoiseCancel
                            runCatching { noiseSuppressor?.enabled = desiredNoiseCancel }
                            runCatching { echoCanceler?.enabled = desiredNoiseCancel }
                            micFilterState.reset()
                        }

                        var offset = 0
                        while (offset < target16kSamples && captureGeneration.get() == myGen && isActive) {
                            val read = record.read(pcmBuf, offset, target16kSamples - offset)
                            if (read <= 0) break
                            offset += read
                        }
                        if (captureGeneration.get() != myGen || offset < 64) break
                        if (offset < target16kSamples) {
                            pcmBuf.fill(0, offset, target16kSamples)
                        }

                        // Apply tabletop noise-canceling filter + user Mic Boost + soft-knee limiter BEFORE RMS/VAD
                        WalkieTalkieCodec.processMicFrame(
                            pcm = pcmBuf,
                            sampleCount = target16kSamples,
                            micBoost = micBoost,
                            noiseCancelEnabled = desiredNoiseCancel,
                            filterState = micFilterState,
                        )

                        val level = WalkieTalkieCodec.computeNormalizedRms(pcmBuf, target16kSamples)
                        onMicLevel(level)

                        // Adaptive DTX / silence suppression: aggressive in Eco mode, gentle in HD/Balanced
                        // when Noise Canceling is on — saves ~40-60% radio airtime during pauses in speech
                        val useVad = profile.enableVadSilenceSuppression || desiredNoiseCancel
                        if (useVad) {
                            val threshold = if (profile.enableVadSilenceSuppression) {
                                VAD_ECO_RMS_THRESHOLD
                            } else {
                                VAD_GENTLE_DTX_RMS_THRESHOLD
                            }
                            val hangoverTarget = (VAD_HANGOVER_MS / profile.frameDurationMs).coerceAtLeast(4)
                            if (sentInitialFrames < 2 || level >= threshold) {
                                vadHangoverFrames = hangoverTarget
                            } else {
                                vadHangoverFrames--
                            }
                            if (sentInitialFrames >= 2 && vadHangoverFrames <= 0) {
                                continue
                            }
                        }
                        sentInitialFrames++

                        val encoded = if (profile.sampleRateHz <= WalkieTalkieCodec.LOW_SAMPLE_RATE) {
                            val count8k = WalkieTalkieCodec.downsample16kTo8kInto(pcmBuf, target16kSamples, pcm8kBuf)
                            WalkieTalkieCodec.encodeAdpcm(pcm8kBuf, count8k)
                        } else {
                            WalkieTalkieCodec.encodeAdpcm(pcmBuf, target16kSamples)
                        }

                        val frame = WalkieVoiceFrame(
                            isPrivate = isPrivate,
                            senderPlayerId = senderPlayerId,
                            targetPlayerId = targetPlayerId,
                            sequence = sequenceCounter.incrementAndGet(),
                            predictor = encoded.initialPredictor,
                            stepIndex = encoded.initialStepIndex,
                            adpcmPayload = encoded.payload,
                            sampleRateHz = profile.sampleRateHz,
                            frameDurationMs = profile.frameDurationMs,
                        )
                        onFrameReady(frame)
                    }
                } catch (sec: SecurityException) {
                    Log.w(TAG, "Missing RECORD_AUDIO permission: ${sec.message}")
                    onError("Microphone permission is required for Push-to-Talk.")
                } catch (e: Exception) {
                    Log.w(TAG, "Audio capture stopped: ${e.message}")
                } finally {
                    if (captureGeneration.get() == myGen) {
                        onMicLevel(0f)
                    }
                    runCatching { agc?.release() }
                    runCatching { echoCanceler?.release() }
                    runCatching { noiseSuppressor?.release() }
                    runCatching {
                        if (record?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                            record.stop()
                        }
                    }
                    runCatching { record?.release() }
                }
            }
        }
    }

    fun stopCapture() {
        synchronized(captureLock) {
            captureGeneration.incrementAndGet()
            captureJob?.cancel()
            captureJob = null
        }
    }

    /**
     * Builds a loudspeaker-default, auto-headphone-switching [AudioTrack] using `USAGE_MEDIA`
     * + `CONTENT_TYPE_SPEECH` so incoming friends play loudly on speaker by default, respond
     * to normal media volume buttons, and switch automatically to wired/USB-C/Bluetooth headsets.
     */
    private fun createPlaybackTrack(bufferSize: Int): AudioTrack? {
        return runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(WalkieTalkieCodec.SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .build()

            val builder = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            }
            val track = builder.build()
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track.release() }
                null
            } else {
                runCatching { track.setVolume(AudioTrack.getMaxVolume()) }
                track
            }
        }.getOrNull()
    }

    private fun releaseTrackQuietly(track: AudioTrack?) {
        if (track == null) return
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
        }
        runCatching { track.release() }
    }

    private suspend fun runPlaybackLoop(myGen: Int) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                WalkieTalkieCodec.SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minBuf == AudioTrack.ERROR || minBuf == AudioTrack.ERROR_BAD_VALUE) {
                return
            }
            // 3 x 20ms = 60ms low-latency output buffer (down from 160ms)
            val sliceBytes = WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES * 2
            val bufferSize = maxOf(minBuf, sliceBytes * 3)

            track = createPlaybackTrack(bufferSize)
            val silenceSlice = ShortArray(WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES)
            val mixBuffer = ShortArray(WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES)
            val activeFrames = ArrayList<ShortArray>(6)

            var isPlaying = false
            var idleTicks = 0
            var preRollWaitTicks = 0

            while (playbackRunning.get() && playbackGeneration.get() == myGen) {
                val minPreroll = if (!onlineMode && bitrateProfile == WalkieBitrateProfile.HIGH) {
                    MIN_PREROLL_LOCAL_FAST
                } else {
                    MIN_PREROLL_BUFFERED
                }

                // When starting a fresh speech burst from idle, optionally wait 1 short tick on
                // buffered/online links; local HD (minPreroll = 1) starts playback immediately.
                if (!isPlaying && !deafened && minPreroll > 1) {
                    val hasAny = peerQueues.values.any { it.isNotEmpty() }
                    val hasPreRoll = peerQueues.values.any { it.size >= minPreroll }
                    if (hasAny && !hasPreRoll && preRollWaitTicks < 2) {
                        preRollWaitTicks++
                        withTimeoutOrNull(10L) { playbackWakeSignal.receive() }
                        continue
                    }
                    preRollWaitTicks = 0
                }

                activeFrames.clear()
                if (!deafened) {
                    val iterator = peerQueues.entries.iterator()
                    while (iterator.hasNext()) {
                        val entry = iterator.next()
                        val frame = entry.value.poll()
                        if (frame != null) {
                            activeFrames.add(frame)
                        }
                    }
                }

                if (activeFrames.isNotEmpty()) {
                    idleTicks = 0
                    if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                        releaseTrackQuietly(track)
                        track = createPlaybackTrack(bufferSize)
                        isPlaying = false
                    }
                    val activeTrack = track
                    if (activeTrack == null) {
                        delay(40L)
                        continue
                    }

                    if (!isPlaying || activeTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        val started = runCatching {
                            activeTrack.play()
                            activeTrack.playState == AudioTrack.PLAYSTATE_PLAYING
                        }.getOrDefault(false)
                        if (!started) {
                            Log.w(TAG, "AudioTrack failed to start; recreating track")
                            releaseTrackQuietly(activeTrack)
                            track = createPlaybackTrack(bufferSize)
                            isPlaying = false
                            track?.let { fresh ->
                                runCatching {
                                    fresh.play()
                                    isPlaying = fresh.playState == AudioTrack.PLAYSTATE_PLAYING
                                }
                            }
                        } else {
                            isPlaying = true
                        }
                    }

                    // Zero-allocation mixing + in-place gain directly into mixBuffer
                    WalkieTalkieCodec.mixPcmFramesInto(
                        activeFrames,
                        mixBuffer,
                        WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES,
                    )
                    WalkieTalkieCodec.applyPlaybackGainInPlace(
                        mixBuffer,
                        voiceVolume,
                        WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES,
                    )

                    val currentTrack = track
                    if (currentTrack != null) {
                        val written = runCatching {
                            currentTrack.write(mixBuffer, 0, mixBuffer.size, AudioTrack.WRITE_BLOCKING)
                        }.getOrDefault(AudioTrack.ERROR_DEAD_OBJECT)

                        if (written < 0) {
                            // Self-heal route-change / Bluetooth / audio-focus track invalidation immediately
                            Log.w(TAG, "AudioTrack write error ($written); recreating playback track")
                            releaseTrackQuietly(currentTrack)
                            val recovered = createPlaybackTrack(bufferSize)
                            track = recovered
                            isPlaying = false
                            if (recovered != null) {
                                runCatching {
                                    recovered.play()
                                    isPlaying = recovered.playState == AudioTrack.PLAYSTATE_PLAYING
                                    recovered.write(mixBuffer, 0, mixBuffer.size, AudioTrack.WRITE_BLOCKING)
                                }
                            }
                        }
                    }
                } else {
                    idleTicks++
                    if (isPlaying) {
                        if (idleTicks <= IDLE_DRAIN_SILENCE_SLICES) {
                            // Smooth trailing silence drains DMA cleanly without pops or premature stalls
                            track?.let { t ->
                                val w = runCatching {
                                    t.write(silenceSlice, 0, silenceSlice.size, AudioTrack.WRITE_BLOCKING)
                                }.getOrDefault(-1)
                                if (w < 0) {
                                    releaseTrackQuietly(t)
                                    track = null
                                    isPlaying = false
                                }
                            }
                        } else if (idleTicks >= IDLE_PAUSE_TICKS) {
                            runCatching { track?.pause() }
                            isPlaying = false
                            preRollWaitTicks = 0
                        }
                        if (isPlaying) {
                            // Wake immediately if the next slice arrives early, otherwise tick at 12ms
                            withTimeoutOrNull(12L) { playbackWakeSignal.receive() }
                        }
                    } else {
                        // Completely idle & paused: suspend at 0% CPU until the next voice packet arrives
                        val hasPending = !deafened && peerQueues.values.any { it.isNotEmpty() }
                        if (!hasPending) {
                            playbackWakeSignal.receive()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio playback loop stopped: ${e.message}")
        } finally {
            if (playbackGeneration.get() == myGen) {
                playbackRunning.set(false)
            }
            releaseTrackQuietly(track)
        }
    }

    fun release() {
        stopCapture()
        stopPlayback()
        scope.cancel()
    }
}
