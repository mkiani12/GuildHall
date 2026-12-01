package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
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
    DICE_ROLL("sfx_tabletop_dice_roll.wav", 0.86f),
    WALKIE_KEY_ON("sfx_walkie_squelch_on.wav", 0.62f),
    WALKIE_ROGER_BEEP("sfx_walkie_roger_beep.wav", 0.60f),
    WALKIE_CALL_RING("sfx_walkie_call_ring.wav", 0.78f),
}

/**
 * Bundled looping GuildHall ambient tabletop soundtracks synthesized cleanly on device.
 */
enum class GuildMusicTrack(
    val storageKey: String,
    val fileName: String,
    val titleEn: String,
    val titleFa: String,
    val subtitleEn: String,
    val subtitleFa: String,
) {
    OFF(
        storageKey = "OFF",
        fileName = "",
        titleEn = "Silent Table",
        titleFa = "میز آرام (خاموش)",
        subtitleEn = "No background soundtrack",
        subtitleFa = "بدون موسیقی پس‌زمینه",
    ),
    TAVERN_LUTE(
        storageKey = "TAVERN_LUTE",
        fileName = "bgm_guildhall_tavern_lute.wav",
        titleEn = "GuildHall Tavern Lute",
        titleFa = "عود تالار صنف",
        subtitleEn = "Warm acoustic harp & lute arpeggios",
        subtitleFa = "آرپژ گرم چنگ و عود کافه‌ای",
    ),
    CHINATOWN_MARKET(
        storageKey = "CHINATOWN_MARKET",
        fileName = "bgm_chinatown_night_market.wav",
        titleEn = "Chinatown Night Market",
        titleFa = "بازار شبانه محله چینی‌ها",
        subtitleEn = "Gentle 1965 pentatonic guzheng melody",
        subtitleFa = "ملودی آرام پنج‌نتی ۱۹۶۵",
    ),
    WAR_ROOM_MARCH(
        storageKey = "WAR_ROOM_MARCH",
        fileName = "bgm_imperial_war_room.wav",
        titleEn = "Imperial War-Room",
        titleFa = "تالار نبرد امپراتوری",
        subtitleEn = "Measured strategic brass & low drums",
        subtitleFa = "ریتم راهبردی بادی و طبل آرام",
    );

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun subtitle(isPersian: Boolean): String = if (isPersian) subtitleFa else subtitleEn

    companion object {
        fun fromKey(raw: String?): GuildMusicTrack =
            entries.firstOrNull { it.storageKey == raw } ?: OFF
    }
}

typealias ChinatownSoundManager = GuildSoundManager

val LocalSoundManager = staticCompositionLocalOf<GuildSoundManager?> { null }

/**
 * Low-latency SoundPool + looping ambient MediaPlayer manager that procedurally synthesizes
 * warm GuildHall tabletop audio cues and looping ambient tracks on a background IO thread.
 */
class GuildSoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<BoardSfx, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    private val musicLock = Any()
    private var musicPlayer: MediaPlayer? = null

    @Volatile
    private var currentTrack: GuildMusicTrack = GuildMusicTrack.OFF

    @Volatile
    private var musicVolume: Float = 0.55f

    @Volatile
    private var voiceDucking: Boolean = false

    @Volatile
    private var pausedByLifecycle: Boolean = false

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
                val cacheDir = File(appContext.cacheDir, "chinatown_sfx_v2").apply { mkdirs() }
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

    fun setMusicTrack(track: GuildMusicTrack) {
        if (released) return
        val changed = currentTrack != track
        currentTrack = track
        if (track == GuildMusicTrack.OFF) {
            stopMusicInternal()
            return
        }
        if (!changed && musicPlayer?.isPlaying == true) {
            applyMusicVolumeInternal()
            return
        }
        scope.launch {
            startTrackOnIo(track)
        }
    }

    fun setMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        applyMusicVolumeInternal()
    }

    /** Gently ducks ambient tabletop BGM while local walkie-talkie voice is active. */
    fun setVoiceDucking(active: Boolean) {
        if (voiceDucking == active) return
        voiceDucking = active
        applyMusicVolumeInternal()
    }

    private fun effectiveMusicGain(): Float {
        val duckFactor = if (voiceDucking) 0.25f else 1.0f
        return (musicVolume * 0.42f * duckFactor).coerceIn(0f, 1f)
    }

    fun pauseMusic() {
        pausedByLifecycle = true
        synchronized(musicLock) {
            runCatching {
                if (musicPlayer?.isPlaying == true) {
                    musicPlayer?.pause()
                }
            }
        }
    }

    fun resumeMusic() {
        pausedByLifecycle = false
        val track = currentTrack
        if (released || track == GuildMusicTrack.OFF) return
        synchronized(musicLock) {
            val player = musicPlayer
            if (player != null) {
                runCatching {
                    val v = effectiveMusicGain()
                    player.setVolume(v, v)
                    if (!player.isPlaying) player.start()
                }
                return
            }
        }
        scope.launch { startTrackOnIo(track) }
    }

    private fun startTrackOnIo(track: GuildMusicTrack) {
        if (released || track == GuildMusicTrack.OFF) return
        val wavFile = runCatching {
            val musicDir = File(appContext.cacheDir, "guildhall_bgm_v1").apply { mkdirs() }
            val file = File(musicDir, track.fileName)
            if (!file.exists() || file.length() < 1024L) {
                val samples = GuildMusicSynthesizer.synthesizeLoop(track)
                writeWavFile(file, samples, MUSIC_SAMPLE_RATE)
            }
            file
        }.getOrNull() ?: return

        if (released || currentTrack != track) return

        synchronized(musicLock) {
            stopMusicUnlocked()
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(wavFile.absolutePath)
                    isLooping = true
                    val v = effectiveMusicGain()
                    setVolume(v, v)
                    prepare()
                    if (!pausedByLifecycle && !released && currentTrack == track) {
                        start()
                    }
                }
                musicPlayer = player
            }
        }
    }

    private fun applyMusicVolumeInternal() {
        synchronized(musicLock) {
            val v = effectiveMusicGain()
            runCatching { musicPlayer?.setVolume(v, v) }
        }
    }

    private fun stopMusicInternal() {
        synchronized(musicLock) {
            stopMusicUnlocked()
        }
    }

    private fun stopMusicUnlocked() {
        runCatching {
            musicPlayer?.let { p ->
                if (p.isPlaying) p.stop()
                p.reset()
                p.release()
            }
        }
        musicPlayer = null
    }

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
        stopMusicInternal()
        scope.cancel()
        runCatching { soundPool?.release() }
        soundPool = null
        soundIds.clear()
        loadedIds.clear()
    }

    companion object {
        private const val SAMPLE_RATE = 44_100
        private const val MUSIC_SAMPLE_RATE = 22_050
    }
}

/**
 * Pure Kotlin DSP synthesizer generating warm, seamless looping ambient tabletop music tracks.
 */
private object GuildMusicSynthesizer {
    private const val SR = 22_050
    private const val TWO_PI = 2.0 * PI

    fun synthesizeLoop(track: GuildMusicTrack): ShortArray = when (track) {
        GuildMusicTrack.OFF -> ShortArray(0)
        GuildMusicTrack.TAVERN_LUTE -> synthTavernLuteLoop()
        GuildMusicTrack.CHINATOWN_MARKET -> synthChinatownPentatonicLoop()
        GuildMusicTrack.WAR_ROOM_MARCH -> synthWarRoomLoop()
    }

    private fun synthTavernLuteLoop(): ShortArray {
        val durationSec = 8.0
        val len = (SR * durationSec).toInt()
        val buf = DoubleArray(len)
        // Warm D-minor / F-major / C-major / A-minor acoustic lute arpeggio (16 half-second beats)
        val notes = doubleArrayOf(
            293.66, 349.23, 440.00, 587.33,
            349.23, 440.00, 523.25, 698.46,
            261.63, 329.63, 392.00, 523.25,
            220.00, 329.63, 440.00, 523.25,
        )
        val bassRoots = doubleArrayOf(146.83, 174.61, 130.81, 110.00)
        val beatSec = durationSec / notes.size
        val barSec = durationSec / bassRoots.size

        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val beatIdx = ((t / beatSec).toInt()).coerceIn(0, notes.lastIndex)
            val bt = t - beatIdx * beatSec
            val f = notes[beatIdx]
            val pluckEnv = min(1.0, bt / 0.008) * exp(-bt * 4.2)
            val lute = pluckEnv * (
                sin(TWO_PI * f * bt) * 0.65 +
                    sin(TWO_PI * f * 2.0 * bt) * 0.25 * exp(-bt * 5.0) +
                    sin(TWO_PI * f * 3.0 * bt) * 0.10 * exp(-bt * 9.0)
                )

            val barIdx = ((t / barSec).toInt()).coerceIn(0, bassRoots.lastIndex)
            val barT = t - barIdx * barSec
            val bf = bassRoots[barIdx]
            val bassEnv = min(1.0, barT / 0.04) * exp(-barT * 1.1)
            val bass = bassEnv * sin(TWO_PI * bf * barT) * 0.40

            buf[i] = lute + bass
        }
        return normalizeLoopPcm16(buf, peak = 0.65)
    }

    private fun synthChinatownPentatonicLoop(): ShortArray {
        val durationSec = 8.0
        val len = (SR * durationSec).toInt()
        val buf = DoubleArray(len)
        // G major pentatonic guzheng phrasing (G4, A4, B4, D5, E5, G5)
        val notes = doubleArrayOf(
            392.00, 440.00, 493.88, 587.33,
            659.25, 587.33, 493.88, 440.00,
            392.00, 493.88, 587.33, 783.99,
            659.25, 587.33, 493.88, 392.00,
        )
        val drones = doubleArrayOf(196.00, 146.83, 164.81, 196.00)
        val beatSec = durationSec / notes.size
        val barSec = durationSec / drones.size

        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val beatIdx = ((t / beatSec).toInt()).coerceIn(0, notes.lastIndex)
            val bt = t - beatIdx * beatSec
            val f = notes[beatIdx]
            val vibrato = 1.0 + 0.004 * sin(TWO_PI * 5.2 * bt)
            val env = min(1.0, bt / 0.012) * exp(-bt * 3.6)
            val guzheng = env * (
                sin(TWO_PI * f * vibrato * bt) * 0.70 +
                    sin(TWO_PI * f * 2.0 * bt) * 0.22 * exp(-bt * 6.5)
                )

            val barIdx = ((t / barSec).toInt()).coerceIn(0, drones.lastIndex)
            val barT = t - barIdx * barSec
            val droneEnv = sin(PI * (barT / barSec).coerceIn(0.0, 1.0)) * 0.28
            val drone = droneEnv * sin(TWO_PI * drones[barIdx] * t)

            buf[i] = guzheng + drone
        }
        return normalizeLoopPcm16(buf, peak = 0.62)
    }

    private fun synthWarRoomLoop(): ShortArray {
        val durationSec = 8.0
        val len = (SR * durationSec).toInt()
        val buf = DoubleArray(len)
        // Noble strategic brass fifths (C3-G3, Bb2-F3, Ab2-Eb3, G2-D3) with soft low timpani pulse
        val chords = listOf(
            130.81 to 196.00,
            116.54 to 174.61,
            103.83 to 155.56,
            98.00 to 146.83,
        )
        val barSec = durationSec / chords.size
        val drumBeatSec = 0.5

        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val barIdx = ((t / barSec).toInt()).coerceIn(0, chords.lastIndex)
            val barT = t - barIdx * barSec
            val (root, fifth) = chords[barIdx]
            val swell = min(1.0, barT / 0.25) * min(1.0, (barSec - barT) / 0.22).coerceAtLeast(0.0)
            val horn = swell * (
                sin(TWO_PI * root * t) * 0.42 +
                    sin(TWO_PI * fifth * t) * 0.34 +
                    sin(TWO_PI * root * 2.0 * t) * 0.16
                )

            val beatIdx = (t / drumBeatSec).toInt()
            val dt = t - beatIdx * drumBeatSec
            val accent = if (beatIdx % 4 == 0) 0.55 else if (beatIdx % 2 == 0) 0.30 else 0.0
            val timpani = if (accent > 0.0) {
                accent * min(1.0, dt / 0.005) * sin(TWO_PI * 76.0 * dt) * exp(-dt * 9.5)
            } else 0.0

            buf[i] = horn + timpani
        }
        return normalizeLoopPcm16(buf, peak = 0.66)
    }

    private fun normalizeLoopPcm16(samples: DoubleArray, peak: Double): ShortArray {
        var maxAbs = 0.0001
        for (v in samples) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val gain = (Short.MAX_VALUE * peak) / maxAbs
        val out = ShortArray(samples.size)
        val fadeSamples = min(440, samples.size / 8)
        for (i in samples.indices) {
            val edge = when {
                i < fadeSamples -> i.toDouble() / fadeSamples.coerceAtLeast(1)
                i >= samples.size - fadeSamples -> (samples.size - i).toDouble() / fadeSamples.coerceAtLeast(1)
                else -> 1.0
            }
            val scaled = (samples[i] * gain * edge).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = scaled.toShort()
        }
        return out
    }
}

/**
 * Pure Kotlin physical-modeling DSP synthesizer generating GuildHall tabletop SFX.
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
        BoardSfx.DICE_ROLL -> synthTabletopDiceRoll()
        BoardSfx.WALKIE_KEY_ON -> synthWalkieKeyOn()
        BoardSfx.WALKIE_ROGER_BEEP -> synthWalkieRogerBeep()
        BoardSfx.WALKIE_CALL_RING -> synthWalkieCallRing()
    }

    private fun synthWalkieKeyOn(): ShortArray {
        val len = (SR * 0.095).toInt()
        val buf = DoubleArray(len)
        val rng = Random(911)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val click = sin(TWO_PI * 1280.0 * t) * exp(-t * 95.0) * 0.65
            val chirp = if (t > 0.015) {
                val dt = t - 0.015
                val freq = 920.0 + 460.0 * min(1.0, dt / 0.045)
                sin(TWO_PI * freq * dt) * exp(-dt * 42.0) * 0.55
            } else 0.0
            val squelch = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 48.0) * 0.24
            buf[i] = click + chirp + squelch
        }
        return normalizeToPcm16(buf, peak = 0.72)
    }

    private fun synthWalkieRogerBeep(): ShortArray {
        val len = (SR * 0.17).toInt()
        val buf = DoubleArray(len)
        val rng = Random(912)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val tone1 = if (t < 0.068) {
                val env = min(1.0, t / 0.004) * min(1.0, (0.068 - t) / 0.008)
                sin(TWO_PI * 1480.0 * t) * env * 0.62
            } else 0.0
            val tone2 = if (t in 0.074..0.145) {
                val dt = t - 0.074
                val env = min(1.0, dt / 0.004) * min(1.0, (0.071 - dt) / 0.012)
                sin(TWO_PI * 1175.0 * dt) * env * 0.58
            } else 0.0
            val tail = if (t > 0.13) {
                val dt = t - 0.13
                (rng.nextDouble() * 2.0 - 1.0) * exp(-dt * 80.0) * 0.18
            } else 0.0
            buf[i] = tone1 + tone2 + tail
        }
        return normalizeToPcm16(buf, peak = 0.70)
    }

    private fun synthWalkieCallRing(): ShortArray {
        val len = (SR * 0.58).toInt()
        val buf = DoubleArray(len)
        // Warm dual brass intercom chime (G5 -> B5 -> D6)
        val chimes = listOf(
            Triple(0.00, 783.99, 0.72),
            Triple(0.11, 987.77, 0.78),
            Triple(0.22, 1174.66, 0.85),
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((start, freq, amp) in chimes) {
                val dt = t - start
                if (dt >= 0.0) {
                    val env = min(1.0, dt / 0.006) * exp(-dt * 7.5)
                    s += amp * env * (
                        sin(TWO_PI * freq * dt) * 0.70 +
                            sin(TWO_PI * freq * 2.0 * dt) * 0.22 * exp(-dt * 12.0) +
                            sin(TWO_PI * freq * 3.0 * dt) * 0.08 * exp(-dt * 18.0)
                        )
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.82)
    }

    private fun synthTabletopDiceRoll(): ShortArray {
        val len = (SR * 0.42).toInt()
        val buf = DoubleArray(len)
        val rng = Random(707)
        // Multiple rapid resin/ivory die bounces decelerating onto a mahogany tabletop
        val bounces = listOf(
            Triple(0.000, 1520.0, 0.92),
            Triple(0.048, 1790.0, 0.78),
            Triple(0.092, 1340.0, 0.85),
            Triple(0.148, 1980.0, 0.68),
            Triple(0.205, 1620.0, 0.62),
            Triple(0.275, 1410.0, 0.48),
            Triple(0.345, 1690.0, 0.34),
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((start, freq, amp) in bounces) {
                val dt = t - start
                if (dt >= 0.0 && dt < 0.06) {
                    val att = min(1.0, dt / 0.0012)
                    val clack = sin(TWO_PI * freq * dt) * exp(-dt * 125.0) * 0.75 +
                        sin(TWO_PI * (freq * 1.78) * dt) * exp(-dt * 185.0) * 0.40 +
                        sin(TWO_PI * 310.0 * dt) * exp(-dt * 65.0) * 0.32
                    val grit = (rng.nextDouble() * 2.0 - 1.0) * exp(-dt * 340.0) * 0.30
                    s += amp * att * (clack + grit)
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.86)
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
            val white = rng.nextDouble() * 2.0 - 1.0
            filteredNoise = filteredNoise * 0.72 + white * 0.28
            val rustleEnv = sin(PI * (t / 0.27).coerceIn(0.0, 1.0)) * 0.24
            var s = filteredNoise * rustleEnv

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
            val n = rng.nextDouble() * 2.0 - 1.0
            val hp = n - paperFilter
            paperFilter = paperFilter * 0.6 + n * 0.4
            val paper = hp * exp(-t * 75.0) * 0.35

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
        val notes = listOf(
            Triple(0.00, 1567.98, 0.95),
            Triple(0.00, 3135.96, 0.45),
            Triple(0.00, 4290.00, 0.25),
            Triple(0.075, 880.00, 0.55),
            Triple(0.145, 1174.66, 0.72),
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var sample = 0.0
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
            s += sin(TWO_PI * 148.0 * t) * exp(-t * 10.0) * 0.32
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.82)
    }

    private fun synthPentatonicFanfare(): ShortArray {
        val len = (SR * 0.58).toInt()
        val buf = DoubleArray(len)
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
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(1)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2)
        writeShortLE(16)
        writeAscii("data")
        writeIntLE(dataSize)

        for (sample in pcm) {
            writeShortLE(sample.toInt())
        }
        out.flush()
    }
}
