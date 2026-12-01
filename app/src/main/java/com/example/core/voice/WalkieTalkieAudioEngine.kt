package com.example.core.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Process
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Real-time Android voice audio engine for Local Network Walkie-Talkie chat.
 *
 * - Capture: 16 kHz mono 16-bit PCM via [AudioRecord] with hardware Echo Cancellation
 *   & Noise Suppression when supported, dynamically scaling between 16 kHz / 40ms HD (64 kbps),
 *   8 kHz / 40ms Balanced (32 kbps), and 8 kHz / 60ms Eco with VAD silence suppression (~20 kbps).
 * - Playback: Multi-speaker 20ms-slice jitter-buffered PCM mixer feeding a low-latency [AudioTrack],
 *   seamlessly mixing peers transmitting at different bitrate tiers simultaneously.
 */
class WalkieTalkieAudioEngine {

    companion object {
        private const val TAG = "WalkieAudioEngine"
        private const val MAX_QUEUED_SLICES_PER_PEER = 14 // 14 x 20ms = 280ms max jitter buffer
        private const val VAD_SPEECH_RMS_THRESHOLD = 0.065f
        private const val VAD_HANGOVER_FRAMES = 3 // ~180ms tail preservation in 60ms Eco mode
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sequenceCounter = AtomicInteger(0)

    private val captureRunning = AtomicBoolean(false)
    private var captureJob: Job? = null

    private val playbackRunning = AtomicBoolean(false)
    private var playbackJob: Job? = null
    private val peerQueues = ConcurrentHashMap<String, ConcurrentLinkedQueue<ShortArray>>()

    @Volatile
    private var deafened: Boolean = false

    @Volatile
    private var bitrateProfile: WalkieBitrateProfile = WalkieBitrateProfile.HIGH

    fun setBitrateProfile(profile: WalkieBitrateProfile) {
        bitrateProfile = profile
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
        if (!playbackRunning.compareAndSet(false, true)) return
        playbackJob = scope.launch {
            runPlaybackLoop()
        }
    }

    fun stopPlayback() {
        playbackRunning.set(false)
        playbackJob?.cancel()
        playbackJob = null
        peerQueues.clear()
    }

    fun enqueueIncomingFrame(frame: WalkieVoiceFrame) {
        if (deafened || frame.adpcmPayload.isEmpty()) return
        val durationMs = if (frame.frameDurationMs >= WalkieTalkieCodec.LOW_POWER_FRAME_DURATION_MS) {
            WalkieTalkieCodec.LOW_POWER_FRAME_DURATION_MS
        } else {
            WalkieTalkieCodec.FRAME_DURATION_MS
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

        // Slice into uniform 20ms (320-sample) chunks so 40ms and 60ms peers mix seamlessly
        val sliceSize = WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES
        val queue = peerQueues.getOrPut(frame.senderPlayerId) { ConcurrentLinkedQueue() }
        var offset = 0
        while (offset + sliceSize <= pcm16k.size) {
            val slice = ShortArray(sliceSize)
            System.arraycopy(pcm16k, offset, slice, 0, sliceSize)
            while (queue.size >= MAX_QUEUED_SLICES_PER_PEER) {
                queue.poll()
            }
            queue.offer(slice)
            offset += sliceSize
        }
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
        stopCapture()
        if (!captureRunning.compareAndSet(false, true)) return

        captureJob = scope.launch {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            var record: AudioRecord? = null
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
                val bufferSize = maxOf(minBuf, maxFrameSamples * 2 * 4)

                record = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    WalkieTalkieCodec.SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                )
                if (record.state != AudioRecord.STATE_INITIALIZED) {
                    onError("Could not initialize microphone.")
                    return@launch
                }

                val sessionId = record.audioSessionId
                if (AcousticEchoCanceler.isAvailable()) {
                    echoCanceler = runCatching {
                        AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
                    }.getOrNull()
                }
                if (NoiseSuppressor.isAvailable()) {
                    noiseSuppressor = runCatching {
                        NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                    }.getOrNull()
                }

                val pcmBuf = ShortArray(maxFrameSamples)
                var firstFrame = true
                var vadHangoverFrames = VAD_HANGOVER_FRAMES
                record.startRecording()

                while (isActive && captureRunning.get()) {
                    val profile = bitrateProfile
                    val target16kSamples = (WalkieTalkieCodec.SAMPLE_RATE * profile.frameDurationMs / 1000)
                        .coerceAtMost(pcmBuf.size)

                    var offset = 0
                    while (offset < target16kSamples && captureRunning.get() && isActive) {
                        val read = record.read(pcmBuf, offset, target16kSamples - offset)
                        if (read <= 0) break
                        offset += read
                    }
                    if (!captureRunning.get() || offset < 64) break
                    if (offset < target16kSamples) {
                        pcmBuf.fill(0, offset, target16kSamples)
                    }

                    val level = WalkieTalkieCodec.computeNormalizedRms(pcmBuf, target16kSamples)
                    onMicLevel(level)

                    // In LOW_POWER Eco mode, skip transmitting dead silence while preserving speech tails
                    if (profile.enableVadSilenceSuppression) {
                        if (firstFrame || level >= VAD_SPEECH_RMS_THRESHOLD) {
                            vadHangoverFrames = VAD_HANGOVER_FRAMES
                        } else {
                            vadHangoverFrames--
                        }
                        if (!firstFrame && vadHangoverFrames <= 0) {
                            continue
                        }
                    }
                    firstFrame = false

                    val encoded = if (profile.sampleRateHz <= WalkieTalkieCodec.LOW_SAMPLE_RATE) {
                        val pcm8k = WalkieTalkieCodec.downsample16kTo8k(pcmBuf, target16kSamples)
                        WalkieTalkieCodec.encodeAdpcm(pcm8k, pcm8k.size)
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
                captureRunning.set(false)
                onMicLevel(0f)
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

    fun stopCapture() {
        captureRunning.set(false)
        captureJob?.cancel()
        captureJob = null
    }

    private suspend fun runPlaybackLoop() {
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
            val frameBytes = WalkieTalkieCodec.FRAME_SAMPLES * 2
            val bufferSize = maxOf(minBuf, frameBytes * 4)

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(WalkieTalkieCodec.SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) return

            var isPlaying = false
            var idleTicks = 0

            while (playbackRunning.get()) {
                val activeFrames = mutableListOf<ShortArray>()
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
                    if (!isPlaying) {
                        runCatching { track.play() }
                        isPlaying = true
                    }
                    val mixed = WalkieTalkieCodec.mixPcmFrames(activeFrames, WalkieTalkieCodec.PLAYBACK_SLICE_SAMPLES)
                    track.write(mixed, 0, mixed.size, AudioTrack.WRITE_BLOCKING)
                } else {
                    idleTicks++
                    if (isPlaying && idleTicks > 25) {
                        runCatching {
                            track.pause()
                            track.flush()
                        }
                        isPlaying = false
                    }
                    delay(12L)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio playback loop stopped: ${e.message}")
        } finally {
            playbackRunning.set(false)
            runCatching {
                if (track?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            }
            runCatching { track?.release() }
        }
    }

    fun release() {
        stopCapture()
        stopPlayback()
        scope.cancel()
    }
}
