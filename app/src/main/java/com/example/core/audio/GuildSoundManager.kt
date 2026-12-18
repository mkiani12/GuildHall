package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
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
    TRICK_SWEEP("sfx_shelem_trick_sweep.wav", 0.42f),
    CONTRACT_BROKEN("sfx_shelem_contract_broken.wav", 0.92f),
    DOUBLE_PENALTY("sfx_shelem_double_penalty.wav", 0.96f),
    DOW_MOVE("sfx_dow_snow_boot_step.wav", 0.58f),
    DOW_FUEL("sfx_dow_fuel_slosh.wav", 0.66f),
    DOW_WALK("sfx_dow_zombie_shuffle.wav", 0.62f),
    DOW_DAMAGE("sfx_dow_wound_thud.wav", 0.72f),
    DOW_FROSTBITE("sfx_dow_frostbite_crack.wav", 0.68f),
    DOW_ZOMBIE_ADDED("sfx_dow_zombie_groan.wav", 0.70f),
    DOW_CROSSROADS("sfx_dow_parchment_chime.wav", 0.74f),
    MONOPOLY_DICE_ROLL("sfx_monopoly_dice_roll.wav", 0.90f),
    MONOPOLY_BUY_PROPERTY("sfx_monopoly_buy_property.wav", 0.90f),
    MONOPOLY_PAY_RENT("sfx_monopoly_pay_rent.wav", 0.88f),
    MONOPOLY_PASS_GO("sfx_monopoly_pass_go.wav", 0.92f),
    MONOPOLY_CARD_DRAW("sfx_monopoly_card_draw.wav", 0.82f),
    CATAN_DICE_ROLL("sfx_catan_dice_roll.wav", 0.88f),
    CATAN_BUILD("sfx_catan_build.wav", 0.86f),
    CATAN_HARVEST("sfx_catan_harvest.wav", 0.78f),
    CATAN_HARBOR_TRADE("sfx_catan_harbor_trade.wav", 0.86f),
    CATAN_ROBBER_AMBUSH("sfx_catan_robber_ambush.wav", 0.90f),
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
        fileName = "bgm_guildhall_candlelit_lounge.wav",
        titleEn = "Candlelit Lounge",
        titleFa = "آرامش شمع و عود",
        subtitleEn = "Warm felt-piano chords & gentle acoustic harp",
        subtitleFa = "آکوردهای آرام پیانو و چنگ ملایم",
    ),
    CHINATOWN_MARKET(
        storageKey = "CHINATOWN_MARKET",
        fileName = "bgm_moonlit_tea_garden.wav",
        titleEn = "Moonlit Tea Garden",
        titleFa = "باغ چای مهتابی",
        subtitleEn = "Serene slow pentatonic pad & singing-bowl chimes",
        subtitleFa = "پد آرام شبانه و طنین ملایم کاسه تبتی",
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
        val DEFAULT_TRACK: GuildMusicTrack = TAVERN_LUTE

        fun fromKey(raw: String?): GuildMusicTrack {
            if (raw.isNullOrBlank()) return DEFAULT_TRACK
            return entries.firstOrNull { it.storageKey == raw } ?: DEFAULT_TRACK
        }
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

    @Volatile
    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<BoardSfx, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    private val musicLock = Any()
    private val wavWriteLock = Any()
    private var musicPlayer: MediaPlayer? = null
    private var musicPlayerPrepared: Boolean = false
    private var loadedTrack: GuildMusicTrack? = null
    private var musicLoadJob: Job? = null

    @Volatile
    private var currentTrack: GuildMusicTrack = GuildMusicTrack.OFF

    @Volatile
    private var musicVolume: Float = DEFAULT_MUSIC_VOLUME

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
        scope.launch {
            // Let Frame 0 finish committing its initial SurfaceSyncGroup before creating SoundPool
            // or synthesizing 24 WAV sound effects on CPU-constrained devices.
            delay(250L)
            if (released) return@launch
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
            }.getOrNull() ?: return@launch

            if (released) {
                runCatching { pool.release() }
                return@launch
            }
            soundPool = pool

            runCatching {
                // Bump the folder version whenever a synthesized cue changes so the
                // cached WAVs are regenerated instead of reusing the old sound.
                val cacheDir = File(appContext.cacheDir, "chinatown_sfx_v5").apply { mkdirs() }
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
        synchronized(musicLock) {
            val changed = currentTrack != track
            currentTrack = track
            if (track == GuildMusicTrack.OFF) {
                musicLoadJob?.cancel()
                musicLoadJob = null
                stopMusicUnlocked()
                return
            }
            val player = musicPlayer
            if (!changed && player != null && musicPlayerPrepared && loadedTrack == track) {
                val v = effectiveMusicGain()
                runCatching {
                    player.setVolume(v, v)
                    if (!pausedByLifecycle && !player.isPlaying) {
                        player.start()
                    }
                }
                return
            }
            if (!changed && musicLoadJob?.isActive == true) {
                return
            }
            musicLoadJob?.cancel()
            musicLoadJob = scope.launch {
                startTrackOnIo(track)
            }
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
        return (musicVolume * 0.36f * duckFactor).coerceIn(0f, 1f)
    }

    fun pauseMusic() {
        pausedByLifecycle = true
        synchronized(musicLock) {
            val player = musicPlayer
            if (player != null && musicPlayerPrepared) {
                runCatching {
                    if (player.isPlaying) {
                        player.pause()
                    }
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
            if (player != null && musicPlayerPrepared && loadedTrack == track) {
                runCatching {
                    val v = effectiveMusicGain()
                    player.setVolume(v, v)
                    if (!player.isPlaying) player.start()
                }
                return
            }
            if (musicLoadJob?.isActive == true) return
            musicLoadJob = scope.launch { startTrackOnIo(track) }
        }
    }

    private suspend fun startTrackOnIo(track: GuildMusicTrack) {
        if (released || track == GuildMusicTrack.OFF) return
        val musicDir = File(appContext.cacheDir, "guildhall_bgm_v2")
        val targetFile = File(musicDir, track.fileName)
        if (!targetFile.exists() || targetFile.length() < 1024L) {
            // Avoid saturating CPU cores with first-run PCM loop synthesis during cold-start frame commit.
            delay(350L)
        }
        if (released || currentTrack != track) return
        val wavFile = runCatching {
            synchronized(wavWriteLock) {
                musicDir.mkdirs()
                val file = targetFile
                if (!file.exists() || file.length() < 1024L) {
                    val samples = GuildMusicSynthesizer.synthesizeLoop(track)
                    writeWavFileAtomic(file, samples, MUSIC_SAMPLE_RATE)
                }
                file
            }
        }.getOrNull() ?: return

        if (released || currentTrack != track) return

        synchronized(musicLock) {
            if (released || currentTrack != track) return
            stopMusicUnlocked()

            var createdPlayer: MediaPlayer? = null
            val ok = runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val player = MediaPlayer()
                createdPlayer = player

                // Order matters for Android's native MediaPlayer state machine:
                // 1) setDataSource moves IDLE (state 1, mPlayer=0x0) -> INITIALIZED (state 2, mPlayer!=0x0)
                FileInputStream(wavFile).use { fis ->
                    player.setDataSource(fis.fd)
                }
                // 2) setAudioAttributes invokes native setParameter safely now that mPlayer is initialized
                player.setAudioAttributes(attrs)
                player.setOnErrorListener { mp, _, _ ->
                    synchronized(musicLock) {
                        if (musicPlayer === mp) {
                            musicPlayerPrepared = false
                            loadedTrack = null
                            musicPlayer = null
                        }
                    }
                    runCatching { mp.release() }
                    true
                }
                // 3) prepare transitions INITIALIZED -> PREPARED before setting looping/volume/start
                player.prepare()
                player.isLooping = true
                val v = effectiveMusicGain()
                player.setVolume(v, v)
                if (!pausedByLifecycle && !released && currentTrack == track) {
                    player.start()
                }
                musicPlayer = player
                musicPlayerPrepared = true
                loadedTrack = track
                true
            }.getOrDefault(false)

            if (!ok) {
                runCatching { createdPlayer?.release() }
                musicPlayer = null
                musicPlayerPrepared = false
                loadedTrack = null
            }
        }
    }

    private fun applyMusicVolumeInternal() {
        synchronized(musicLock) {
            val player = musicPlayer
            if (player != null && musicPlayerPrepared) {
                val v = effectiveMusicGain()
                runCatching { player.setVolume(v, v) }
            }
        }
    }

    private fun stopMusicInternal() {
        synchronized(musicLock) {
            musicLoadJob?.cancel()
            musicLoadJob = null
            stopMusicUnlocked()
        }
    }

    private fun stopMusicUnlocked() {
        val player = musicPlayer
        val wasPrepared = musicPlayerPrepared
        musicPlayer = null
        musicPlayerPrepared = false
        loadedTrack = null
        if (player != null) {
            runCatching {
                if (wasPrepared && player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.release() }
        }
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
        const val DEFAULT_MUSIC_VOLUME = 0.33f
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

    /**
     * Song 1 ("Candlelit Lounge"): 16-second slow, lush relaxing ambient loop.
     * Warm detuned felt-piano chord pads (Fmaj7 -> Dm9 -> Bbmaj7 -> C6) with gentle
     * acoustic harp droplets, circular wrap-around ambient echo, and mellow low-pass warmth.
     */
    private fun synthTavernLuteLoop(): ShortArray {
        val durationSec = 16.0
        val len = (SR * durationSec).toInt()
        val dry = DoubleArray(len)

        val chords = arrayOf(
            doubleArrayOf(87.31, 174.61, 220.00, 261.63, 329.63), // Fmaj7
            doubleArrayOf(73.42, 146.83, 220.00, 261.63, 329.63), // Dm9
            doubleArrayOf(116.54, 174.61, 220.00, 293.66, 349.23), // Bbmaj7
            doubleArrayOf(130.81, 196.00, 220.00, 261.63, 329.63), // C6
        )
        val barSec = durationSec / chords.size

        // Sparse, tender felt-piano / harp notes (startSec, freqHz, amplitude)
        val melodyNotes = listOf(
            Triple(0.35, 329.63, 0.24),
            Triple(1.75, 392.00, 0.20),
            Triple(2.85, 349.23, 0.18),
            Triple(4.40, 329.63, 0.24),
            Triple(5.90, 293.66, 0.20),
            Triple(7.10, 261.63, 0.18),
            Triple(8.45, 349.23, 0.24),
            Triple(9.95, 329.63, 0.20),
            Triple(11.15, 293.66, 0.19),
            Triple(12.50, 261.63, 0.22),
            Triple(13.95, 329.63, 0.20),
            Triple(15.05, 293.66, 0.16),
        )

        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val barIdx = ((t / barSec).toInt()).coerceIn(0, chords.lastIndex)
            val barT = t - barIdx * barSec
            val chord = chords[barIdx]

            // Smooth bell-shaped chord swell so chords melt softly into one another
            val normBar = (barT / barSec).coerceIn(0.0, 1.0)
            val swell = sin(PI * normBar)
            val padEnv = swell * swell * 0.42 + swell * 0.58
            val breath = 0.90 + 0.10 * sin(TWO_PI * 0.1875 * t)

            var pad = 0.0
            for (nIdx in chord.indices) {
                val freq = chord[nIdx]
                val weight = if (nIdx == 0) 0.34 else 0.19
                // Subtle warm analog chorus via +/-0.12% micro-detune
                pad += weight * (
                    sin(TWO_PI * freq * t) * 0.62 +
                        sin(TWO_PI * (freq * 1.0012) * t + nIdx * 0.7) * 0.22 +
                        sin(TWO_PI * (freq * 0.9988) * t + nIdx * 1.3) * 0.16
                    )
            }
            var sample = pad * padEnv * breath * 0.58

            // Gentle acoustic harp / felt-piano melody notes
            for ((start, freq, amp) in melodyNotes) {
                var dt = t - start
                if (dt < 0.0) dt += durationSec // wrap tail smoothly across loop seam
                if (dt in 0.0..3.6) {
                    val att = min(1.0, dt / 0.038)
                    val decay = exp(-dt * 1.45)
                    val tone = sin(TWO_PI * freq * dt) * 0.84 +
                        sin(TWO_PI * (freq * 2.0) * dt) * 0.16 * exp(-dt * 2.6)
                    sample += amp * att * decay * tone
                }
            }
            dry[i] = sample
        }

        val wet = applySeamlessAmbientWash(
            input = dry,
            taps = listOf(
                (SR * 0.38).toInt() to 0.26,
                (SR * 0.76).toInt() to 0.14,
                (SR * 1.14).toInt() to 0.07,
            ),
            lowPassAlpha = 0.26,
        )
        return normalizeLoopPcm16(wet, peak = 0.56)
    }

    /**
     * Song 2 ("Moonlit Tea Garden"): 16-second tranquil nocturnal pentatonic zen ambience.
     * Silky open-fifth breathing pads, distant meditative singing-bowl droplets, and a
     * whisper-quiet warm breeze bed with seamless wrap-around reverb.
     */
    private fun synthChinatownPentatonicLoop(): ShortArray {
        val durationSec = 16.0
        val len = (SR * durationSec).toInt()
        val dry = DoubleArray(len)
        val rng = Random(1965)

        val drones = arrayOf(
            doubleArrayOf(110.00, 164.81, 220.00), // Am open fifth
            doubleArrayOf(87.31, 130.81, 220.00),  // Fmaj7 rootless airy fifth
            doubleArrayOf(130.81, 196.00, 261.63), // C open fifth
            doubleArrayOf(98.00, 146.83, 246.94),  // G6 serene resolve
        )
        val barSec = durationSec / drones.size

        // Meditative A-minor / C-major pentatonic singing-bowl notes (startSec, freqHz, amp)
        val chimes = listOf(
            Triple(0.60, 329.63, 0.24), // E4
            Triple(2.40, 392.00, 0.20), // G4
            Triple(4.50, 440.00, 0.22), // A4
            Triple(6.40, 329.63, 0.18), // E4
            Triple(8.30, 523.25, 0.21), // C5
            Triple(10.20, 392.00, 0.20), // G4
            Triple(12.30, 329.63, 0.22), // E4
            Triple(14.15, 293.66, 0.18), // D4
        )

        var breezeState = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val barIdx = ((t / barSec).toInt()).coerceIn(0, drones.lastIndex)
            val barT = t - barIdx * barSec
            val drone = drones[barIdx]

            val normBar = (barT / barSec).coerceIn(0.0, 1.0)
            val barEnv = 0.35 + 0.65 * sin(PI * normBar)
            val slowBreath = 0.86 + 0.14 * sin(TWO_PI * 0.125 * t)

            var pad = 0.0
            for (dIdx in drone.indices) {
                val f = drone[dIdx]
                val w = if (dIdx == 0) 0.36 else 0.22
                pad += w * (
                    sin(TWO_PI * f * t) * 0.72 +
                        sin(TWO_PI * (f * 1.001) * t + dIdx * 0.9) * 0.28
                    )
            }

            // Whisper-quiet filtered courtyard breeze
            val white = rng.nextDouble() * 2.0 - 1.0
            breezeState = breezeState * 0.96 + white * 0.04
            val breeze = breezeState * 0.09 * (0.75 + 0.25 * sin(TWO_PI * 0.125 * t))

            var sample = pad * barEnv * slowBreath * 0.56 + breeze

            for ((start, freq, amp) in chimes) {
                var dt = t - start
                if (dt < 0.0) dt += durationSec
                if (dt in 0.0..4.5) {
                    val att = min(1.0, dt / 0.055)
                    val decay = exp(-dt * 1.05)
                    val shimmer = 1.0 + 0.0022 * sin(TWO_PI * 3.2 * dt)
                    val bowl = sin(TWO_PI * freq * shimmer * dt) * 0.86 +
                        sin(TWO_PI * (freq * 2.0) * dt) * 0.14 * exp(-dt * 2.2)
                    sample += amp * att * decay * bowl
                }
            }
            dry[i] = sample
        }

        val wet = applySeamlessAmbientWash(
            input = dry,
            taps = listOf(
                (SR * 0.46).toInt() to 0.30,
                (SR * 0.92).toInt() to 0.17,
                (SR * 1.38).toInt() to 0.08,
            ),
            lowPassAlpha = 0.22,
        )
        return normalizeLoopPcm16(wet, peak = 0.54)
    }

    /**
     * Circular multi-tap delay wash + gentle one-pole low-pass filter so ambient loops
     * sound warm, spacious, and wrap across the loop boundary with zero seam click.
     */
    private fun applySeamlessAmbientWash(
        input: DoubleArray,
        taps: List<Pair<Int, Double>>,
        lowPassAlpha: Double,
    ): DoubleArray {
        val len = input.size
        val wet = DoubleArray(len)
        for (i in 0 until len) {
            var s = input[i]
            for ((delaySamples, gain) in taps) {
                val idx = ((i - delaySamples) % len + len) % len
                s += input[idx] * gain
            }
            wet[i] = s
        }
        // Two-pass warm low-pass filter (wrapped around seam for continuity)
        var lp = wet[len - 1]
        for (i in 0 until len) {
            lp += lowPassAlpha * (wet[i] - lp)
            wet[i] = lp
        }
        return wet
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
        BoardSfx.TRICK_SWEEP -> synthTrickSweep()
        BoardSfx.CONTRACT_BROKEN -> synthContractBroken()
        BoardSfx.DOUBLE_PENALTY -> synthDoublePenalty()
        BoardSfx.DOW_MOVE -> synthDowMove()
        BoardSfx.DOW_FUEL -> synthDowFuel()
        BoardSfx.DOW_WALK -> synthDowWalk()
        BoardSfx.DOW_DAMAGE -> synthDowDamage()
        BoardSfx.DOW_FROSTBITE -> synthDowFrostbite()
        BoardSfx.DOW_ZOMBIE_ADDED -> synthDowZombieAdded()
        BoardSfx.DOW_CROSSROADS -> synthDowCrossroads()
        BoardSfx.MONOPOLY_DICE_ROLL -> synthMonopolyDiceRoll()
        BoardSfx.MONOPOLY_BUY_PROPERTY -> synthMonopolyBuyProperty()
        BoardSfx.MONOPOLY_PAY_RENT -> synthMonopolyPayRent()
        BoardSfx.MONOPOLY_PASS_GO -> synthMonopolyPassGo()
        BoardSfx.MONOPOLY_CARD_DRAW -> synthMonopolyCardDraw()
        BoardSfx.CATAN_DICE_ROLL -> synthCatanDiceRoll()
        BoardSfx.CATAN_BUILD -> synthCatanBuild()
        BoardSfx.CATAN_HARVEST -> synthCatanHarvest()
        BoardSfx.CATAN_HARBOR_TRADE -> synthCatanHarborTrade()
        BoardSfx.CATAN_ROBBER_AMBUSH -> synthCatanRobberAmbush()
    }

    private fun synthDowMove(): ShortArray {
        val len = (SR * 0.22).toInt()
        val buf = DoubleArray(len)
        val rng = Random(2101)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val progress = (t / 0.22).coerceIn(0.0, 1.0)
            val white = rng.nextDouble() * 2.0 - 1.0
            lp += 0.18 * (white - lp)
            val crunch = lp * sin(PI * progress) * 0.65
            val step = sin(TWO_PI * (118.0 - 42.0 * progress) * t) * exp(-t * 34.0) * 0.55
            val boot = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 90.0) * 0.16
            buf[i] = crunch + step + boot
        }
        return normalizeToPcm16(buf, peak = 0.58)
    }

    private fun synthDowFuel(): ShortArray {
        val len = (SR * 0.34).toInt()
        val buf = DoubleArray(len)
        val rng = Random(2102)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val white = rng.nextDouble() * 2.0 - 1.0
            lp += 0.12 * (white - lp)
            val slosh = lp * sin(PI * (t / 0.34).coerceIn(0.0, 1.0)) * 0.55
            val clink = if (t < 0.09) {
                sin(TWO_PI * 1760.0 * t) * exp(-t * 110.0) * 0.42 +
                    sin(TWO_PI * 2380.0 * t) * exp(-t * 160.0) * 0.24
            } else 0.0
            val cap = sin(TWO_PI * 540.0 * t) * exp(-t * 26.0) * 0.20
            buf[i] = slosh + clink + cap
        }
        return normalizeToPcm16(buf, peak = 0.66)
    }

    private fun synthDowWalk(): ShortArray {
        val len = (SR * 0.52).toInt()
        val buf = DoubleArray(len)
        val rng = Random(2103)
        var lp = 0.0
        val drags = listOf(0.00, 0.19, 0.36)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val white = rng.nextDouble() * 2.0 - 1.0
            lp += 0.09 * (white - lp)
            var s = lp * 0.32
            for ((idx, start) in drags.withIndex()) {
                val dt = t - start
                if (dt >= 0.0 && dt < 0.13) {
                    val env = min(1.0, dt / 0.01) * exp(-dt * 24.0)
                    val low = sin(TWO_PI * (74.0 - idx * 6.0) * dt) * exp(-dt * 16.0) * 0.42
                    s += env * low
                }
            }
            val breath = sin(TWO_PI * 96.0 * t) * exp(-t * 5.0) * 0.15
            buf[i] = s + breath
        }
        return normalizeToPcm16(buf, peak = 0.62)
    }

    private fun synthDowDamage(): ShortArray {
        val len = (SR * 0.20).toInt()
        val buf = DoubleArray(len)
        val rng = Random(2104)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val thud = sin(TWO_PI * (120.0 - 44.0 * min(1.0, t / 0.08)) * t) * exp(-t * 22.0) * 0.85
            val body = sin(TWO_PI * 238.0 * t) * exp(-t * 42.0) * 0.34
            val grit = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 140.0) * 0.22
            buf[i] = thud + body + grit
        }
        return normalizeToPcm16(buf, peak = 0.72)
    }

    private fun synthDowFrostbite(): ShortArray {
        val len = (SR * 0.30).toInt()
        val buf = DoubleArray(len)
        val rng = Random(2105)
        val cracks = listOf(0.00, 0.055, 0.145, 0.205)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((idx, start) in cracks.withIndex()) {
                val dt = t - start
                if (dt >= 0.0 && dt < 0.06) {
                    val amp = if (idx == 0) 0.75 else 0.45
                    val edge = (rng.nextDouble() * 2.0 - 1.0) * exp(-dt * 180.0) * amp
                    val ice = sin(TWO_PI * (3200.0 + idx * 420.0) * dt) * exp(-dt * 95.0) * amp * 0.45
                    s += edge + ice
                }
            }
            val shimmer = sin(TWO_PI * 1480.0 * t) * exp(-t * 9.0) * 0.12
            buf[i] = s + shimmer
        }
        return normalizeToPcm16(buf, peak = 0.68)
    }

    private fun synthDowZombieAdded(): ShortArray {
        val len = (SR * 0.58).toInt()
        val buf = DoubleArray(len)
        val rng = Random(2106)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val progress = (t / 0.58).coerceIn(0.0, 1.0)
            val wobble = sin(TWO_PI * 2.7 * t) * 11.0
            val groan = sin(TWO_PI * (68.0 + wobble) * t) * exp(-t * 2.3) * 0.62 +
                sin(TWO_PI * 102.0 * t) * exp(-t * 3.4) * 0.24
            val white = rng.nextDouble() * 2.0 - 1.0
            lp += 0.05 * (white - lp)
            val breath = lp * sin(PI * progress) * 0.45
            val door = if (t < 0.12) sin(TWO_PI * 260.0 * t) * exp(-t * 55.0) * 0.22 else 0.0
            buf[i] = groan + breath + door
        }
        return normalizeToPcm16(buf, peak = 0.70)
    }

    private fun synthDowCrossroads(): ShortArray {
        val len = (SR * 0.46).toInt()
        val buf = DoubleArray(len)
        val rng = Random(2107)
        var hp = 0.0
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val white = rng.nextDouble() * 2.0 - 1.0
            hp = white - lp
            lp = lp * 0.82 + white * 0.18
            val rustle = hp * sin(PI * (t / 0.30).coerceIn(0.0, 1.0)) * 0.22

            val chimeDt = t - 0.10
            val chime = if (chimeDt >= 0.0) {
                val env = min(1.0, chimeDt / 0.008) * exp(-chimeDt * 6.8)
                env * (
                    sin(TWO_PI * 587.33 * chimeDt) * 0.52 +
                        sin(TWO_PI * 880.00 * chimeDt) * 0.40 * exp(-chimeDt * 1.4) +
                        sin(TWO_PI * 1174.66 * chimeDt) * 0.26 * exp(-chimeDt * 2.2)
                    )
            } else 0.0
            buf[i] = rustle + chime
        }
        return normalizeToPcm16(buf, peak = 0.74)
    }

    private fun synthTrickSweep(): ShortArray {
        val dur = 0.42
        val len = (SR * dur).toInt()
        val buf = DoubleArray(len)
        val rng = Random(404)
        var lp = 0.0
        var lp2 = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val progress = (t / dur).coerceIn(0.0, 1.0)
            // Raised-cosine breath: a gentle swell with a long soft tail, so the
            // cue reads as cards settling rather than a whoosh.
            val env = (0.5 - 0.5 * cos(2.0 * PI * progress)) * (0.5 - 0.5 * cos(2.0 * PI * progress))
            val white = rng.nextDouble() * 2.0 - 1.0
            // Two cascaded low-passes keep the slide dark and airy instead of hissy.
            lp += 0.06 * (white - lp)
            lp2 += 0.10 * (lp - lp2)
            // Soft felt settle tone, low and slow; no transient click.
            val settle = sin(TWO_PI * 196.0 * t) * exp(-t * 4.2) * 0.10
            buf[i] = lp2 * env * 0.95 + settle
        }
        return normalizeToPcm16(buf, peak = 0.42)
    }

    private fun synthContractBroken(): ShortArray {
        val len = (SR * 0.78).toInt()
        val buf = DoubleArray(len)
        val rng = Random(505)
        // Dramatic Persian tombak thump + descending minor brass triad (D4 -> Bb3 -> G3)
        val notes = listOf(
            Triple(0.00, 293.66, 0.80),
            Triple(0.14, 233.08, 0.85),
            Triple(0.28, 196.00, 0.95),
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            // Initial frame-drum impact
            val drum = sin(TWO_PI * (128.0 - 52.0 * min(1.0, t / 0.12)) * t) * exp(-t * 14.0) * 0.85
            val slap = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 65.0) * 0.22
            s += drum + slap
            for ((start, freq, amp) in notes) {
                val dt = t - start
                if (dt >= 0.0) {
                    val env = min(1.0, dt / 0.012) * exp(-dt * 4.4)
                    val horn = sin(TWO_PI * freq * dt) * 0.62 +
                        sin(TWO_PI * freq * 2.0 * dt) * 0.26 * exp(-dt * 5.0) +
                        sin(TWO_PI * freq * 3.0 * dt) * 0.12 * exp(-dt * 9.0)
                    s += amp * env * horn
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.90)
    }

    private fun synthDoublePenalty(): ShortArray {
        val len = (SR * 1.18).toInt()
        val buf = DoubleArray(len)
        val rng = Random(606)
        // Escalated double-strike bronze gong + ominous tritone brass swell
        val strikes = listOf(0.00 to 0.88, 0.24 to 1.00)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((offset, amp) in strikes) {
                val dt = t - offset
                if (dt >= 0.0) {
                    val attack = min(1.0, dt / 0.008)
                    val sub = sin(TWO_PI * 98.0 * dt) * exp(-dt * 2.6) * 0.72
                    val gong1 = sin(TWO_PI * 196.0 * dt) * exp(-dt * 3.1) * 0.56
                    val tritone = sin(TWO_PI * 277.18 * dt) * exp(-dt * 3.8) * 0.42
                    val bronze = sin(TWO_PI * 421.0 * dt) * exp(-dt * 5.5) * 0.28 +
                        sin(TWO_PI * 613.0 * dt) * exp(-dt * 8.0) * 0.18
                    val shimmer = (rng.nextDouble() * 2.0 - 1.0) * exp(-dt * 32.0) * 0.24
                    s += amp * attack * (sub + gong1 + tritone + bronze + shimmer)
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.95)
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

    /**
     * Vintage 1930s parlor dice cup shake followed by dual bone-ivory dice clattering and settling
     * across a felt-lined walnut tabletop.
     */
    private fun synthMonopolyDiceRoll(): ShortArray {
        val len = (SR * 0.56).toInt()
        val buf = DoubleArray(len)
        val rng = Random(1935)
        // Phase 1: leather dice-cup tumbles (soft hollow woody rattles)
        val cupShakes = listOf(
            Triple(0.000, 620.0, 0.52),
            Triple(0.055, 740.0, 0.60),
            Triple(0.105, 580.0, 0.48),
        )
        // Phase 2: decelerating twin bone-ivory dice impacts on walnut/felt
        val bounces = listOf(
            Triple(0.155, 1680.0, 0.96),
            Triple(0.192, 2040.0, 0.84),
            Triple(0.242, 1460.0, 0.88),
            Triple(0.285, 1920.0, 0.72),
            Triple(0.342, 1590.0, 0.64),
            Triple(0.405, 1820.0, 0.46),
            Triple(0.470, 1510.0, 0.30),
        )
        var leatherLp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            val white = rng.nextDouble() * 2.0 - 1.0
            leatherLp += 0.14 * (white - leatherLp)

            for ((start, freq, amp) in cupShakes) {
                val dt = t - start
                if (dt >= 0.0 && dt < 0.055) {
                    val att = min(1.0, dt / 0.002)
                    val cup = sin(TWO_PI * freq * dt) * exp(-dt * 92.0) * 0.60 +
                        sin(TWO_PI * (freq * 0.42) * dt) * exp(-dt * 55.0) * 0.45
                    s += amp * att * (cup + leatherLp * exp(-dt * 70.0) * 0.42)
                }
            }
            for ((start, freq, amp) in bounces) {
                val dt = t - start
                if (dt >= 0.0 && dt < 0.065) {
                    val att = min(1.0, dt / 0.001)
                    val ivory = sin(TWO_PI * freq * dt) * exp(-dt * 120.0) * 0.78 +
                        sin(TWO_PI * (freq * 1.84) * dt) * exp(-dt * 190.0) * 0.42 +
                        sin(TWO_PI * 265.0 * dt) * exp(-dt * 58.0) * 0.38 // warm walnut board thud
                    val click = (rng.nextDouble() * 2.0 - 1.0) * exp(-dt * 360.0) * 0.28
                    s += amp * att * (ivory + click)
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.90)
    }

    /**
     * Vintage property deed purchase: crisp parchment flick + antique mechanical brass
     * cash-register "cha-ching!" bell + warm notary stamp.
     */
    private fun synthMonopolyBuyProperty(): ShortArray {
        val len = (SR * 0.60).toInt()
        val buf = DoubleArray(len)
        val rng = Random(1936)
        var paperPrev = 0.0
        // Antique brass bell harmonic partials (G6 fundamental + shimmering bronze overtones)
        val bellStart = 0.115
        val bellPartials = listOf(
            Triple(1567.98, 1.00, 6.2),
            Triple(3135.96, 0.52, 9.8),
            Triple(4720.00, 0.28, 14.5),
            Triple(2349.32, 0.34, 8.4), // D7 fifth warmth
        )
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            // 1. Crisp deed/banknote paper flick (0.00 - 0.08s)
            val white = rng.nextDouble() * 2.0 - 1.0
            val hp = white - paperPrev
            paperPrev = paperPrev * 0.65 + white * 0.35
            if (t < 0.09) {
                s += hp * sin(PI * (t / 0.09)) * 0.26
            }
            // 2. Mechanical cash-register drawer latch click (0.045s & 0.090s)
            for ((clickT, f) in listOf(0.045 to 890.0, 0.090 to 1240.0)) {
                val dt = t - clickT
                if (dt >= 0.0 && dt < 0.04) {
                    s += min(1.0, dt / 0.001) * (
                        sin(TWO_PI * f * dt) * exp(-dt * 155.0) * 0.55 +
                            sin(TWO_PI * 240.0 * dt) * exp(-dt * 68.0) * 0.40
                        )
                }
            }
            // 3. Bright brass cash-register bell ring + warm affirming bass chime
            val bdt = t - bellStart
            if (bdt >= 0.0) {
                val att = min(1.0, bdt / 0.0018)
                var bell = 0.0
                for ((freq, amp, decay) in bellPartials) {
                    bell += amp * sin(TWO_PI * freq * bdt) * exp(-bdt * decay)
                }
                val warmChord = sin(TWO_PI * 523.25 * bdt) * exp(-bdt * 6.5) * 0.22 +
                    sin(TWO_PI * 783.99 * bdt) * exp(-bdt * 7.2) * 0.25
                s += att * (bell * 0.72 + warmChord)
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.90)
    }

    /**
     * Vintage rent payment: crisp stack of heavy brass coins clinking into a landlord's tray
     * paired with a brief, unmistakable descending parlor cadence (F4 -> D4).
     */
    private fun synthMonopolyPayRent(): ShortArray {
        val len = (SR * 0.48).toInt()
        val buf = DoubleArray(len)
        val rng = Random(1937)
        val coinClinks = listOf(
            Triple(0.000, 2860.0, 0.76),
            Triple(0.052, 3390.0, 0.88),
            Triple(0.112, 2610.0, 0.72),
            Triple(0.175, 3740.0, 0.62),
        )
        val cadence = listOf(
            Triple(0.040, 349.23, 0.52), // F4
            Triple(0.185, 293.66, 0.62), // D4
        )
        var paperLp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            val white = rng.nextDouble() * 2.0 - 1.0
            val hp = white - paperLp
            paperLp = paperLp * 0.72 + white * 0.28
            if (t < 0.14) {
                s += hp * sin(PI * (t / 0.14)) * 0.18
            }
            for ((start, freq, amp) in coinClinks) {
                val dt = t - start
                if (dt >= 0.0 && dt < 0.18) {
                    val att = min(1.0, dt / 0.001)
                    s += amp * att * (
                        sin(TWO_PI * freq * dt) * exp(-dt * 28.0) * 0.62 +
                            sin(TWO_PI * (freq * 1.49) * dt) * exp(-dt * 42.0) * 0.34 +
                            sin(TWO_PI * (freq * 2.13) * dt) * exp(-dt * 65.0) * 0.18
                        )
                }
            }
            for ((start, freq, amp) in cadence) {
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.008)
                    val env = att * exp(-dt * 8.2)
                    s += amp * env * (
                        sin(TWO_PI * freq * dt) * 0.72 +
                            sin(TWO_PI * (freq * 2.0) * dt) * 0.22 * exp(-dt * 12.0)
                        )
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.88)
    }

    /**
     * Joyful vintage Atlantic City boardwalk payday chime when passing or landing on GO:
     * bright ascending brass-and-glockenspiel arpeggio (C5 -> E5 -> G5 -> C6) + celebratory coin shimmer.
     */
    private fun synthMonopolyPassGo(): ShortArray {
        val len = (SR * 0.72).toInt()
        val buf = DoubleArray(len)
        val notes = listOf(
            Triple(0.000, 523.25, 0.76), // C5
            Triple(0.080, 659.25, 0.82), // E5
            Triple(0.160, 783.99, 0.88), // G5
            Triple(0.255, 1046.50, 1.00), // C6 peak
        )
        val sparkles = listOf(0.285 to 2093.0, 0.345 to 2637.0, 0.405 to 3135.96)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((idx, triple) in notes.withIndex()) {
                val (start, freq, amp) = triple
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.005)
                    val decay = if (idx == notes.lastIndex) 4.4 else 8.8
                    val brassAndBell = sin(TWO_PI * freq * dt) * 0.65 +
                        sin(TWO_PI * (freq * 2.0) * dt) * 0.25 * exp(-dt * 7.5) +
                        sin(TWO_PI * (freq * 3.0) * dt) * 0.10 * exp(-dt * 13.0)
                    s += amp * att * exp(-dt * decay) * brassAndBell
                }
            }
            for ((start, freq) in sparkles) {
                val dt = t - start
                if (dt >= 0.0) {
                    s += 0.26 * min(1.0, dt / 0.002) * sin(TWO_PI * freq * dt) * exp(-dt * 15.0)
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.92)
    }

    /**
     * Crisp linen card snap & flip followed by a warm parlor celesta flourish for Chance / Community Chest reveals.
     */
    private fun synthMonopolyCardDraw(): ShortArray {
        val len = (SR * 0.42).toInt()
        val buf = DoubleArray(len)
        val rng = Random(1938)
        var lp = 0.0
        val notes = listOf(0.095 to 698.46, 0.155 to 880.00, 0.215 to 1046.50) // F5 -> A5 -> C6
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val white = rng.nextDouble() * 2.0 - 1.0
            val hp = white - lp
            lp = lp * 0.78 + white * 0.22
            var s = 0.0
            // Crisp cardstock flip snap
            if (t < 0.12) {
                s += hp * sin(PI * (t / 0.12)) * 0.34
            }
            for ((start, freq) in notes) {
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.004)
                    s += 0.56 * att * exp(-dt * 8.5) * (
                        sin(TWO_PI * freq * dt) * 0.78 +
                            sin(TWO_PI * (freq * 2.0) * dt) * 0.22 * exp(-dt * 14.0)
                        )
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.80)
    }

    /** Wooden Catan dice tumbling across a carved oak tabletop. */
    private fun synthCatanDiceRoll(): ShortArray {
        val len = (SR * 0.44).toInt()
        val buf = DoubleArray(len)
        val rng = Random(1995)
        val hits = listOf(0.02 to 0.78, 0.085 to 0.92, 0.145 to 0.72, 0.21 to 0.86, 0.28 to 0.62, 0.345 to 0.48)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((idx, pair) in hits.withIndex()) {
                val (start, amp) = pair
                val dt = t - start
                if (dt in 0.0..0.065) {
                    val f1 = 420.0 + idx * 58.0
                    val f2 = 980.0 + idx * 85.0
                    val knock = sin(TWO_PI * f1 * dt) * exp(-dt * 85.0) * 0.65 +
                        sin(TWO_PI * f2 * dt) * exp(-dt * 120.0) * 0.35 +
                        (rng.nextDouble() * 2.0 - 1.0) * exp(-dt * 190.0) * 0.25
                    s += amp * knock
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.86)
    }

    /** Warm timber thud & masonry click when placing a Catan road, settlement, or city. */
    private fun synthCatanBuild(): ShortArray {
        val len = (SR * 0.26).toInt()
        val buf = DoubleArray(len)
        val rng = Random(1996)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val body = sin(TWO_PI * (165.0 - 45.0 * t) * t) * exp(-t * 28.0) * 0.72
            val wood = sin(TWO_PI * 520.0 * t) * exp(-t * 58.0) * 0.44
            val mallet = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 140.0) * 0.22
            val chime = if (t >= 0.055) {
                val dt = t - 0.055
                sin(TWO_PI * 784.0 * dt) * exp(-dt * 24.0) * 0.28
            } else 0.0
            buf[i] = body + wood + mallet + chime
        }
        return normalizeToPcm16(buf, peak = 0.84)
    }

    /** Bright acoustic harp-like resource harvest arpeggio when hexes produce. */
    private fun synthCatanHarvest(): ShortArray {
        val len = (SR * 0.42).toInt()
        val buf = DoubleArray(len)
        val notes = listOf(0.00 to 523.25, 0.065 to 659.25, 0.13 to 783.99, 0.195 to 1046.50)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((start, freq) in notes) {
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.005)
                    s += 0.48 * att * exp(-dt * 11.0) * (
                        sin(TWO_PI * freq * dt) * 0.80 +
                            sin(TWO_PI * (freq * 2.0) * dt) * 0.20 * exp(-dt * 16.0)
                        )
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.76)
    }

    /** Brass ship-bell double chime for completed Catan player or harbor trades. */
    private fun synthCatanHarborTrade(): ShortArray {
        val len = (SR * 0.56).toInt()
        val buf = DoubleArray(len)
        val strikes = listOf(0.00 to 880.0, 0.14 to 1174.66)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var s = 0.0
            for ((start, freq) in strikes) {
                val dt = t - start
                if (dt >= 0.0) {
                    val att = min(1.0, dt / 0.003)
                    s += 0.56 * att * exp(-dt * 6.8) * (
                        sin(TWO_PI * freq * dt) * 0.65 +
                            sin(TWO_PI * (freq * 2.02) * dt) * 0.24 * exp(-dt * 9.0) +
                            sin(TWO_PI * (freq * 3.04) * dt) * 0.11 * exp(-dt * 14.0)
                        )
                }
            }
            buf[i] = s
        }
        return normalizeToPcm16(buf, peak = 0.84)
    }

    /** Low resonant brigand drum & descending horn interval when 7 is rolled or Robber raids. */
    private fun synthCatanRobberAmbush(): ShortArray {
        val len = (SR * 0.52).toInt()
        val buf = DoubleArray(len)
        val rng = Random(1997)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val drum1 = sin(TWO_PI * (96.0 - 22.0 * t) * t) * exp(-t * 9.5) * 0.72
            val drum2 = if (t >= 0.16) {
                val dt = t - 0.16
                sin(TWO_PI * (78.0 - 18.0 * dt) * dt) * exp(-dt * 8.5) * 0.78
            } else 0.0
            val horn = if (t >= 0.04) {
                val dt = t - 0.04
                val f = if (dt < 0.18) 233.08 else 207.65 // Bb3 -> Ab3 ominous step
                sin(TWO_PI * f * dt) * exp(-dt * 6.0) * 0.34
            } else 0.0
            val skin = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 55.0) * 0.18
            buf[i] = drum1 + drum2 + horn + skin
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

private fun writeWavFileAtomic(target: File, pcm: ShortArray, sampleRate: Int) {
    val tmp = File(target.parentFile, "${target.name}.tmp")
    writeWavFile(tmp, pcm, sampleRate)
    if (target.exists()) {
        target.delete()
    }
    if (!tmp.renameTo(target)) {
        writeWavFile(target, pcm, sampleRate)
        tmp.delete()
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
