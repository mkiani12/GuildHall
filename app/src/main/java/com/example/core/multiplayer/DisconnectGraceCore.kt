package com.example.core.multiplayer

/**
 * Canonical GuildHall multiplayer disconnect grace policy, bot-takeover timer math,
 * and seat-reclaim state tracker shared by all 10 games.
 *
 * Platform contract:
 * 1. When a human seat disconnects in Nearby P2P or Online Firestore play, start a 90-second
 *    grace window ([RECONNECT_GRACE_MS]).
 * 2. If the player reconnects before expiration, cancel the timer with zero penalty.
 * 3. Once `nowMs - disconnectedAtMs >= RECONNECT_GRACE_MS`, hand control to the game's
 *    deterministic Smart Bot engine.
 * 4. If the human returns afterward, seamlessly restore seat control from the Smart Bot.
 */
object DisconnectGraceCore {

    /** Platform-wide 90-second reconnect grace period (1:30). */
    const val RECONNECT_GRACE_MS: Long = 90_000L

    data class Record(
        val playerId: String,
        val disconnectedAtMs: Long,
        val botTakeoverActive: Boolean = false,
    )

    enum class SeatStatus {
        CONNECTED,
        GRACE_COUNTDOWN,
        BOT_TAKEOVER,
    }

    data class EvaluationResult(
        val newlyExpiredPlayerIds: Set<String>,
        val updatedRecords: Map<String, Record>,
    )

    data class HudBadgeState(
        val status: SeatStatus,
        val remainingSeconds: Int,
        val countdownLabel: String,
        val labelEn: String,
        val labelFa: String,
    )

    fun hasGraceExpired(
        disconnectedAtMs: Long?,
        nowMs: Long,
        gracePeriodMs: Long = RECONNECT_GRACE_MS,
    ): Boolean {
        if (disconnectedAtMs == null) return false
        return (nowMs - disconnectedAtMs) >= gracePeriodMs
    }

    fun remainingGraceMs(
        disconnectedAtMs: Long?,
        nowMs: Long,
        gracePeriodMs: Long = RECONNECT_GRACE_MS,
    ): Long {
        if (disconnectedAtMs == null) return 0L
        return (gracePeriodMs - (nowMs - disconnectedAtMs)).coerceAtLeast(0L)
    }

    fun remainingGraceSeconds(
        disconnectedAtMs: Long?,
        nowMs: Long,
        gracePeriodMs: Long = RECONNECT_GRACE_MS,
    ): Int {
        val ms = remainingGraceMs(disconnectedAtMs, nowMs, gracePeriodMs)
        return ((ms + 999L) / 1000L).toInt()
    }

    fun formatCountdown(remainingSeconds: Int): String {
        val clamped = remainingSeconds.coerceAtLeast(0)
        val minutes = clamped / 60
        val seconds = clamped % 60
        return "%d:%02d".format(minutes, seconds)
    }

    fun canReclaimSeat(
        isBot: Boolean,
        replacedByBotFromHuman: Boolean,
        disconnectedAtMs: Long?,
    ): Boolean = (isBot && replacedByBotFromHuman) || disconnectedAtMs != null

    fun markDisconnected(
        records: Map<String, Record>,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Map<String, Record> {
        if (playerId in records) return records
        return records + (playerId to Record(playerId = playerId, disconnectedAtMs = nowMs, botTakeoverActive = false))
    }

    fun markReconnected(
        records: Map<String, Record>,
        playerId: String,
    ): Map<String, Record> = records - playerId

    /**
     * Evaluates pending disconnect records against [nowMs].
     *
     * @param removeOnExpire If `true`, expired records are pruned from [EvaluationResult.updatedRecords]
     * (useful when bot-takeover state lives on the game state itself). If `false`, expired records
     * remain in the map with [Record.botTakeoverActive] set to `true`.
     */
    fun evaluateTimeouts(
        records: Map<String, Record>,
        nowMs: Long = System.currentTimeMillis(),
        gracePeriodMs: Long = RECONNECT_GRACE_MS,
        removeOnExpire: Boolean = false,
    ): EvaluationResult {
        if (records.isEmpty()) return EvaluationResult(emptySet(), records)
        val updated = records.toMutableMap()
        val expired = linkedSetOf<String>()

        for ((id, rec) in records) {
            if (!rec.botTakeoverActive && hasGraceExpired(rec.disconnectedAtMs, nowMs, gracePeriodMs)) {
                expired.add(id)
                if (removeOnExpire) {
                    updated.remove(id)
                } else {
                    updated[id] = rec.copy(botTakeoverActive = true)
                }
            }
        }
        return if (expired.isEmpty()) {
            EvaluationResult(emptySet(), records)
        } else {
            EvaluationResult(expired, updated)
        }
    }

    fun hudBadgeFor(
        disconnectedAtMs: Long?,
        botTakeoverActive: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        gracePeriodMs: Long = RECONNECT_GRACE_MS,
    ): HudBadgeState = when {
        botTakeoverActive -> HudBadgeState(
            status = SeatStatus.BOT_TAKEOVER,
            remainingSeconds = 0,
            countdownLabel = "0:00",
            labelEn = "Smart Bot",
            labelFa = "ربات هوشمند",
        )
        disconnectedAtMs != null -> {
            val sec = remainingGraceSeconds(disconnectedAtMs, nowMs, gracePeriodMs)
            val formatted = formatCountdown(sec)
            HudBadgeState(
                status = SeatStatus.GRACE_COUNTDOWN,
                remainingSeconds = sec,
                countdownLabel = formatted,
                labelEn = "Reconnecting ($formatted)",
                labelFa = "در حال اتصال مجدد ($formatted)",
            )
        }
        else -> HudBadgeState(
            status = SeatStatus.CONNECTED,
            remainingSeconds = 0,
            countdownLabel = "0:00",
            labelEn = "Online",
            labelFa = "آنلاین",
        )
    }
}
