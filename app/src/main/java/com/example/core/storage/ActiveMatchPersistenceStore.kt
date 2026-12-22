package com.example.core.storage

import android.content.Context
import com.example.core.registry.GameCatalog
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPhase
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskPhase
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanRules
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream

/**
 * Lightweight summary metadata for a persisted local/pass-and-play/solo match,
 * safe to keep inside UI state without holding full serialized match JSON.
 */
data class SavedLocalMatchSummary(
    val gameId: String,
    val sessionId: String,
    val playMode: String,
    val viewingPlayerId: String? = null,
    val playerNames: List<String> = emptyList(),
    val playerCount: Int = 0,
    val progressEn: String = "",
    val progressFa: String = "",
    val savedAtEpochMs: Long = 0L,
)

/**
 * Full persisted local match record combining [SavedLocalMatchSummary] and serialized state JSON.
 */
data class SavedLocalMatchRecord(
    val summary: SavedLocalMatchSummary,
    val stateJson: String,
)

/**
 * Persists the currently joined in-progress online room pointer so an OS process kill
 * while in an online match can automatically re-attach without stranding the player.
 */
data class ActiveOnlineSessionPointer(
    val gameId: String,
    val roomCode: String,
    val savedAtEpochMs: Long,
)

/**
 * Atomic file-backed store for active unfinished matches (Chinatown, Risk, Terraforming Mars)
 * and active online room recovery pointers.
 *
 * Uses per-game JSON files in app-internal storage (`filesDir/guildhall_saved_matches`) with
 * write-to-temp + fsync + atomic rename so background kills mid-write never corrupt saves or
 * trigger Room destructive migrations.
 */
class ActiveMatchPersistenceStore(private val storageDir: File) {

    constructor(context: Context) : this(
        File(context.applicationContext.filesDir, DEFAULT_DIR_NAME),
    )

    private val lock = Any()
    private val localRecordAdapter get() = sharedLocalRecordAdapter
    private val onlinePointerAdapter get() = sharedOnlinePointerAdapter

    fun saveLocalMatch(record: SavedLocalMatchRecord) {
        synchronized(lock) {
            val file = localMatchFile(record.summary.gameId) ?: return
            val json = runCatching { localRecordAdapter.toJson(record) }.getOrNull() ?: return
            writeAtomic(file, json)
        }
    }

    fun loadLocalMatch(gameId: String): SavedLocalMatchRecord? {
        synchronized(lock) {
            val file = localMatchFile(gameId) ?: return null
            if (!file.exists()) return null
            val record = runCatching { localRecordAdapter.fromJson(file.readText(Charsets.UTF_8)) }.getOrNull()
            if (record == null || record.stateJson.isBlank() || record.summary.gameId != gameId) {
                runCatching { file.delete() }
                return null
            }
            return record
        }
    }

    fun loadLocalMatchSummary(gameId: String): SavedLocalMatchSummary? =
        loadLocalMatch(gameId)?.summary

    fun loadAllLocalMatchSummaries(): List<SavedLocalMatchSummary> {
        synchronized(lock) {
            return SUPPORTED_GAME_IDS
                .mapNotNull { loadLocalMatchSummary(it) }
                .sortedByDescending { it.savedAtEpochMs }
        }
    }

    fun clearLocalMatch(gameId: String) {
        synchronized(lock) {
            localMatchFile(gameId)?.let { file ->
                runCatching { file.delete() }
            }
        }
    }

    fun saveActiveOnlineSession(pointer: ActiveOnlineSessionPointer) {
        synchronized(lock) {
            val cleanCode = pointer.roomCode.trim().uppercase()
            if (cleanCode.isBlank() || pointer.gameId !in SUPPORTED_GAME_IDS) return
            val json = runCatching {
                onlinePointerAdapter.toJson(pointer.copy(roomCode = cleanCode))
            }.getOrNull() ?: return
            writeAtomic(onlinePointerFile(), json)
        }
    }

    fun loadActiveOnlineSession(
        maxAgeMs: Long = DEFAULT_ONLINE_POINTER_MAX_AGE_MS,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ActiveOnlineSessionPointer? {
        synchronized(lock) {
            val file = onlinePointerFile()
            if (!file.exists()) return null
            val parsed = runCatching {
                onlinePointerAdapter.fromJson(file.readText(Charsets.UTF_8))
            }.getOrNull()
            if (parsed == null || parsed.roomCode.isBlank() || parsed.gameId !in SUPPORTED_GAME_IDS) {
                runCatching { file.delete() }
                return null
            }
            val ageMs = nowEpochMs - parsed.savedAtEpochMs
            if (ageMs < 0L || ageMs > maxAgeMs) {
                runCatching { file.delete() }
                return null
            }
            return parsed
        }
    }

    fun clearActiveOnlineSession(expectedRoomCode: String? = null) {
        synchronized(lock) {
            val file = onlinePointerFile()
            if (!file.exists()) return
            if (expectedRoomCode != null) {
                val cleanExpected = expectedRoomCode.trim().uppercase()
                val existing = runCatching {
                    onlinePointerAdapter.fromJson(file.readText(Charsets.UTF_8))
                }.getOrNull()
                if (existing != null && !existing.roomCode.equals(cleanExpected, ignoreCase = true)) {
                    return
                }
            }
            runCatching { file.delete() }
        }
    }

    private fun localMatchFile(gameId: String): File? = when (gameId) {
        GameCatalog.CHINATOWN_ID -> File(storageDir, "chinatown_local.json")
        GameCatalog.RISK_ID -> File(storageDir, "risk_local.json")
        GameCatalog.MARS_ID -> File(storageDir, "mars_local.json")
        GameCatalog.DEAD_OF_WINTER_ID -> File(storageDir, "dead_of_winter_local.json")
        GameCatalog.SHELEM_ID -> File(storageDir, "shelem_local.json")
        GameCatalog.HOKM_ID -> File(storageDir, "hokm_local.json")
        GameCatalog.HEARTS_ID -> File(storageDir, "hearts_local.json")
        GameCatalog.HAFT_KHABIS_ID -> File(storageDir, "haft_khabis_local.json")
        GameCatalog.MONOPOLY_ID -> File(storageDir, "monopoly_local.json")
        GameCatalog.CATAN_ID -> File(storageDir, "catan_local.json")
        GameCatalog.WINGSPAN_ID -> File(storageDir, "wingspan_local.json")
        GameCatalog.POWERGRID_ID -> File(storageDir, "powergrid_local.json")
        else -> null
    }

    private fun onlinePointerFile(): File = File(storageDir, "active_online_session.json")

    private fun writeAtomic(target: File, content: String) {
        runCatching {
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }
            val tempFile = File(storageDir, "${target.name}.tmp")
            FileOutputStream(tempFile).use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
                runCatching { out.fd.sync() }
            }
            if (!tempFile.renameTo(target)) {
                target.writeText(content, Charsets.UTF_8)
                tempFile.delete()
            }
        }
    }

    companion object {
        private const val DEFAULT_DIR_NAME = "guildhall_saved_matches"
        const val DEFAULT_ONLINE_POINTER_MAX_AGE_MS = 3_600_000L

        private val sharedMoshi: Moshi by lazy {
            Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
        }
        private val sharedLocalRecordAdapter by lazy {
            sharedMoshi.adapter(SavedLocalMatchRecord::class.java)
        }
        private val sharedOnlinePointerAdapter by lazy {
            sharedMoshi.adapter(ActiveOnlineSessionPointer::class.java)
        }

        private val SUPPORTED_GAME_IDS = listOf(
            GameCatalog.MARS_ID,
            GameCatalog.RISK_ID,
            GameCatalog.DEAD_OF_WINTER_ID,
            GameCatalog.SHELEM_ID,
            GameCatalog.HOKM_ID,
            GameCatalog.HEARTS_ID,
            GameCatalog.HAFT_KHABIS_ID,
            GameCatalog.MONOPOLY_ID,
            GameCatalog.CATAN_ID,
            GameCatalog.WINGSPAN_ID,
            GameCatalog.POWERGRID_ID,
            GameCatalog.CHINATOWN_ID,
        )

        fun buildChinatownSummary(
            state: GameState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val phase = state.phaseEnum()
            val phaseEn = phase.displayTitle
            val phaseFa = when (phase) {
                GamePhase.DEAL_LOTS -> "انتخاب زمین‌ها"
                GamePhase.DRAW_SHOPS -> "برداشت کاشی"
                GamePhase.TRADE -> "میز مذاکره"
                GamePhase.BUILD -> "ساخت مغازه"
                GamePhase.INCOME -> "درآمد سالانه"
                GamePhase.GAME_OVER -> "پایان بازی"
            }
            return SavedLocalMatchSummary(
                gameId = GameCatalog.CHINATOWN_ID,
                sessionId = state.sessionId,
                playMode = state.mode,
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "Year ${state.year}/6 · $phaseEn",
                progressFa = "سال ${toPersianDigits(state.year)} از ۶ · $phaseFa",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        fun buildRiskSummary(
            state: RiskGameState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val phase = state.phaseEnum()
            val (phaseEn, phaseFa) = when (phase) {
                RiskPhase.SETUP_CLAIM -> "Setup Claim" to "تصرف اولیه"
                RiskPhase.SETUP_REINFORCE -> "Setup Reinforce" to "استقرار اولیه"
                RiskPhase.SETUP_CAPITALS -> "Pick Capitals" to "انتخاب پایتخت"
                RiskPhase.REINFORCE -> "Reinforce" to "اعزام نیرو"
                RiskPhase.STARTING_MANEUVER -> "Maneuver" to "جابجایی آغازین"
                RiskPhase.ATTACK -> "Attack" to "حمله"
                RiskPhase.OCCUPY -> "Occupy" to "اشغال"
                RiskPhase.PLACE_AIRFIELD -> "Airfield" to "فرودگاه"
                RiskPhase.FORTIFY -> "Fortify" to "تقویت"
                RiskPhase.GAME_OVER -> "Victory" to "پایان نبرد"
            }
            return SavedLocalMatchSummary(
                gameId = GameCatalog.RISK_ID,
                sessionId = state.sessionId,
                playMode = state.mode,
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "Turn ${state.turnNumber} · $phaseEn",
                progressFa = "نوبت ${toPersianDigits(state.turnNumber)} · $phaseFa",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        fun buildMarsSummary(
            state: MarsMatchState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val (phaseEn, phaseFa) = when (state.phase) {
                MarsPhase.MARS_CORP_SELECT -> "Corp Setup" to "انتخاب شرکت"
                MarsPhase.MARS_PRELUDE -> "Prelude" to "پیش‌درآمد"
                MarsPhase.MARS_RESEARCH_DRAFT -> "Draft" to "درفت کارت"
                MarsPhase.MARS_RESEARCH_BUY -> "Research" to "خرید پروژه"
                MarsPhase.MARS_ACTION -> "Actions" to "اقدامات"
                MarsPhase.MARS_PRODUCTION -> "Production" to "تولید"
                MarsPhase.MARS_FINAL_GREENERY -> "Final Greenery" to "فضای سبز پایانی"
                MarsPhase.MARS_GAME_OVER -> "Final Standings" to "پایان ماموریت"
            }
            val preludeSuffixEn = buildString {
                if (state.preludeEnabled) append(" · Prelude")
                if (state.bonusExpansionsEnabled) append(" · Expansions")
            }
            val preludeSuffixFa = buildString {
                if (state.preludeEnabled) append(" · پیش‌درآمد")
                if (state.bonusExpansionsEnabled) append(" · الحاقی")
            }
            val soloSuffixEn = if (state.mode == MarsPlayMode.SOLO_14_GEN) " · Solo" else ""
            val soloSuffixFa = if (state.mode == MarsPlayMode.SOLO_14_GEN) " · تک‌نفره" else ""
            return SavedLocalMatchSummary(
                gameId = GameCatalog.MARS_ID,
                sessionId = state.matchId,
                playMode = state.mode.name,
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "Gen ${state.generation} · $phaseEn$preludeSuffixEn$soloSuffixEn",
                progressFa = "نسل ${toPersianDigits(state.generation)} · $phaseFa$preludeSuffixFa$soloSuffixFa",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        fun buildDowSummary(
            state: DowGameState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val (phaseEn, phaseFa) = when (state.phaseEnum()) {
                DowPhase.PLAYER_TURNS -> "Player Turns" to "نوبت بازیکنان"
                DowPhase.COLONY_PHASE -> "Colony Phase" to "مرحله کلنی"
                DowPhase.GAME_OVER -> "Victory" to "پایان داستان"
            }
            val morale = state.colony.morale
            return SavedLocalMatchSummary(
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                sessionId = state.sessionId,
                playMode = state.mode,
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "Round ${state.round}/${state.maxRounds} · Morale $morale · $phaseEn",
                progressFa = "دور ${toPersianDigits(state.round)}/${toPersianDigits(state.maxRounds)} · روحیه ${toPersianDigits(morale)} · $phaseFa",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        fun buildShelemSummary(
            state: ShelemMatchState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val (phaseEn, phaseFa) = when (state.phase) {
                ShelemPhase.BIDDING -> "Bidding" to "حراج"
                ShelemPhase.PARTNER_SELECTION -> "Partner Call" to "انتخاب شریک"
                ShelemPhase.PARTNER_RESPONSE -> "Partner Reply" to "پاسخ شریک"
                ShelemPhase.WIDOW_DISCARD -> "Widow Bury" to "دفن زمین"
                ShelemPhase.SOLO_TRUMP -> "Solo Trump" to "حکم تنها"
                ShelemPhase.PLAYING -> "Playing" to "در حال بازی"
                ShelemPhase.HAND_SCORING -> "Hand Scored" to "امتیاز دست"
                ShelemPhase.MATCH_OVER -> "Match Over" to "پایان مسابقه"
            }
            val individual = state.usesIndividualScores()
            val scoreEn = if (individual) {
                "Leader ${state.seatScores.maxOrNull() ?: 0}"
            } else {
                "${state.teamScores.getOrElse(0) { 0 }}–${state.teamScores.getOrElse(1) { 0 }}"
            }
            val scoreFa = if (individual) {
                "صدر ${toPersianDigits(state.seatScores.maxOrNull() ?: 0)}"
            } else {
                "${toPersianDigits(state.teamScores.getOrElse(0) { 0 })}–${toPersianDigits(state.teamScores.getOrElse(1) { 0 })}"
            }
            return SavedLocalMatchSummary(
                gameId = GameCatalog.SHELEM_ID,
                sessionId = state.sessionId,
                playMode = state.mode.name,
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "Hand ${state.roundNumber} · $phaseEn · $scoreEn",
                progressFa = "دست ${toPersianDigits(state.roundNumber)} · $phaseFa · $scoreFa",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        fun buildMonopolySummary(
            state: MonopolyGameState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val (phaseEn, phaseFa) = when (state.phaseEnum()) {
                MonopolyPhase.ROLL_DICE -> "Roll Dice" to "نوبت تاس"
                MonopolyPhase.RESOLVE_SPACE -> "Deed Offer" to "خرید ملک"
                MonopolyPhase.AUCTION -> "Live Auction" to "مزایده زنده"
                MonopolyPhase.MANAGE_TURN -> "Manage" to "مدیریت املاک"
                MonopolyPhase.DEBT_RECOVERY -> "Raise Funds" to "تأمین نقدینگی"
                MonopolyPhase.GAME_OVER -> "Finished" to "پایان بازی"
            }
            return SavedLocalMatchSummary(
                gameId = GameCatalog.MONOPOLY_ID,
                sessionId = state.matchId,
                playMode = "PASS_AND_PLAY",
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "Round ${state.roundNumber} · $phaseEn · ${state.activeNonBankruptPlayers.size}/${state.players.size} Solvent",
                progressFa = "دور ${toPersianDigits(state.roundNumber)} · $phaseFa · ${toPersianDigits(state.activeNonBankruptPlayers.size)} فعال",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        fun buildCatanSummary(
            state: CatanGameState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val (phaseEn, phaseFa) = when (state.phase) {
                CatanPhase.SETUP_SETTLEMENT_1,
                CatanPhase.SETUP_ROAD_1,
                CatanPhase.SETUP_SETTLEMENT_2,
                CatanPhase.SETUP_ROAD_2 -> "Island Setup" to "چیدمان آغازین"
                CatanPhase.PRE_ROLL -> "Roll Harvest" to "نوبت تاس"
                CatanPhase.DISCARD_SEVEN -> "Robber Discard" to "واگذاری کارت"
                CatanPhase.MOVE_ROBBER, CatanPhase.STEAL_CARD -> "Robber Raid" to "حرکت راهزن"
                CatanPhase.MAIN_TURN -> "Build & Trade" to "ساخت‌وساز و تجارت"
                CatanPhase.ROAD_BUILDING_FREE -> "Free Roads" to "ساخت جاده رایگان"
                CatanPhase.GOLD_HARVEST_CHOICE -> "Gold River Harvest" to "برداشت رود طلا"
                CatanPhase.GAME_OVER -> "Finished" to "پایان بازی"
            }
            val topVp = state.players.maxOfOrNull { state.visibleVictoryPoints(it.id) } ?: 0
            return SavedLocalMatchSummary(
                gameId = GameCatalog.CATAN_ID,
                sessionId = state.matchId,
                playMode = "PASS_AND_PLAY",
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "Turn ${state.turnNumber} · $phaseEn · Lead $topVp/${state.rules.targetVictoryPoints} VP",
                progressFa = "نوبت ${toPersianDigits(state.turnNumber)} · $phaseFa · صدر ${toPersianDigits(topVp)}/${toPersianDigits(state.rules.targetVictoryPoints)}",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        fun buildWingspanSummary(
            state: WingspanMatchState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val leadingBirds = state.players.maxOfOrNull { it.totalBirds() } ?: 0
            return SavedLocalMatchSummary(
                gameId = GameCatalog.WINGSPAN_ID,
                sessionId = state.matchId,
                playMode = "PASS_AND_PLAY",
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "Round ${state.round}/${WingspanRules.ROUNDS} · $leadingBirds birds · ${state.actionCounter} actions",
                progressFa = "دور ${toPersianDigits(state.round)} از ${toPersianDigits(WingspanRules.ROUNDS)} · ${toPersianDigits(leadingBirds)} پرنده",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        fun buildPowerGridSummary(
            state: PowerGridMatchState,
            viewingPlayerId: String?,
            savedAtEpochMs: Long = System.currentTimeMillis(),
        ): SavedLocalMatchSummary {
            val (phaseEn, phaseFa) = when (state.phase) {
                PowerGridPhase.AUCTION -> "Auction" to "مزایده"
                PowerGridPhase.BUY_RESOURCES -> "Buy Fuel" to "خرید سوخت"
                PowerGridPhase.BUILD_NETWORK -> "Build Grid" to "ساخت شبکه"
                PowerGridPhase.BUREAUCRACY -> "Bureaucracy" to "بوروکراسی"
                PowerGridPhase.GAME_OVER -> "Final Scoring" to "امتیازدهی نهایی"
            }
            val topCities = state.players.maxOfOrNull { it.cityCount } ?: 0
            return SavedLocalMatchSummary(
                gameId = GameCatalog.POWERGRID_ID,
                sessionId = state.matchId,
                playMode = "PASS_AND_PLAY",
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.players.size,
                progressEn = "${state.map.titleEn} · Round ${state.round} · Step ${state.step} · $topCities cities · $phaseEn",
                progressFa = "${state.map.titleFa} · دور ${toPersianDigits(state.round)} · مرحله ${toPersianDigits(state.step)} · ${toPersianDigits(topCities)} شهر · $phaseFa",
                savedAtEpochMs = savedAtEpochMs,
            )
        }

        private fun toPersianDigits(value: Int): String {
            val str = value.toString()
            val sb = StringBuilder(str.length)
            for (ch in str) {
                sb.append(
                    when (ch) {
                        '0' -> '۰'
                        '1' -> '۱'
                        '2' -> '۲'
                        '3' -> '۳'
                        '4' -> '۴'
                        '5' -> '۵'
                        '6' -> '۶'
                        '7' -> '۷'
                        '8' -> '۸'
                        '9' -> '۹'
                        else -> ch
                    }
                )
            }
            return sb.toString()
        }
    }
}
