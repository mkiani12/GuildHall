package com.example.core.missions

import com.example.core.registry.GameCatalog
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

enum class MissionDifficulty {
    EASY,
    MEDIUM,
    EPIC,
}

enum class MissionObjectiveType {
    WIN_MATCH,
    PLAY_MATCH,
    CLOSE_TRADES,
    BUILD_SHOPS,
    COMPLETE_MONOPOLY,
    SPEND_TRADE_CASH,
    CLAIM_PLOTS,
    COLLECT_INCOME_ROUNDS,
    COMPLETE_TUTORIAL,
}

data class DailyMissionTemplate(
    val id: String,
    val gameId: String = GameCatalog.CHINATOWN_ID,
    val objectiveType: MissionObjectiveType,
    val difficulty: MissionDifficulty,
    val target: Int,
    val coinReward: Int,
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
    val isCurrencyTarget: Boolean = false,
) {
    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun description(isPersian: Boolean): String = if (isPersian) descFa else descEn
}

data class DailyMissionProgress(
    val templateId: String,
    val progress: Int = 0,
    val claimed: Boolean = false,
)

data class DailyMissionsState(
    val dayKey: String = "",
    val rerollCount: Int = 0,
    val missions: List<DailyMissionProgress> = emptyList(),
    val guildCoins: Int = 0,
    val totalMissionsCompleted: Int = 0,
    val dailyBonusClaimed: Boolean = false,
    val streakDays: Int = 0,
    val lastCompletedDayKey: String = "",
) {
    val canRerollToday: Boolean
        get() = rerollCount < DailyMissionManager.MAX_DAILY_REROLLS &&
            missions.any { !it.claimed }

    val claimedCount: Int
        get() = missions.count { it.claimed }

    val readyToClaimCount: Int
        get() = missions.count { entry ->
            val tpl = DailyMissionCatalog.byId(entry.templateId)
            tpl != null && entry.progress >= tpl.target && !entry.claimed
        }

    val allMissionsClaimed: Boolean
        get() = missions.isNotEmpty() && missions.all { it.claimed }

    val canClaimDailyChest: Boolean
        get() = allMissionsClaimed && !dailyBonusClaimed
}

sealed interface MissionEvent {
    val gameId: String

    data class LotsClaimed(
        override val gameId: String = GameCatalog.CHINATOWN_ID,
        val count: Int,
    ) : MissionEvent

    data class ShopPlaced(
        override val gameId: String = GameCatalog.CHINATOWN_ID,
        val count: Int = 1,
    ) : MissionEvent

    data class TradeClosed(
        override val gameId: String = GameCatalog.CHINATOWN_ID,
        val cashSpent: Int = 0,
    ) : MissionEvent

    data class IncomeCollected(
        override val gameId: String = GameCatalog.CHINATOWN_ID,
    ) : MissionEvent

    data class MatchFinished(
        override val gameId: String = GameCatalog.CHINATOWN_ID,
        val won: Boolean,
        val completedMonopolies: Int,
        val dealsClosed: Int = 0,
        val cashSpent: Int = 0,
    ) : MissionEvent

    data class TutorialCompleted(
        override val gameId: String = GameCatalog.CHINATOWN_ID,
    ) : MissionEvent
}

data class MissionProgressUpdate(
    val updatedState: DailyMissionsState,
    val newlyCompletedTemplates: List<DailyMissionTemplate>,
)

object DailyMissionCatalog {

    val all: List<DailyMissionTemplate> = listOf(
        // EASY tier (quick in-match goals)
        DailyMissionTemplate(
            id = "ct_claim_5_lots",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.CLAIM_PLOTS,
            difficulty = MissionDifficulty.EASY,
            target = 5,
            coinReward = 60,
            titleEn = "Land Surveyor",
            titleFa = "مساح زمین",
            descEn = "Claim 5 building deeds in Chinatown 1965.",
            descFa = "۵ سند زمین در محله چینی‌ها ۱۹۶۵ تصاحب کنید.",
        ),
        DailyMissionTemplate(
            id = "ct_build_4_shops",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.BUILD_SHOPS,
            difficulty = MissionDifficulty.EASY,
            target = 4,
            coinReward = 70,
            titleEn = "Storefront Opener",
            titleFa = "افتتاح مغازه‌ها",
            descEn = "Build 4 shop tiles on your Mott Street plots.",
            descFa = "۴ کاشی مغازه روی زمین‌های خود در خیابان مات بسازید.",
        ),
        DailyMissionTemplate(
            id = "ct_collect_2_income",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.COLLECT_INCOME_ROUNDS,
            difficulty = MissionDifficulty.EASY,
            target = 2,
            coinReward = 65,
            titleEn = "Ledger Collector",
            titleFa = "حسابدار سالانه",
            descEn = "Collect annual business income 2 times in Chinatown.",
            descFa = "۲ بار دفتر درآمد سالانه را در محله چینی‌ها جمع‌آوری کنید.",
        ),
        DailyMissionTemplate(
            id = "ct_tutorial_refresh",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.COMPLETE_TUTORIAL,
            difficulty = MissionDifficulty.EASY,
            target = 1,
            coinReward = 50,
            titleEn = "Mott Street Scholar",
            titleFa = "شاگرد خیابان مات",
            descEn = "Complete the interactive Chinatown tutorial.",
            descFa = "آموزش تعاملی محله چینی‌ها را کامل کنید.",
        ),

        // MEDIUM tier (active trading & expansion)
        DailyMissionTemplate(
            id = "ct_close_2_trades",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.CLOSE_TRADES,
            difficulty = MissionDifficulty.MEDIUM,
            target = 2,
            coinReward = 95,
            titleEn = "Shrewd Negotiator",
            titleFa = "مذاکره‌کننده زیرک",
            descEn = "Close 2 deals at the Chinatown Trade Desk.",
            descFa = "۲ معامله موفق روی میز معامله محله چینی‌ها ببندید.",
        ),
        DailyMissionTemplate(
            id = "ct_spend_50k_trades",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.SPEND_TRADE_CASH,
            difficulty = MissionDifficulty.MEDIUM,
            target = 50_000,
            coinReward = 100,
            titleEn = "Cash Broker",
            titleFa = "کارگزار نقدی",
            descEn = "Spend $50,000 in cash across Chinatown trade offers.",
            descFa = "۵۰٬۰۰۰ دلار نقد در معاملات محله چینی‌ها خرج کنید.",
            isCurrencyTarget = true,
        ),
        DailyMissionTemplate(
            id = "ct_build_7_shops",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.BUILD_SHOPS,
            difficulty = MissionDifficulty.MEDIUM,
            target = 7,
            coinReward = 110,
            titleEn = "District Developer",
            titleFa = "توسعه‌دهنده محله",
            descEn = "Place 7 business tiles across Chinatown blocks.",
            descFa = "۷ کاشی کسب‌وکار در بلوک‌های محله چینی‌ها بچینید.",
        ),
        DailyMissionTemplate(
            id = "ct_play_1_match",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.PLAY_MATCH,
            difficulty = MissionDifficulty.MEDIUM,
            target = 1,
            coinReward = 115,
            titleEn = "Six-Year Merchant",
            titleFa = "تاجر شش‌ساله",
            descEn = "Finish 1 full 6-year match of Chinatown 1965.",
            descFa = "۱ بازی کامل ۶ ساله محله چینی‌ها را به پایان برسانید.",
        ),

        // EPIC tier (signature daily challenges)
        DailyMissionTemplate(
            id = "ct_win_1_match",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.WIN_MATCH,
            difficulty = MissionDifficulty.EPIC,
            target = 1,
            coinReward = 160,
            titleEn = "Win One Game of Chinatown",
            titleFa = "برد در محله چینی‌ها",
            descEn = "Claim 1st place in a match of Chinatown 1965.",
            descFa = "مقام اول را در یک بازی محله چینی‌ها ۱۹۶۵ کسب کنید.",
        ),
        DailyMissionTemplate(
            id = "ct_complete_1_monopoly",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.COMPLETE_MONOPOLY,
            difficulty = MissionDifficulty.EPIC,
            target = 1,
            coinReward = 140,
            titleEn = "Chain Architect",
            titleFa = "معمار انحصار",
            descEn = "Complete a full-size adjacent business chain in Chinatown.",
            descFa = "یک زنجیره کسب‌وکار کامل در محله چینی‌ها تکمیل کنید.",
        ),
        DailyMissionTemplate(
            id = "ct_close_4_trades",
            gameId = GameCatalog.CHINATOWN_ID,
            objectiveType = MissionObjectiveType.CLOSE_TRADES,
            difficulty = MissionDifficulty.EPIC,
            target = 4,
            coinReward = 150,
            titleEn = "Deal Maker",
            titleFa = "استاد معاملات",
            descEn = "Close 4 deals at the Trade Desk in Chinatown.",
            descFa = "۴ معامله روی میز معامله محله چینی‌ها نهایی کنید.",
        ),
    )

    private val byIdMap: Map<String, DailyMissionTemplate> = all.associateBy { it.id }

    fun byId(id: String): DailyMissionTemplate? = byIdMap[id]
}

object DailyMissionManager {

    const val DAILY_MISSION_COUNT = 3
    const val DAILY_CHEST_BONUS_COINS = 100
    const val MAX_DAILY_REROLLS = 1

    fun todayKey(nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    /**
     * Returns hours and minutes remaining until the next local midnight mission refresh.
     */
    fun timeUntilReset(nowEpochMs: Long = System.currentTimeMillis()): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
        val nextMidnight = Calendar.getInstance().apply {
            timeInMillis = nowEpochMs
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val remainingMinutes = ((nextMidnight.timeInMillis - cal.timeInMillis) / 60_000L)
            .coerceAtLeast(1L)
            .toInt()
        return (remainingMinutes / 60) to (remainingMinutes % 60)
    }

    /**
     * Ensures [state] has 3 fresh randomized missions for [dayKey].
     * Preserves guildCoins, streak, and totalMissionsCompleted across day rollovers.
     */
    fun ensureDailyMissions(
        state: DailyMissionsState,
        dayKey: String = todayKey(),
        seed: Long = dayKey.hashCode().toLong() * 31L + System.nanoTime(),
    ): DailyMissionsState {
        val validExisting = state.missions.filter { DailyMissionCatalog.byId(it.templateId) != null }
        if (state.dayKey == dayKey && validExisting.size == DAILY_MISSION_COUNT) {
            return if (validExisting.size == state.missions.size) state else state.copy(missions = validExisting)
        }
        val picked = pickBalancedRandomMissions(seed = seed, excludeTemplateIds = emptySet())
        return state.copy(
            dayKey = dayKey,
            rerollCount = 0,
            dailyBonusClaimed = false,
            missions = picked.map { DailyMissionProgress(templateId = it.id) },
        )
    }

    /**
     * Shuffles unclaimed missions once per day into fresh randomized challenges from the pool,
     * preserving any already claimed missions and avoiding duplicate objective types.
     */
    fun rerollUnclaimedMissions(
        state: DailyMissionsState,
        seed: Long = System.nanoTime(),
    ): DailyMissionsState {
        if (!state.canRerollToday) return state
        val keptClaimed = state.missions.filter { it.claimed }
        val keptObjectives = keptClaimed
            .mapNotNull { DailyMissionCatalog.byId(it.templateId)?.objectiveType }
            .toMutableSet()
        val oldIds = state.missions.map { it.templateId }.toSet()
        val needed = (DAILY_MISSION_COUNT - keptClaimed.size).coerceAtLeast(0)
        val rng = Random(seed)

        val candidates = DailyMissionCatalog.all
            .filter { it.id !in oldIds && it.objectiveType !in keptObjectives }
            .shuffled(rng)

        val chosen = mutableListOf<DailyMissionTemplate>()
        for (tpl in candidates) {
            if (chosen.size >= needed) break
            if (tpl.objectiveType !in keptObjectives) {
                chosen.add(tpl)
                keptObjectives.add(tpl.objectiveType)
            }
        }
        // Fallback if pool excluding oldIds wasn't large enough
        if (chosen.size < needed) {
            val fallback = DailyMissionCatalog.all
                .filter { tpl -> tpl.id !in chosen.map { it.id } && tpl.id !in keptClaimed.map { it.templateId } }
                .shuffled(rng)
            for (tpl in fallback) {
                if (chosen.size >= needed) break
                if (tpl.objectiveType !in keptObjectives) {
                    chosen.add(tpl)
                    keptObjectives.add(tpl.objectiveType)
                }
            }
        }

        val combined = keptClaimed + chosen.map { DailyMissionProgress(templateId = it.id) }
        return state.copy(
            rerollCount = state.rerollCount + 1,
            missions = combined.take(DAILY_MISSION_COUNT),
        )
    }

    /**
     * Applies a real gameplay [event] to active daily missions and returns the updated state
     * along with any missions that crossed 100% completion on this event.
     */
    fun applyEvent(
        state: DailyMissionsState,
        event: MissionEvent,
        dayKey: String = todayKey(),
    ): MissionProgressUpdate {
        val current = ensureDailyMissions(state, dayKey)
        val newlyCompleted = mutableListOf<DailyMissionTemplate>()

        val updatedMissions = current.missions.map { entry ->
            val tpl = DailyMissionCatalog.byId(entry.templateId) ?: return@map entry
            if (tpl.gameId != event.gameId || entry.claimed || entry.progress >= tpl.target) {
                return@map entry
            }
            val delta = deltaForEvent(tpl.objectiveType, event)
            if (delta <= 0) return@map entry

            val nextProgress = (entry.progress + delta).coerceAtMost(tpl.target)
            if (entry.progress < tpl.target && nextProgress >= tpl.target) {
                newlyCompleted.add(tpl)
            }
            entry.copy(progress = nextProgress)
        }

        return MissionProgressUpdate(
            updatedState = current.copy(missions = updatedMissions),
            newlyCompletedTemplates = newlyCompleted,
        )
    }

    /**
     * Claims a completed mission's Guild Coin reward. Returns null if not eligible.
     */
    fun claimMission(
        state: DailyMissionsState,
        templateId: String,
    ): Pair<DailyMissionsState, Int>? {
        val idx = state.missions.indexOfFirst { it.templateId == templateId }
        if (idx < 0) return null
        val entry = state.missions[idx]
        val tpl = DailyMissionCatalog.byId(templateId) ?: return null
        if (entry.claimed || entry.progress < tpl.target) return null

        val updatedMissions = state.missions.mapIndexed { i, m ->
            if (i == idx) m.copy(claimed = true) else m
        }
        val nextState = state.copy(
            missions = updatedMissions,
            guildCoins = state.guildCoins + tpl.coinReward,
            totalMissionsCompleted = state.totalMissionsCompleted + 1,
        )
        return nextState to tpl.coinReward
    }

    /**
     * Claims the +100 Guild Coins Daily Chest Bonus once all 3 missions are claimed.
     */
    fun claimDailyChestBonus(
        state: DailyMissionsState,
        dayKey: String = todayKey(),
    ): Pair<DailyMissionsState, Int>? {
        if (!state.canClaimDailyChest) return null
        val nextStreak = if (state.lastCompletedDayKey == dayKey) {
            state.streakDays.coerceAtLeast(1)
        } else {
            state.streakDays + 1
        }
        val nextState = state.copy(
            guildCoins = state.guildCoins + DAILY_CHEST_BONUS_COINS,
            dailyBonusClaimed = true,
            streakDays = nextStreak,
            lastCompletedDayKey = dayKey,
        )
        return nextState to DAILY_CHEST_BONUS_COINS
    }

    private fun pickBalancedRandomMissions(
        seed: Long,
        excludeTemplateIds: Set<String>,
    ): List<DailyMissionTemplate> {
        val rng = Random(seed)
        val chosen = mutableListOf<DailyMissionTemplate>()
        val usedObjectives = mutableSetOf<MissionObjectiveType>()

        // Pick one Easy, one Medium, and one Epic challenge with distinct objective types
        for (tier in listOf(MissionDifficulty.EASY, MissionDifficulty.MEDIUM, MissionDifficulty.EPIC)) {
            val tierPool = DailyMissionCatalog.all
                .filter { it.difficulty == tier && it.id !in excludeTemplateIds && it.objectiveType !in usedObjectives }
                .shuffled(rng)
            val picked = tierPool.firstOrNull()
            if (picked != null) {
                chosen.add(picked)
                usedObjectives.add(picked.objectiveType)
            }
        }

        // Fill up to DAILY_MISSION_COUNT if any tier was exhausted
        if (chosen.size < DAILY_MISSION_COUNT) {
            val remaining = DailyMissionCatalog.all
                .filter { it.id !in excludeTemplateIds && it.objectiveType !in usedObjectives }
                .shuffled(rng)
            for (tpl in remaining) {
                if (chosen.size >= DAILY_MISSION_COUNT) break
                chosen.add(tpl)
                usedObjectives.add(tpl.objectiveType)
            }
        }
        return chosen
    }

    private fun deltaForEvent(
        objective: MissionObjectiveType,
        event: MissionEvent,
    ): Int = when (objective) {
        MissionObjectiveType.CLAIM_PLOTS -> when (event) {
            is MissionEvent.LotsClaimed -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.BUILD_SHOPS -> when (event) {
            is MissionEvent.ShopPlaced -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.CLOSE_TRADES -> when (event) {
            is MissionEvent.TradeClosed -> 1
            else -> 0
        }
        MissionObjectiveType.SPEND_TRADE_CASH -> when (event) {
            is MissionEvent.TradeClosed -> event.cashSpent.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.COLLECT_INCOME_ROUNDS -> when (event) {
            is MissionEvent.IncomeCollected -> 1
            else -> 0
        }
        MissionObjectiveType.PLAY_MATCH -> when (event) {
            is MissionEvent.MatchFinished -> 1
            else -> 0
        }
        MissionObjectiveType.WIN_MATCH -> when (event) {
            is MissionEvent.MatchFinished -> if (event.won) 1 else 0
            else -> 0
        }
        MissionObjectiveType.COMPLETE_MONOPOLY -> when (event) {
            is MissionEvent.MatchFinished -> event.completedMonopolies.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.COMPLETE_TUTORIAL -> when (event) {
            is MissionEvent.TutorialCompleted -> 1
            else -> 0
        }
    }
}
