package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Shared GuildHall tabletop sound effects palette used across games.
 */
enum class BoardSfx(val fileName: String, val defaultVolume: Float) {
    BUTTON_CLICK("sfx_abacus_click.wav", 0.55f),
    SLIDER_TICK("sfx_slider_tick.wav", 0.35f),
    TILE_PLACE("sfx_mahjong_tile_place.wav", 0.85f),
    DRAW_TILES("sfx_linen_bag_draw.wav", 0.72f),
    ZOOM_IN("sfx_bamboo_zoom_in.wav", 0.52f),
    ZOOM_OUT("sfx_bamboo_zoom_out.wav", 0.46f),
    TRADE_PROPOSE("sfx_wax_seal_stamp.wav", 0.78f),
    TRADE_ACCEPTED("sfx_cash_register_win.wav", 0.90f),
    TRADE_REJECTED("sfx_woodblock_decline.wav", 0.76f),
    MILESTONE_FANFARE("sfx_pentatonic_fanfare.wav", 0.85f),
}

typealias ChinatownSoundManager = GuildSoundManager

val LocalSoundManager = staticCompositionLocalOf<GuildSoundManager?> { null }

/**
 * Low-latency SoundPool manager that procedurally synthesizes warm GuildHall tabletop audio
 * cues on a background IO thread and caches them in app cacheDir.
 */
class GuildSoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<BoardSfx, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    private var muted: Boolean = false

    @Volatile
    private var released: Boolean = false

    init {
        initializePool()
    }

    private fun initializePool() {
        val pool = runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
                .apply {
                    setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            loadedIds.add(sampleId)
                        }
                    }
                }
        }.getOrNull() ?: return

        soundPool = pool

        scope.launch {
            runCatching {
                val cacheDir = File(appContext.cacheDir, "chinatown_sfx_v1").apply { mkdirs() }
                BoardSfx.entries.forEach { sfx ->
                    if (released) return@forEach
                    val wavFile = File(cacheDir, sfx.fileName)
                    if (!wavFile.exists() || wavFile.length() < 64L) {
                        val samples = ChinatownSfxSynthesizer.synthesize(sfx)
                        writeWavFile(wavFile, samples, SAMPLE_RATE)
                    }
                    val id = runCatching { pool.load(wavFile.absolutePath, 1) }.getOrDefault(0)
                    if (id > 0) {
                        soundIds[sfx] = id
                    }
                }
            }
        }
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    fun isMuted(): Boolean = muted

    fun play(sfx: BoardSfx, volumeScale: Float = 1f, rate: Float = 1f) {
        if (muted || released) return
        val pool = soundPool ?: return
        val id = soundIds[sfx] ?: return
        if (id !in loadedIds) return
        val vol = (sfx.defaultVolume * volumeScale).coerceIn(0f, 1f)
        runCatching {
            pool.play(id, vol, vol, 1, 0, rate.coerceIn(0.8f, 1.25f))
        }
    }

    fun release() {
        released = true
        scope.cancel()
        runCatching { soundPool?.release() }
        soundPool = null
        soundIds.clear()
        loadedIds.clear()
    }

    companion object {
        private const val SAMPLE_RATE = 44_100
    }
}

/**
 * Pure Kotlin physical-modeling DSP synthesizer generating 1960s Chinatown tabletop SFX.
 */
private object ChinatownSfxSynthesizer {

    private const val SR = 44_100
    private const val TWO_PI = 2.0 * PI

    fun synthesize(sfx: BoardSfx): ShortArray = when (sfx) {
        BoardSfx.BUTTON_CLICK -> synthAbacusClick()
        BoardSfx.SLIDER_TICK -> synthSliderTick()
        BoardSfx.TILE_PLACE -> synthMahjongTilePlace()
        BoardSfx.DRAW_TILES -> synthLinenBagDraw()
        BoardSfx.ZOOM_IN -> synthBambooZoom(ascending = true)
        BoardSfx.ZOOM_OUT -> synthBambooZoom(ascending = false)
        BoardSfx.TRADE_PROPOSE -> synthWaxSealStamp()
        BoardSfx.TRADE_ACCEPTED -> synthCashRegisterWin()
        BoardSfx.TRADE_REJECTED -> synthWoodblockDecline()
        BoardSfx.MILESTONE_FANFARE -> synthPentatonicFanfare()
    }

    private fun synthAbacusClick(): ShortArray {
        val len = (SR * 0.042).toInt()
        val buf = DoubleArray(len)
        val rng = Random(101)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val attack = min(1.0, t / 0.0015)
            val wood1 = sin(TWO_PI * 1080.0 * t) * exp(-t * 110.0)
            val wood2 = sin(TWO_PI * 2380.0 * t) * exp(-t * 175.0) * 0.55
            val knock = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 360.0) * 0.30
            buf[i] = attack * (wood1 + wood2 + knock)
        }
        return normalizeToPcm16(buf, peak = 0.72)
    }

    private fun synthSliderTick(): ShortArray {
        val len = (SR * 0.022).toInt()
        val buf = DoubleArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val attack = min(1.0, t / 0.001)
            buf[i] = attack * sin(TWO_PI * 1720.0 * t) * exp(-t * 210.0)
        }
        return normalizeToPcm16(buf, peak = 0.55)
    }

    private fun synthMahjongTilePlace(): ShortArray {
        val len = (SR * 0.13).toInt()
        val buf = DoubleArray(len)
        val rng = Random(202)
        // Primary wooden tabletop impact + tiny bakelite settle clack 19ms later
        val hits = listOf(0.0 to 1.0, 0.019 to 0.42)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var sample = 0.0
            for ((offset, amp) in hits) {
                val dt = t - offset
                if (dt >= 0.0) {
                    val env = min(1.0, dt / 0.0012)
                    val tableThud = sin(TWO_PI * 290.0 * dt) * exp(-dt * 42.0) * 0.70
                    val bakeliteClack = sin(TWO_PI * 1340.0 * dt) * exp(-dt * 85.0) * 0.85
                    val porcelainEdge = sin(TWO_PI * 2890.0 * dt) * exp(-dt * 150.0) * 0.42
                    val transient = (rng.nextDouble() * 2.0 - 1.0) * exp(-dt * 320.0) * 0.35
                    sample += amp * env * (tableThud + bakeliteClack + porcelainEdge + transient)
                }
            }
            buf[i] = sample
        }
        return normalizeToPcm16(buf, peak = 0.88)
    }

    private fun synthLinenBagDraw(): ShortArray {
        val len = (SR * 0.27).toInt()
        val buf = DoubleArray(len)
        val rng = Random(303)
        var filteredNoise = 0.0
        val clinks = listOf(
            Triple(0.032, 1460.0, 0.65),
            Triple(0.105, 1680.0, 0.80),
            Triple(0.178, 1320.0, 0.72),
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            // Soft linen cloth rustle envelope
            val white = rng.nextDouble() * 2.0 - 1.0
            filteredNoise = filteredNoise * 0.72 + white * 0.28
            val rustleEnv = sin(PI * (t / 0.27).coerceIn(0.0, 1.0)) * 0.24
            var s = filteredNoise * rustleEnv

            // Staggered wooden shop tiles tumbling inside the bag
            for ((start, freq, amp) in clinks) {
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.0015)
                    s += amp * att * (
                        sin(TWO_PI * freq * dt) * exp(-dt * 95.0) +
                            sin(TWO_PI * (freq * 1.92) * dt) * exp(-dt * 145.0) * 0.45
                        )
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.80)
    }

    private fun synthBambooZoom(ascending: Boolean): ShortArray {
        val len = (SR * 0.165).toInt()
        val buf = DoubleArray(len)
        val fStart = if (ascending) 440.0 else 587.33
        val fEnd = if (ascending) 659.25 else 392.0
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val progress = (t / 0.165).coerceIn(0.0, 1.0)
            val freq = fStart + (fEnd - fStart) * progress
            phase += TWO_PI * freq / SR
            val env = min(1.0, t / 0.014) * exp(-t * 18.0)
            buf[i] = env * (sin(phase) * 0.80 + sin(phase * 2.0) * 0.22 * exp(-t * 28.0))
        }
        return normalizeToPcm16(buf, peak = 0.68)
    }

    private fun synthWaxSealStamp(): ShortArray {
        val len = (SR * 0.17).toInt()
        val buf = DoubleArray(len)
        val rng = Random(404)
        var paperFilter = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            // Brief parchment snap at t=0
            val n = rng.nextDouble() * 2.0 - 1.0
            val hp = n - paperFilter
            paperFilter = paperFilter * 0.6 + n * 0.4
            val paper = hp * exp(-t * 75.0) * 0.35

            // Warm mahogany wax-seal press thud at t=0.025s
            val dt = t - 0.022
            val thud = if (dt >= 0.0) {
                val env = min(1.0, dt / 0.003)
                env * (
                    sin(TWO_PI * 145.0 * dt) * exp(-dt * 28.0) * 0.90 +
                        sin(TWO_PI * 310.0 * dt) * exp(-dt * 50.0) * 0.42
                    )
            } else 0.0
            buf[i] = paper + thud
        }
        return normalizeToPcm16(buf, peak = 0.85)
    }

    private fun synthCashRegisterWin(): ShortArray {
        val len = (SR * 0.48).toInt()
        val buf = DoubleArray(len)
        // Bright 1960s brass cash-register bell + joyful pentatonic coin chime (G5 -> A5 -> D6)
        val notes = listOf(
            Triple(0.00, 1567.98, 0.95), // Brass bell fundamental (G6)
            Triple(0.00, 3135.96, 0.45), // Metallic bell harmonic
            Triple(0.00, 4290.00, 0.25), // Brass ring shimmer
            Triple(0.075, 880.00, 0.55), // A5 warm coin note
            Triple(0.145, 1174.66, 0.72), // D6 resolving chime
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var sample = 0.0
            // Crisp mechanical register lever click at t=0
            if (t < 0.015) {
                sample += sin(TWO_PI * 980.0 * t) * exp(-t * 220.0) * 0.35
            }
            for ((start, freq, amp) in notes) {
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.0025)
                    val decay = if (freq > 2500.0) 14.5 else 7.8
                    sample += amp * att * sin(TWO_PI * freq * dt) * exp(-dt * decay)
                }
            }
            buf[i] = sample
        }
        return normalizeToPcm16(buf, peak = 0.90)
    }

    private fun synthWoodblockDecline(): ShortArray {
        val len = (SR * 0.30).toInt()
        val buf = DoubleArray(len)
        // Hollow double descending woodblock + muted low bronze thud
        val hits = listOf(
            Triple(0.00, 370.0, 0.85),
            Triple(0.085, 246.94, 0.95),
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((start, freq, amp) in hits) {
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.002)
                    s += amp * att * (
                        sin(TWO_PI * freq * dt) * exp(-dt * 22.0) +
                            sin(TWO_PI * (freq * 1.48) * dt) * exp(-dt * 45.0) * 0.35
                        )
                }
            }
            // Soft low bronze resonance tail
            s += sin(TWO_PI * 148.0 * t) * exp(-t * 10.0) * 0.32
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.82)
    }

    private fun synthPentatonicFanfare(): ShortArray {
        val len = (SR * 0.58).toInt()
        val buf = DoubleArray(len)
        // Warm 1960s Chinatown major pentatonic brass-chime arpeggio (C5-D5-E5-G5-C6)
        val notes = listOf(
            0.00 to 523.25,
            0.065 to 587.33,
            0.130 to 659.25,
            0.195 to 783.99,
            0.270 to 1046.50,
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((idx, pair) in notes.withIndex()) {
                val (start, freq) = pair
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.004)
                    val decay = if (idx == notes.lastIndex) 5.8 else 9.5
                    s += att * (
                        sin(TWO_PI * freq * dt) * exp(-dt * decay) * 0.75 +
                            sin(TWO_PI * (freq * 2.0) * dt) * exp(-dt * (decay * 1.7)) * 0.25
                        )
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.88)
    }

    private fun normalizeToPcm16(samples: DoubleArray, peak: Double): ShortArray {
        var maxAbs = 0.0001
        for (v in samples) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val gain = (Short.MAX_VALUE * peak) / maxAbs
        val out = ShortArray(samples.size)
        // Apply tiny 2ms tail fade to prevent any zero-crossing click
        val fadeSamples = min(88, samples.size / 4)
        for (i in samples.indices) {
            val tailFactor = if (i >= samples.size - fadeSamples) {
                (samples.size - i).toDouble() / fadeSamples.coerceAtLeast(1)
            } else 1.0
            val scaled = (samples[i] * gain * tailFactor).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = scaled.toShort()
        }
        return out
    }
}

private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
    val dataSize = pcm.size * 2
    val chunkSize = 36 + dataSize
    val byteRate = sampleRate * 2

    BufferedOutputStream(FileOutputStream(file)).use { out ->
        fun writeAscii(s: String) = s.forEach { out.write(it.code) }
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(chunkSize)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16) // PCM subchunk size
        writeShortLE(1) // AudioFormat = PCM
        writeShortLE(1) // Mono
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2) // BlockAlign
        writeShortLE(16) // BitsPerSample
        writeAscii("data")
        writeIntLE(dataSize)

        for (sample in pcm) {
            writeShortLE(sample.toInt())
        }
        out.flush()
    }
}
