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
    CONQUER_TERRITORIES,
    WIN_BATTLES,
    CLAIM_CONTINENT,
    TRADE_WAR_CARDS,
    MARS_PLAY_PROJECTS,
    MARS_RAISE_TERRAFORM,
    MARS_CLAIM_MILESTONE,
    DOW_ELIMINATE_ZOMBIES,
    DOW_SCAVENGE_SUPPLIES,
    DOW_CONTRIBUTE_CRISIS,
    SHELEM_WIN_TRICKS,
    SHELEM_FULFILL_CONTRACT,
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

    /**
     * Returns the live consecutive-day streak count relative to [todayKey].
     * A streak stays alive on [todayKey] if the player completed at least one mission
     * today OR yesterday; if 1+ full calendar days were missed, the effective streak is 0.
     */
    fun effectiveStreakDays(todayKey: String = DailyMissionManager.todayKey()): Int {
        if (streakDays <= 0 || lastCompletedDayKey.isBlank()) return 0
        return if (
            lastCompletedDayKey == todayKey ||
            lastCompletedDayKey == DailyMissionManager.previousDayKey(todayKey)
        ) {
            streakDays
        } else {
            0
        }
    }

    /** True when the player has already completed at least one mission on [todayKey]. */
    fun isStreakActiveToday(todayKey: String = DailyMissionManager.todayKey()): Boolean =
        streakDays > 0 && lastCompletedDayKey == todayKey

    /** True when the player has an active streak from yesterday and needs 1 mission today to extend it. */
    fun isStreakAtRiskToday(todayKey: String = DailyMissionManager.todayKey()): Boolean =
        streakDays > 0 && lastCompletedDayKey == DailyMissionManager.previousDayKey(todayKey)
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

    data class TerritoriesConquered(
        override val gameId: String = GameCatalog.RISK_ID,
        val count: Int = 1,
    ) : MissionEvent

    data class BattleWon(
        override val gameId: String = GameCatalog.RISK_ID,
        val count: Int = 1,
    ) : MissionEvent

    data class ContinentClaimed(
        override val gameId: String = GameCatalog.RISK_ID,
        val count: Int = 1,
    ) : MissionEvent

    data class WarCardsTraded(
        override val gameId: String = GameCatalog.RISK_ID,
        val count: Int = 1,
    ) : MissionEvent

    data class MarsProjectPlayed(
        val count: Int = 1,
        override val gameId: String = GameCatalog.MARS_ID,
    ) : MissionEvent

    data class MarsTerraformRaised(
        val steps: Int = 1,
        override val gameId: String = GameCatalog.MARS_ID,
    ) : MissionEvent

    data class MarsMilestoneClaimed(
        val count: Int = 1,
        override val gameId: String = GameCatalog.MARS_ID,
    ) : MissionEvent

    data class DowZombiesEliminated(
        val count: Int = 1,
        override val gameId: String = GameCatalog.DEAD_OF_WINTER_ID,
    ) : MissionEvent

    data class DowSuppliesScavenged(
        val count: Int = 1,
        override val gameId: String = GameCatalog.DEAD_OF_WINTER_ID,
    ) : MissionEvent

    data class DowCrisisContributed(
        val count: Int = 1,
        override val gameId: String = GameCatalog.DEAD_OF_WINTER_ID,
    ) : MissionEvent

    data class ShelemTricksWon(
        val count: Int = 1,
        override val gameId: String = GameCatalog.SHELEM_ID,
    ) : MissionEvent

    data class ShelemContractFulfilled(
        val count: Int = 1,
        override val gameId: String = GameCatalog.SHELEM_ID,
    ) : MissionEvent
}

data class MissionProgressUpdate(
    val updatedState: DailyMissionsState,
    val newlyCompletedTemplates: List<DailyMissionTemplate>,
)

object DailyMissionCatalog {

    const val ANY_GAME_ID = "all_games"

    val all: List<DailyMissionTemplate> = listOf(
        // CROSS-BUNDLE GUILDHALL CHALLENGES (track progress across ALL games in GuildHall)
        DailyMissionTemplate(
            id = "gh_play_any_game",
            gameId = ANY_GAME_ID,
            objectiveType = MissionObjectiveType.PLAY_MATCH,
            difficulty = MissionDifficulty.EASY,
            target = 1,
            coinReward = 75,
            titleEn = "GuildHall Warm-Up",
            titleFa = "گرم‌کردن در تالار صنف",
            descEn = "Complete 1 match in any GuildHall game.",
            descFa = "۱ مسابقه در هر یک از بازی‌های تالار صنف به پایان برسانید.",
        ),
        DailyMissionTemplate(
            id = "gh_play_2_any_games",
            gameId = ANY_GAME_ID,
            objectiveType = MissionObjectiveType.PLAY_MATCH,
            difficulty = MissionDifficulty.MEDIUM,
            target = 2,
            coinReward = 120,
            titleEn = "Bundle Explorer",
            titleFa = "کاوشگر مجموعه",
            descEn = "Finish 2 matches across any games in GuildHall.",
            descFa = "۲ مسابقه در هر یک از بازی‌های تالار صنف کامل کنید.",
        ),
        DailyMissionTemplate(
            id = "gh_win_any_game",
            gameId = ANY_GAME_ID,
            objectiveType = MissionObjectiveType.WIN_MATCH,
            difficulty = MissionDifficulty.EPIC,
            target = 1,
            coinReward = 175,
            titleEn = "GuildHall Champion",
            titleFa = "قهرمان تالار صنف",
            descEn = "Win 1 match in any game across the GuildHall bundle.",
            descFa = "در هر یک از بازی‌های مجموعه تالار صنف برنده شوید.",
        ),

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

        // RISK: GLOBAL CONQUEST DAILY MISSIONS
        DailyMissionTemplate(
            id = "risk_conquer_5_territories",
            gameId = GameCatalog.RISK_ID,
            objectiveType = MissionObjectiveType.CONQUER_TERRITORIES,
            difficulty = MissionDifficulty.EASY,
            target = 5,
            coinReward = 65,
            titleEn = "Frontier Advance",
            titleFa = "پیشروی مرزی",
            descEn = "Conquer 5 enemy territories in Risk: Global Conquest.",
            descFa = "۵ سرزمین دشمن را در بازی ریسک فتح کنید.",
        ),
        DailyMissionTemplate(
            id = "risk_win_3_battles",
            gameId = GameCatalog.RISK_ID,
            objectiveType = MissionObjectiveType.WIN_BATTLES,
            difficulty = MissionDifficulty.EASY,
            target = 3,
            coinReward = 60,
            titleEn = "Battlefield Tactician",
            titleFa = "تاکتیک‌دان میدان نبرد",
            descEn = "Win 3 combat engagements in Risk: Global Conquest.",
            descFa = "در ۳ نبرد در بازی ریسک پیروز شوید.",
        ),
        DailyMissionTemplate(
            id = "risk_trade_1_card_set",
            gameId = GameCatalog.RISK_ID,
            objectiveType = MissionObjectiveType.TRADE_WAR_CARDS,
            difficulty = MissionDifficulty.MEDIUM,
            target = 1,
            coinReward = 95,
            titleEn = "Supply Line Strategist",
            titleFa = "استراتژیست تدارکات",
            descEn = "Trade in 1 Territory Card set for bonus reinforcements in Risk.",
            descFa = "۱ دست کارت سرزمین را برای نیروهای کمکی در ریسک مبادله کنید.",
        ),
        DailyMissionTemplate(
            id = "risk_claim_1_continent",
            gameId = GameCatalog.RISK_ID,
            objectiveType = MissionObjectiveType.CLAIM_CONTINENT,
            difficulty = MissionDifficulty.MEDIUM,
            target = 1,
            coinReward = 115,
            titleEn = "Continental Marshal",
            titleFa = "مارشال قاره",
            descEn = "Control an entire continent at the start of a turn in Risk.",
            descFa = "در شروع یک نوبت در ریسک کنترل کامل یک قاره را در دست داشته باشید.",
        ),
        DailyMissionTemplate(
            id = "risk_conquer_12_territories",
            gameId = GameCatalog.RISK_ID,
            objectiveType = MissionObjectiveType.CONQUER_TERRITORIES,
            difficulty = MissionDifficulty.EPIC,
            target = 12,
            coinReward = 145,
            titleEn = "Grand Campaigner",
            titleFa = "فرمانده لشکرکشی بزرگ",
            descEn = "Conquer 12 territories across your Risk campaigns.",
            descFa = "۱۲ سرزمین را در نبردهای ریسک فتح کنید.",
        ),
        DailyMissionTemplate(
            id = "risk_win_1_match",
            gameId = GameCatalog.RISK_ID,
            objectiveType = MissionObjectiveType.WIN_MATCH,
            difficulty = MissionDifficulty.EPIC,
            target = 1,
            coinReward = 170,
            titleEn = "World Conqueror",
            titleFa = "فاتح جهان",
            descEn = "Win 1 match of Risk: Global Conquest (Domination or Secret Mission).",
            descFa = "۱ مسابقه ریسک: فتح جهان (سلطه جهانی یا مأموریت مخفی) را ببرید.",
        ),

        // TERRAFORMING MARS DAILY MISSIONS
        DailyMissionTemplate(
            id = "mars_play_5_projects",
            gameId = GameCatalog.MARS_ID,
            objectiveType = MissionObjectiveType.MARS_PLAY_PROJECTS,
            difficulty = MissionDifficulty.EASY,
            target = 5,
            coinReward = 65,
            titleEn = "Martian Engineer",
            titleFa = "مهندس مریخی",
            descEn = "Play 5 Project Cards in Terraforming Mars.",
            descFa = "۵ کارت پروژه در بازی زمینی‌سازی مریخ اجرا کنید.",
        ),
        DailyMissionTemplate(
            id = "mars_raise_terraform_5",
            gameId = GameCatalog.MARS_ID,
            objectiveType = MissionObjectiveType.MARS_RAISE_TERRAFORM,
            difficulty = MissionDifficulty.EASY,
            target = 5,
            coinReward = 70,
            titleEn = "Atmospheric Pioneer",
            titleFa = "پیشگام جوّسازی",
            descEn = "Raise Temperature, Oxygen, or Oceans 5 times in Terraforming Mars.",
            descFa = "۵ گام دما، اکسیژن یا اقیانوس‌ها را در زمینی‌سازی مریخ افزایش دهید.",
        ),
        DailyMissionTemplate(
            id = "mars_claim_1_milestone",
            gameId = GameCatalog.MARS_ID,
            objectiveType = MissionObjectiveType.MARS_CLAIM_MILESTONE,
            difficulty = MissionDifficulty.MEDIUM,
            target = 1,
            coinReward = 105,
            titleEn = "Tharsis Trailblazer",
            titleFa = "پیشرو تارسیس",
            descEn = "Claim 1 Milestone in Terraforming Mars.",
            descFa = "۱ افتخار (Milestone) را در زمینی‌سازی مریخ تصاحب کنید.",
        ),
        DailyMissionTemplate(
            id = "mars_play_1_match",
            gameId = GameCatalog.MARS_ID,
            objectiveType = MissionObjectiveType.PLAY_MATCH,
            difficulty = MissionDifficulty.MEDIUM,
            target = 1,
            coinReward = 115,
            titleEn = "Red Planet Expedition",
            titleFa = "سفر سیاره سرخ",
            descEn = "Complete 1 match of Terraforming Mars (Solo or Multiplayer).",
            descFa = "۱ بازی زمینی‌سازی مریخ (تک‌نفره یا چندنفره) را به پایان برسانید.",
        ),
        DailyMissionTemplate(
            id = "mars_win_1_match",
            gameId = GameCatalog.MARS_ID,
            objectiveType = MissionObjectiveType.WIN_MATCH,
            difficulty = MissionDifficulty.EPIC,
            target = 1,
            coinReward = 175,
            titleEn = "Architect of Mars",
            titleFa = "معمار مریخ",
            descEn = "Win 1 match of Terraforming Mars (Multiplayer or 14-Gen Solo).",
            descFa = "در ۱ مسابقه زمینی‌سازی مریخ (چندنفره یا تک‌نفره ۱۴ نسلی) پیروز شوید.",
        ),

        // DEAD OF WINTER DAILY MISSIONS
        DailyMissionTemplate(
            id = "dow_eliminate_4_zombies",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
            objectiveType = MissionObjectiveType.DOW_ELIMINATE_ZOMBIES,
            difficulty = MissionDifficulty.EASY,
            target = 4,
            coinReward = 65,
            titleEn = "Perimeter Sweeper",
            titleFa = "پاکساز حصار کلنی",
            descEn = "Eliminate 4 zombies across your Dead of Winter turns.",
            descFa = "۴ زامبی را در نوبت‌های خود در زمستان مرگبار نابود کنید.",
        ),
        DailyMissionTemplate(
            id = "dow_scavenge_4_supplies",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
            objectiveType = MissionObjectiveType.DOW_SCAVENGE_SUPPLIES,
            difficulty = MissionDifficulty.EASY,
            target = 4,
            coinReward = 60,
            titleEn = "Frostbite Scavenger",
            titleFa = "جستجوگر یخبندان",
            descEn = "Complete 4 location searches in Dead of Winter.",
            descFa = "۴ بار مکان‌های بیرونی را در زمستان مرگبار جستجو کنید.",
        ),
        DailyMissionTemplate(
            id = "dow_contribute_3_crisis",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
            objectiveType = MissionObjectiveType.DOW_CONTRIBUTE_CRISIS,
            difficulty = MissionDifficulty.MEDIUM,
            target = 3,
            coinReward = 100,
            titleEn = "Colony Quartermaster",
            titleFa = "تدارکاتچی کلنی",
            descEn = "Contribute 3 supply cards to active Crisis objectives.",
            descFa = "۳ کارت تدارکات به بحران‌های فعال کلنی اضافه کنید.",
        ),
        DailyMissionTemplate(
            id = "dow_play_1_match",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
            objectiveType = MissionObjectiveType.PLAY_MATCH,
            difficulty = MissionDifficulty.MEDIUM,
            target = 1,
            coinReward = 115,
            titleEn = "Winter Watch",
            titleFa = "نگهبان زمستان",
            descEn = "Finish 1 full match of Dead of Winter.",
            descFa = "۱ مسابقه کامل زمستان مرگبار را به پایان برسانید.",
        ),
        DailyMissionTemplate(
            id = "dow_win_1_match",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
            objectiveType = MissionObjectiveType.WIN_MATCH,
            difficulty = MissionDifficulty.EPIC,
            target = 1,
            coinReward = 175,
            titleEn = "Colony Survivor",
            titleFa = "بازمانده کلنی",
            descEn = "Achieve your objective and win 1 match of Dead of Winter.",
            descFa = "هدف خود را محقق کرده و ۱ مسابقه زمستان مرگبار را ببرید.",
        ),

        // SHELEM DAILY MISSIONS
        DailyMissionTemplate(
            id = "shelem_win_6_tricks",
            gameId = GameCatalog.SHELEM_ID,
            objectiveType = MissionObjectiveType.SHELEM_WIN_TRICKS,
            difficulty = MissionDifficulty.EASY,
            target = 6,
            coinReward = 60,
            titleEn = "Trick Collector",
            titleFa = "دست‌جمع‌کن",
            descEn = "Win 6 tricks at the Shelem card table.",
            descFa = "۶ دست را در میز بازی شلم ببرید.",
        ),
        DailyMissionTemplate(
            id = "shelem_play_1_match",
            gameId = GameCatalog.SHELEM_ID,
            objectiveType = MissionObjectiveType.PLAY_MATCH,
            difficulty = MissionDifficulty.EASY,
            target = 1,
            coinReward = 70,
            titleEn = "Card Parlor Regular",
            titleFa = "یار همیشگی میز شلم",
            descEn = "Complete 1 full match of Shelem.",
            descFa = "۱ مسابقه کامل شلم را به پایان برسانید.",
        ),
        DailyMissionTemplate(
            id = "shelem_fulfill_2_contracts",
            gameId = GameCatalog.SHELEM_ID,
            objectiveType = MissionObjectiveType.SHELEM_FULFILL_CONTRACT,
            difficulty = MissionDifficulty.MEDIUM,
            target = 2,
            coinReward = 105,
            titleEn = "Bold Bidder",
            titleFa = "خواننده جسور",
            descEn = "Make your bid contract 2 times as declarer in Shelem.",
            descFa = "۲ بار خوانش خود را در شلم با موفقیت کامل کنید.",
        ),
        DailyMissionTemplate(
            id = "shelem_fulfill_4_contracts",
            gameId = GameCatalog.SHELEM_ID,
            objectiveType = MissionObjectiveType.SHELEM_FULFILL_CONTRACT,
            difficulty = MissionDifficulty.EPIC,
            target = 4,
            coinReward = 155,
            titleEn = "Master of the Contract",
            titleFa = "استاد خوانش",
            descEn = "Fulfill 4 declared contracts across your Shelem hands.",
            descFa = "۴ قرارداد خوانش را در دست‌های شلم با موفقیت به سرانجام برسانید.",
        ),
        DailyMissionTemplate(
            id = "shelem_win_1_match",
            gameId = GameCatalog.SHELEM_ID,
            objectiveType = MissionObjectiveType.WIN_MATCH,
            difficulty = MissionDifficulty.EPIC,
            target = 1,
            coinReward = 170,
            titleEn = "Shelem Sovereign",
            titleFa = "سلطان شلم",
            descEn = "Win 1 match of Shelem (3P, 4P Partnership, or 5P).",
            descFa = "۱ مسابقه شلم (۳ نفره، ۴ نفره تیمی یا ۵ نفره) را ببرید.",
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
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = nowEpochMs
        }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    /**
     * Returns the UTC calendar day immediately preceding [dayKey] ("YYYY-MM-DD"),
     * correctly handling month, year, and leap-year boundaries.
     */
    fun previousDayKey(dayKey: String): String {
        val parts = dayKey.split("-")
        if (parts.size != 3) return ""
        val y = parts[0].toIntOrNull() ?: return ""
        val m = parts[1].toIntOrNull() ?: return ""
        val d = parts[2].toIntOrNull() ?: return ""
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    /**
     * Credits today's Daily Streak when the user completes at least one mission on [dayKey].
     * - Already credited on [dayKey]: keeps current streak unchanged (idempotent).
     * - Last completed on yesterday ([previousDayKey]): increments consecutive streak by +1.
     * - First completion or missed 1+ days: starts a fresh 1-day streak today.
     */
    fun recordDailyStreakActivity(
        state: DailyMissionsState,
        dayKey: String = todayKey(),
    ): DailyMissionsState {
        if (state.lastCompletedDayKey == dayKey) {
            return if (state.streakDays >= 1) state else state.copy(streakDays = 1)
        }
        val yesterday = previousDayKey(dayKey)
        val nextStreak = if (state.lastCompletedDayKey == yesterday && state.streakDays > 0) {
            state.streakDays + 1
        } else {
            1
        }
        return state.copy(
            streakDays = nextStreak,
            lastCompletedDayKey = dayKey,
        )
    }

    /**
     * Returns hours and minutes remaining until the next UTC midnight mission refresh.
     */
    fun timeUntilReset(nowEpochMs: Long = System.currentTimeMillis()): Pair<Int, Int> {
        val utc = java.util.TimeZone.getTimeZone("UTC")
        val cal = Calendar.getInstance(utc).apply { timeInMillis = nowEpochMs }
        val nextMidnight = Calendar.getInstance(utc).apply {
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
     * Ensures [state] has 3 fresh randomized missions for [dayKey] and expires any broken streak
     * if more than 1 calendar day has elapsed since [DailyMissionsState.lastCompletedDayKey].
     */
    fun ensureDailyMissions(
        state: DailyMissionsState,
        dayKey: String = todayKey(),
        seed: Long = dayKey.hashCode().toLong() * 31L + System.nanoTime(),
    ): DailyMissionsState {
        val normalizedStreak = state.effectiveStreakDays(dayKey)
        val validExisting = state.missions.filter { DailyMissionCatalog.byId(it.templateId) != null }
        if (state.dayKey == dayKey && validExisting.size == DAILY_MISSION_COUNT) {
            return if (validExisting.size == state.missions.size && normalizedStreak == state.streakDays) {
                state
            } else {
                state.copy(
                    missions = validExisting,
                    streakDays = normalizedStreak,
                )
            }
        }
        val picked = pickBalancedRandomMissions(seed = seed, excludeTemplateIds = emptySet())
        return state.copy(
            dayKey = dayKey,
            rerollCount = 0,
            dailyBonusClaimed = false,
            streakDays = normalizedStreak,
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
            val gameMatches = tpl.gameId == DailyMissionCatalog.ANY_GAME_ID || tpl.gameId == event.gameId
            if (!gameMatches || entry.claimed || entry.progress >= tpl.target) {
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

        val baseUpdated = current.copy(missions = updatedMissions)
        val withStreak = if (newlyCompleted.isNotEmpty()) {
            recordDailyStreakActivity(baseUpdated, dayKey = dayKey)
        } else {
            baseUpdated
        }

        return MissionProgressUpdate(
            updatedState = withStreak,
            newlyCompletedTemplates = newlyCompleted,
        )
    }

    /**
     * Claims a completed mission's Guild Coin reward and ensures today's Daily Streak is credited.
     * Returns null if not eligible.
     */
    fun claimMission(
        state: DailyMissionsState,
        templateId: String,
        dayKey: String = state.dayKey.ifBlank { todayKey() },
    ): Pair<DailyMissionsState, Int>? {
        val idx = state.missions.indexOfFirst { it.templateId == templateId }
        if (idx < 0) return null
        val entry = state.missions[idx]
        val tpl = DailyMissionCatalog.byId(templateId) ?: return null
        if (entry.claimed || entry.progress < tpl.target) return null

        val updatedMissions = state.missions.mapIndexed { i, m ->
            if (i == idx) m.copy(claimed = true) else m
        }
        val claimedState = state.copy(
            missions = updatedMissions,
            guildCoins = state.guildCoins + tpl.coinReward,
            totalMissionsCompleted = state.totalMissionsCompleted + 1,
        )
        val nextState = recordDailyStreakActivity(claimedState, dayKey = dayKey)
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
        val withChest = state.copy(
            guildCoins = state.guildCoins + DAILY_CHEST_BONUS_COINS,
            dailyBonusClaimed = true,
        )
        val nextState = recordDailyStreakActivity(withChest, dayKey = dayKey)
        return nextState to DAILY_CHEST_BONUS_COINS
    }

    /**
     * Deterministically merges local (DataStore/offline) and remote (Firestore) Daily Missions
     * states so players never lose coins, streaks, or mission progress across devices or offline play.
     */
    fun mergeStates(
        local: DailyMissionsState,
        remote: DailyMissionsState,
        dayKey: String = todayKey(),
    ): DailyMissionsState {
        val mergedCoins = maxOf(local.guildCoins, remote.guildCoins)
        val mergedCompleted = maxOf(local.totalMissionsCompleted, remote.totalMissionsCompleted)

        val validDayRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
        val localLast = local.lastCompletedDayKey.takeIf { validDayRegex.matches(it) }.orEmpty()
        val remoteLast = remote.lastCompletedDayKey.takeIf { validDayRegex.matches(it) }.orEmpty()
        val (mergedLastCompleted, mergedStreak) = when {
            localLast.isEmpty() && remoteLast.isEmpty() -> "" to 0
            localLast == remoteLast -> localLast to maxOf(local.streakDays, remote.streakDays)
            localLast > remoteLast -> localLast to local.streakDays
            else -> remoteLast to remote.streakDays
        }

        val baseState = when {
            remote.dayKey == dayKey && local.dayKey == dayKey -> {
                val localById = local.missions.associateBy { it.templateId }
                val mergedMissions = if (remote.missions.isNotEmpty()) {
                    remote.missions.map { r ->
                        val l = localById[r.templateId]
                        if (l != null) {
                            r.copy(
                                progress = maxOf(r.progress, l.progress),
                                claimed = r.claimed || l.claimed,
                            )
                        } else {
                            r
                        }
                    }
                } else {
                    local.missions
                }
                remote.copy(
                    rerollCount = maxOf(local.rerollCount, remote.rerollCount).coerceAtMost(MAX_DAILY_REROLLS),
                    dailyBonusClaimed = local.dailyBonusClaimed || remote.dailyBonusClaimed,
                    missions = mergedMissions,
                )
            }
            remote.dayKey == dayKey -> remote
            local.dayKey == dayKey -> local
            remote.dayKey >= local.dayKey -> remote
            else -> local
        }

        val combined = baseState.copy(
            guildCoins = mergedCoins,
            totalMissionsCompleted = mergedCompleted,
            streakDays = mergedStreak,
            lastCompletedDayKey = mergedLastCompleted,
        )
        return ensureDailyMissions(combined, dayKey = dayKey)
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
        MissionObjectiveType.CONQUER_TERRITORIES -> when (event) {
            is MissionEvent.TerritoriesConquered -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.WIN_BATTLES -> when (event) {
            is MissionEvent.BattleWon -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.CLAIM_CONTINENT -> when (event) {
            is MissionEvent.ContinentClaimed -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.TRADE_WAR_CARDS -> when (event) {
            is MissionEvent.WarCardsTraded -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.MARS_PLAY_PROJECTS -> when (event) {
            is MissionEvent.MarsProjectPlayed -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.MARS_RAISE_TERRAFORM -> when (event) {
            is MissionEvent.MarsTerraformRaised -> event.steps.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.MARS_CLAIM_MILESTONE -> when (event) {
            is MissionEvent.MarsMilestoneClaimed -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.DOW_ELIMINATE_ZOMBIES -> when (event) {
            is MissionEvent.DowZombiesEliminated -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.DOW_SCAVENGE_SUPPLIES -> when (event) {
            is MissionEvent.DowSuppliesScavenged -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.DOW_CONTRIBUTE_CRISIS -> when (event) {
            is MissionEvent.DowCrisisContributed -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.SHELEM_WIN_TRICKS -> when (event) {
            is MissionEvent.ShelemTricksWon -> event.count.coerceAtLeast(0)
            else -> 0
        }
        MissionObjectiveType.SHELEM_FULFILL_CONTRACT -> when (event) {
            is MissionEvent.ShelemContractFulfilled -> event.count.coerceAtLeast(0)
            else -> 0
        }
    }
}
