package com.example.games.mars.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.mars.model.MarsLogCategory
import com.example.games.mars.model.MarsLogEntry
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase

/**
 * Pure deterministic disconnect, 90-second grace countdown, Smart Bot takeover,
 * and seamless human seat reclamation manager for Terraforming Mars.
 */
object MarsDisconnectManager {

    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS

    fun markPlayerDisconnected(
        state: MarsMatchState,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): MarsMatchState {
        if (state.phase == MarsPhase.MARS_GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isBot || target.disconnectedAtEpochMs != null) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) p.copy(disconnectedAtEpochMs = nowMs) else p
            },
            revision = state.revision + 1,
            turnLog = (state.turnLog + "${target.name} disconnected (1:30 grace countdown started).").takeLast(40),
            structuredLog = (state.structuredLog + MarsLogEntry(
                id = (state.structuredLog.lastOrNull()?.id ?: 0) + 1,
                generation = state.generation,
                category = MarsLogCategory.RESEARCH_PASS,
                actorPlayerId = target.id,
                actorName = target.name,
                actorColorHex = target.colorHex,
                titleEn = "${target.name} disconnected",
                titleFa = "قطع اتصال ${target.name}",
                detailEn = "90-second reconnect countdown started.",
                detailFa = "شمارش معکوس ۹۰ ثانیه‌ای اتصال مجدد آغاز شد.",
            )).takeLast(120),
        )
    }

    fun markPlayerReconnected(
        state: MarsMatchState,
        playerId: String,
    ): MarsMatchState {
        val target = state.playerById(playerId) ?: return state
        if (target.disconnectedAtEpochMs == null) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) p.copy(disconnectedAtEpochMs = null) else p
            },
            revision = state.revision + 1,
            turnLog = (state.turnLog + "${target.name} reconnected to Tharsis command.").takeLast(40),
            structuredLog = (state.structuredLog + MarsLogEntry(
                id = (state.structuredLog.lastOrNull()?.id ?: 0) + 1,
                generation = state.generation,
                category = MarsLogCategory.RESEARCH_PASS,
                actorPlayerId = target.id,
                actorName = target.name,
                actorColorHex = target.colorHex,
                titleEn = "${target.name} reconnected",
                titleFa = "اتصال مجدد ${target.name}",
                detailEn = "Connection restored to Mars operations.",
                detailFa = "اتصال به عملیات مریخ برقرار شد.",
            )).takeLast(120),
        )
    }

    fun replacePlayerWithBot(
        state: MarsMatchState,
        playerId: String,
        reasonEn: String? = null,
        reasonFa: String? = null,
        hostKicked: Boolean = false,
    ): MarsMatchState {
        if (state.phase == MarsPhase.MARS_GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isBot && (!hostKicked || target.hostKicked)) return state

        val en = reasonEn ?: "${target.name} disconnected — Mars Smart Bot took over."
        val fa = reasonFa ?: "${target.name} خارج شد — ربات هوشمند جایگزین شد."

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) {
                    val kicked = hostKicked || p.hostKicked
                    p.copy(
                        isBot = true,
                        disconnectedAtEpochMs = null,
                        replacedByBotFromHuman = !kicked,
                        hostKicked = kicked,
                    )
                } else p
            },
            revision = state.revision + 1,
            turnLog = (state.turnLog + en).takeLast(40),
            structuredLog = (state.structuredLog + MarsLogEntry(
                id = (state.structuredLog.lastOrNull()?.id ?: 0) + 1,
                generation = state.generation,
                category = MarsLogCategory.RESEARCH_PASS,
                actorPlayerId = target.id,
                actorName = target.name,
                actorColorHex = target.colorHex,
                titleEn = "${target.name} -> Smart Bot",
                titleFa = "${target.name} -> ربات هوشمند",
                detailEn = en,
                detailFa = fa,
            )).takeLast(120),
        )
    }

    fun reclaimSeatFromBot(
        state: MarsMatchState,
        playerId: String,
    ): MarsMatchState {
        if (state.phase == MarsPhase.MARS_GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.hostKicked) return state
        val canReclaim = DisconnectGraceCore.canReclaimSeat(
            isBot = target.isBot,
            replacedByBotFromHuman = target.replacedByBotFromHuman,
            disconnectedAtMs = target.disconnectedAtEpochMs,
        )
        if (!canReclaim) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) {
                    p.copy(
                        isBot = false,
                        disconnectedAtEpochMs = null,
                        replacedByBotFromHuman = false,
                    )
                } else p
            },
            revision = state.revision + 1,
            turnLog = (state.turnLog + "${target.name} returned and reclaimed control from Smart Bot.").takeLast(40),
            structuredLog = (state.structuredLog + MarsLogEntry(
                id = (state.structuredLog.lastOrNull()?.id ?: 0) + 1,
                generation = state.generation,
                category = MarsLogCategory.RESEARCH_PASS,
                actorPlayerId = target.id,
                actorName = target.name,
                actorColorHex = target.colorHex,
                titleEn = "${target.name} reclaimed seat",
                titleFa = "بازگشت ${target.name}",
                detailEn = "Control handed back from Mars Smart Bot.",
                detailFa = "کنترل صندلی از ربات هوشمند پس گرفته شد.",
            )).takeLast(120),
        )
    }

    fun processExpiredDisconnects(
        state: MarsMatchState,
        nowMs: Long = System.currentTimeMillis(),
    ): MarsMatchState {
        if (state.phase == MarsPhase.MARS_GAME_OVER) return state
        var working = state
        for (player in state.players) {
            val droppedAt = player.disconnectedAtEpochMs ?: continue
            if (!player.isBot && DisconnectGraceCore.hasGraceExpired(droppedAt, nowMs, RECONNECT_GRACE_MS)) {
                working = replacePlayerWithBot(
                    state = working,
                    playerId = player.id,
                    reasonEn = "${player.name} timed out (1:30) — Smart Bot assumed command.",
                    reasonFa = "مهلت ۹۰ ثانیه‌ای ${player.name} پایان یافت — ربات هوشمند جایگزین شد.",
                )
            }
        }
        return working
    }
}
