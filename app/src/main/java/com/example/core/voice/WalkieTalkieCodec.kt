package com.example.core.voice

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Binary voice audio frame transmitted over Nearby Connections `Payload.Type.BYTES`.
 * Uses a 2-byte `"WT"` magic prefix so voice frames bypass JSON serialization completely
 * for ultra-low latency and minimal allocations.
 */
data class WalkieVoiceFrame(
    val isPrivate: Boolean,
    val senderPlayerId: String,
    val targetPlayerId: String?, // non-null when isPrivate == true
    val sequence: Int,
    val predictor: Short,
    val stepIndex: Int,
    val adpcmPayload: ByteArray,
    val sampleRateHz: Int = WalkieTalkieCodec.SAMPLE_RATE,
    val frameDurationMs: Int = WalkieTalkieCodec.FRAME_DURATION_MS,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is WalkieVoiceFrame) return false
        return isPrivate == other.isPrivate &&
            senderPlayerId == other.senderPlayerId &&
            targetPlayerId == other.targetPlayerId &&
            sequence == other.sequence &&
            predictor == other.predictor &&
            stepIndex == other.stepIndex &&
            sampleRateHz == other.sampleRateHz &&
            frameDurationMs == other.frameDurationMs &&
            adpcmPayload.contentEquals(other.adpcmPayload)
    }

    override fun hashCode(): Int {
        var result = isPrivate.hashCode()
        result = 31 * result + senderPlayerId.hashCode()
        result = 31 * result + (targetPlayerId?.hashCode() ?: 0)
        result = 31 * result + sequence
        result = 31 * result + predictor
        result = 31 * result + stepIndex
        result = 31 * result + sampleRateHz
        result = 31 * result + frameDurationMs
        result = 31 * result + adpcmPayload.contentHashCode()
        return result
    }
}

/**
 * Pure Kotlin 4:1 IMA-ADPCM voice codec, binary wire framing, RMS level meter,
 * and multi-speaker PCM audio mixer for Local Network Walkie-Talkie chat.
 *
 * 16 kHz mono 16-bit PCM (640 samples = 40ms frame = 1280 bytes raw) compresses
 * cleanly to ~320 bytes per packet (~8 KB/s per speaker) so multiple simultaneous
 * speakers run effortlessly over Bluetooth / Wi-Fi Direct / LAN Nearby links.
 */
object WalkieTalkieCodec {

    const val SAMPLE_RATE = 16_000
    const val LOW_SAMPLE_RATE = 8_000
    const val FRAME_DURATION_MS = 40
    const val LOW_POWER_FRAME_DURATION_MS = 60
    const val FRAME_SAMPLES = SAMPLE_RATE * FRAME_DURATION_MS / 1000 // 640 samples
    const val PLAYBACK_SLICE_SAMPLES = SAMPLE_RATE * 20 / 1000 // 320 samples (20ms GCD of 40ms & 60ms)

    private const val MAGIC_0: Byte = 0x57 // 'W'
    private const val MAGIC_1: Byte = 0x54 // 'T'
    private const val FLAG_PRIVATE: Int = 0x01
    private const val FLAG_RATE_8KHZ: Int = 0x02
    private const val FLAG_FRAME_60MS: Int = 0x04

    private val INDEX_TABLE = intArrayOf(
        -1, -1, -1, -1, 2, 4, 6, 8,
        -1, -1, -1, -1, 2, 4, 6, 8,
    )

    private val STEP_TABLE = intArrayOf(
        7, 8, 9, 10, 11, 12, 13, 14, 16, 17,
        19, 21, 23, 25, 28, 31, 34, 37, 41, 45,
        50, 55, 60, 66, 73, 80, 88, 97, 107, 118,
        130, 143, 157, 173, 190, 209, 230, 253, 279, 307,
        337, 371, 408, 449, 494, 544, 598, 658, 724, 796,
        876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
        2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358,
        5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
        15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767,
    )

    data class AdpcmEncodedBlock(
        val initialPredictor: Short,
        val initialStepIndex: Int,
        val payload: ByteArray,
    )

    /**
     * Self-contained block IMA-ADPCM encoding: every 40ms packet carries its own
     * initial predictor + stepIndex so a dropped packet never corrupts subsequent frames.
     */
    fun encodeAdpcm(pcm: ShortArray, sampleCount: Int = pcm.size): AdpcmEncodedBlock {
        if (sampleCount <= 0) {
            return AdpcmEncodedBlock(0, 0, ByteArray(0))
        }
        val firstSample = pcm[0]
        var predictor = firstSample.toInt()
        var stepIndex = 0
        val remaining = sampleCount - 1
        val outLen = (remaining + 1) / 2
        val out = ByteArray(outLen)

        var outIdx = 0
        var lowNibble = true
        var currentByte = 0

        for (i in 1 until sampleCount) {
            val sample = pcm[i].toInt()
            var diff = sample - predictor
            var nibble = 0
            if (diff < 0) {
                nibble = 8
                diff = -diff
            }
            val step = STEP_TABLE[stepIndex]
            var delta = step shr 3
            if (diff >= step) {
                nibble = nibble or 4
                diff -= step
                delta += step
            }
            val halfStep = step shr 1
            if (diff >= halfStep) {
                nibble = nibble or 2
                diff -= halfStep
                delta += halfStep
            }
            val quarterStep = step shr 2
            if (diff >= quarterStep) {
                nibble = nibble or 1
                delta += quarterStep
            }

            predictor = if ((nibble and 8) != 0) predictor - delta else predictor + delta
            predictor = predictor.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())

            stepIndex = (stepIndex + INDEX_TABLE[nibble]).coerceIn(0, STEP_TABLE.lastIndex)

            if (lowNibble) {
                currentByte = nibble and 0x0F
                lowNibble = false
            } else {
                out[outIdx++] = (currentByte or ((nibble and 0x0F) shl 4)).toByte()
                lowNibble = true
            }
        }
        if (!lowNibble && outIdx < outLen) {
            out[outIdx] = currentByte.toByte()
        }

        return AdpcmEncodedBlock(
            initialPredictor = firstSample,
            initialStepIndex = 0,
            payload = out,
        )
    }

    fun decodeAdpcm(
        initialPredictor: Short,
        initialStepIndex: Int,
        adpcm: ByteArray,
        expectedSamples: Int = FRAME_SAMPLES,
    ): ShortArray {
        if (expectedSamples <= 0) return ShortArray(0)
        val out = ShortArray(expectedSamples)
        out[0] = initialPredictor
        var predictor = initialPredictor.toInt()
        var stepIndex = initialStepIndex.coerceIn(0, STEP_TABLE.lastIndex)

        var outPos = 1
        for (b in adpcm) {
            val byteVal = b.toInt() and 0xFF
            for (shift in 0..4 step 4) {
                if (outPos >= expectedSamples) return out
                val nibble = (byteVal ushr shift) and 0x0F
                val step = STEP_TABLE[stepIndex]
                var delta = step shr 3
                if ((nibble and 4) != 0) delta += step
                if ((nibble and 2) != 0) delta += step shr 1
                if ((nibble and 1) != 0) delta += step shr 2

                predictor = if ((nibble and 8) != 0) predictor - delta else predictor + delta
                predictor = predictor.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                stepIndex = (stepIndex + INDEX_TABLE[nibble]).coerceIn(0, STEP_TABLE.lastIndex)
                out[outPos++] = predictor.toShort()
            }
        }
        return out
    }

    fun isVoiceFramePayload(bytes: ByteArray): Boolean =
        bytes.size >= 10 && bytes[0] == MAGIC_0 && bytes[1] == MAGIC_1

    fun serializeFrame(frame: WalkieVoiceFrame): ByteArray {
        val senderBytes = frame.senderPlayerId.toByteArray(StandardCharsets.UTF_8).take(120).toByteArray()
        val targetBytes = (frame.targetPlayerId ?: "").toByteArray(StandardCharsets.UTF_8).take(120).toByteArray()
        val totalLen = 2 + 1 + 1 + senderBytes.size + 1 + targetBytes.size + 2 + 2 + 1 + frame.adpcmPayload.size
        val buf = ByteBuffer.allocate(totalLen)
        buf.put(MAGIC_0)
        buf.put(MAGIC_1)
        var flags = 0
        if (frame.isPrivate) flags = flags or FLAG_PRIVATE
        if (frame.sampleRateHz <= LOW_SAMPLE_RATE) flags = flags or FLAG_RATE_8KHZ
        if (frame.frameDurationMs >= LOW_POWER_FRAME_DURATION_MS) flags = flags or FLAG_FRAME_60MS
        buf.put(flags.toByte())
        buf.put(senderBytes.size.toByte())
        buf.put(senderBytes)
        buf.put(targetBytes.size.toByte())
        buf.put(targetBytes)
        buf.putShort((frame.sequence and 0xFFFF).toShort())
        buf.putShort(frame.predictor)
        buf.put(frame.stepIndex.coerceIn(0, 88).toByte())
        buf.put(frame.adpcmPayload)
        return buf.array()
    }

    fun deserializeFrame(bytes: ByteArray): WalkieVoiceFrame? {
        if (!isVoiceFramePayload(bytes)) return null
        return runCatching {
            val buf = ByteBuffer.wrap(bytes)
            buf.get() // MAGIC_0
            buf.get() // MAGIC_1
            val flags = buf.get().toInt() and 0xFF
            val senderLen = buf.get().toInt() and 0xFF
            if (buf.remaining() < senderLen + 1) return null
            val senderBytes = ByteArray(senderLen)
            buf.get(senderBytes)
            val targetLen = buf.get().toInt() and 0xFF
            if (buf.remaining() < targetLen + 5) return null
            val targetBytes = ByteArray(targetLen)
            buf.get(targetBytes)
            val seq = buf.short.toInt() and 0xFFFF
            val predictor = buf.short
            val stepIndex = buf.get().toInt() and 0xFF
            val adpcm = ByteArray(buf.remaining())
            buf.get(adpcm)

            val senderId = String(senderBytes, StandardCharsets.UTF_8)
            val targetId = if (targetLen == 0) null else String(targetBytes, StandardCharsets.UTF_8)
            val isPrivate = (flags and FLAG_PRIVATE) != 0
            val sampleRateHz = if ((flags and FLAG_RATE_8KHZ) != 0) LOW_SAMPLE_RATE else SAMPLE_RATE
            val frameDurationMs = if ((flags and FLAG_FRAME_60MS) != 0) LOW_POWER_FRAME_DURATION_MS else FRAME_DURATION_MS
            WalkieVoiceFrame(
                isPrivate = isPrivate,
                senderPlayerId = senderId,
                targetPlayerId = targetId,
                sequence = seq,
                predictor = predictor,
                stepIndex = stepIndex,
                adpcmPayload = adpcm,
                sampleRateHz = sampleRateHz,
                frameDurationMs = frameDurationMs,
            )
        }.getOrNull()
    }

    /**
     * Anti-aliased 2:1 box-filter downsample from 16 kHz PCM to 8 kHz PCM for MEDIUM & LOW_POWER tiers.
     */
    fun downsample16kTo8k(pcm16k: ShortArray, sampleCount: Int = pcm16k.size): ShortArray {
        val outLen = sampleCount / 2
        val out = ShortArray(outLen)
        for (i in 0 until outLen) {
            val s0 = pcm16k[i * 2].toInt()
            val s1 = pcm16k[i * 2 + 1].toInt()
            out[i] = ((s0 + s1) / 2).toShort()
        }
        return out
    }

    /**
     * Smooth linear-interpolation 1:2 upsample from 8 kHz PCM back into the 16 kHz playback mixer.
     */
    fun upsample8kTo16k(pcm8k: ShortArray, targetSamples: Int = pcm8k.size * 2): ShortArray {
        if (pcm8k.isEmpty() || targetSamples <= 0) return ShortArray(0)
        val out = ShortArray(targetSamples)
        val lastIdx = pcm8k.lastIndex
        for (i in pcm8k.indices) {
            val outIdx = i * 2
            if (outIdx >= targetSamples) break
            val cur = pcm8k[i].toInt()
            val next = pcm8k[minOf(i + 1, lastIdx)].toInt()
            out[outIdx] = cur.toShort()
            if (outIdx + 1 < targetSamples) {
                out[outIdx + 1] = ((cur + next) / 2).toShort()
            }
        }
        return out
    }

    /**
     * Computes a smooth normalized `0f..1f` voice amplitude for the glowing PTT halo ring.
     */
    fun computeNormalizedRms(pcm: ShortArray, sampleCount: Int = pcm.size): Float {
        if (sampleCount <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until sampleCount) {
            val v = pcm[i].toDouble() / 32768.0
            sumSq += v * v
        }
        val rms = sqrt(sumSq / sampleCount)
        // Speech RMS typically sits in 0.02..0.28; boost gently so normal speech animates vividly
        return (rms.toFloat() * 4.2f).coerceIn(0f, 1f)
    }

    /**
     * Stateful 1st-order high-pass filter & smooth noise-gate envelope used across
     * consecutive capture frames so frame boundaries stay click-free.
     */
    class MicFilterState {
        var prevInput: Float = 0f
        var prevOutput: Float = 0f
        var gateGain: Float = 1f

        fun reset() {
            prevInput = 0f
            prevOutput = 0f
            gateGain = 1f
        }
    }

    /**
     * Soft-knee asymptotic speech limiter.
     * Linear below 72% full-scale, then smoothly compresses peaks toward 98.5% full-scale
     * so boosted voices sound loud and full without harsh square-wave digital clipping.
     */
    fun softLimitSample(scaledSample: Float): Short {
        val norm = scaledSample / 32768f
        val absNorm = abs(norm)
        val limited = if (absNorm <= 0.72f) {
            norm
        } else {
            val knee = 0.72f
            val headroom = 0.265f
            val excess = absNorm - knee
            val compressed = knee + headroom * tanh((excess / headroom).toDouble()).toFloat()
            if (norm < 0f) -compressed else compressed
        }
        return (limited * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }

    /**
     * Applies tabletop speech conditioning in-place on a 16 kHz capture frame:
     * 1. When [noiseCancelEnabled] is true: 1st-order ~110 Hz high-pass rumble cut + gentle
     *    downward noise expander for room fan/hum suppression.
     * 2. User-controlled [micBoost] (`0.5x..3.0x`) + soft-knee limiter so loud bursts never clip.
     */
    fun processMicFrame(
        pcm: ShortArray,
        sampleCount: Int = pcm.size,
        micBoost: Float = WalkieUiState.DEFAULT_MIC_BOOST,
        noiseCancelEnabled: Boolean = WalkieUiState.DEFAULT_NOISE_CANCEL_ENABLED,
        filterState: MicFilterState = MicFilterState(),
    ) {
        if (sampleCount <= 0) return
        val boost = micBoost.coerceIn(WalkieUiState.MIN_MIC_BOOST, WalkieUiState.MAX_MIC_BOOST)

        if (noiseCancelEnabled) {
            // 1st-order high-pass (~110 Hz @ 16 kHz) removes DC offset, breath pops, and table thumps
            val alpha = 0.9586f
            var prevIn = filterState.prevInput
            var prevOut = filterState.prevOutput
            var sumSq = 0.0

            for (i in 0 until sampleCount) {
                val x = pcm[i].toFloat()
                val y = alpha * (prevOut + x - prevIn)
                prevIn = x
                prevOut = y
                pcm[i] = y.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                val norm = y / 32768.0
                sumSq += norm * norm
            }
            filterState.prevInput = prevIn
            filterState.prevOutput = prevOut

            // Gentle downward expander: suppresses quiet ambient hiss without cutting soft syllables
            val rms = sqrt(sumSq / sampleCount).toFloat()
            val targetGate = if (rms < 0.0085f) 0.18f else 1.0f
            val smoothCoeff = if (targetGate > filterState.gateGain) 0.75f else 0.30f
            filterState.gateGain = filterState.gateGain + (targetGate - filterState.gateGain) * smoothCoeff
        } else {
            filterState.gateGain = 1.0f
        }

        val totalGain = boost * filterState.gateGain
        for (i in 0 until sampleCount) {
            pcm[i] = softLimitSample(pcm[i].toFloat() * totalGain)
        }
    }

    /**
     * Applies user-controlled incoming [voiceVolume] (`0.0x..2.0x`) to a mixed playback slice
     * with soft-knee limiting so loudspeaker output is loud, clear, and distortion-free.
     */
    fun applyPlaybackGain(
        pcm: ShortArray,
        voiceVolume: Float,
        sampleCount: Int = pcm.size,
    ): ShortArray {
        val gain = voiceVolume.coerceIn(WalkieUiState.MIN_VOICE_VOLUME, WalkieUiState.MAX_VOICE_VOLUME)
        if (sampleCount <= 0) return ShortArray(0)
        if (gain <= 0.001f) return ShortArray(sampleCount)
        if (abs(gain - 1.0f) < 0.005f && sampleCount == pcm.size) return pcm

        val out = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            out[i] = softLimitSample(pcm[i].toFloat() * gain)
        }
        return out
    }

    /**
     * Mixes 1..N concurrent speaker PCM frames into a single output buffer without clipping.
     * Uses gentle 1/sqrt(N) headroom scaling for multi-speaker clarity.
     */
    fun mixPcmFrames(frames: List<ShortArray>, sampleCount: Int = FRAME_SAMPLES): ShortArray {
        val out = ShortArray(sampleCount)
        if (frames.isEmpty()) return out
        if (frames.size == 1) {
            val single = frames[0]
            val copyLen = minOf(sampleCount, single.size)
            System.arraycopy(single, 0, out, 0, copyLen)
            return out
        }
        val gain = (1.0 / sqrt(frames.size.toDouble())).coerceIn(0.45, 1.0)
        for (i in 0 until sampleCount) {
            var sum = 0.0
            for (f in frames) {
                if (i < f.size) sum += f[i].toDouble()
            }
            val mixed = (sum * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = mixed.toShort()
        }
        return out
    }
}
