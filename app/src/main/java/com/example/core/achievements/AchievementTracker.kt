package com.example.core.achievements

import com.example.core.registry.GameCatalog
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState

enum class AchievementTier {
    BRONZE,
    SILVER,
    GOLD,
    IMPERIAL,
}

enum class AchievementId {
    FIRST_MONOPOLY,
    BIG_SPENDER,
    MASTER_TRADER,
    GRAND_RESTAURATEUR,
    MOTT_STREET_TYCOON,
    EMPIRE_ARCHITECT,
    BLOCK_BARON,
    FIRST_VICTORY,
    HIGH_ROLLER_YEAR,
    VETERAN_MERCHANT,
    RISK_FIRST_CONQUEST,
    RISK_CONTINENT_MARSHAL,
    RISK_CARD_STRATEGIST,
    RISK_BLITZ_COMMANDER,
    RISK_GLOBAL_VICTOR,
    MARS_FIRST_MISSION,
    MARS_TERRAFORM_MASTER,
    MARS_SOLO_CONQUEROR,
    MARS_MILESTONE_HUNTER,
    MARS_VP_CENTURY,
    DOW_FIRST_SURVIVAL,
    DOW_COLONY_GUARDIAN,
    DOW_BETRAYER_VICTORY,
    DOW_ZOMBIE_SLAYER,
    DOW_EXILE_JUSTICE,
    SHELEM_FIRST_VICTORY,
    SHELEM_GRAND_SLAM,
    SHELEM_TRIPLE_THREAT,
    SHELEM_BARCODE_BARON,
    SHELEM_SHARK_DEFENDER,
    HOKM_FIRST_VICTORY,
    HOKM_KOT_MASTER,
    HOKM_HAKEM_KOTI_LEGEND,
    HOKM_BAAM_GRAND_SLAM,
    HOKM_NO_TRUMP_TACTICIAN,
    HEARTS_FIRST_VICTORY,
    HEARTS_CLEAN_SLATE,
    HEARTS_QUEEN_DODGER,
    HEARTS_SHOOT_THE_MOON,
    HEARTS_DIAMOND_OMNIBUS,
    HAFT_KHABIS_FIRST_VICTORY,
    HAFT_KHABIS_EVIL_SEVEN_CHAIN,
    HAFT_KHABIS_TAK_KART_HUNTER,
    HAFT_KHABIS_SURVIVOR,
    HAFT_KHABIS_ROYAL_FINISHER,
    MONOPOLY_FIRST_VICTORY,
    MONOPOLY_AUCTIONEER,
    MONOPOLY_HOTEL_MAGNATE,
    MONOPOLY_DEBT_FREE_VICTOR,
    MONOPOLY_RAILROAD_BARON,
    CATAN_FIRST_VICTORY,
    CATAN_LONGEST_ROAD,
    CATAN_LARGEST_ARMY,
    CATAN_METROPOLIS_BUILDER,
    CATAN_HARBOR_MERCHANT,
    WINGSPAN_FIRST_EXPEDITION,
    WINGSPAN_GRAND_AVIARY,
    WINGSPAN_ALL_EXPANSIONS,
    WINGSPAN_FULL_TABLE,
    WINGSPAN_MASTER_NATURALIST,
    POWERGRID_FIRST_GRID,
    POWERGRID_GRID_ARCHITECT,
    POWERGRID_FULL_EXPANSION,
    POWERGRID_FULL_TABLE,
    POWERGRID_MASTER_ENGINEER,
}

data class AchievementSpec(
    val id: AchievementId,
    val tier: AchievementTier,
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
    val gameId: String = GameCatalog.CHINATOWN_ID,
) {
    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun description(isPersian: Boolean): String = if (isPersian) descFa else descEn
}

data class LocalAchievementState(
    val unlockedIds: Set<String> = emptySet(),
    val unlockedAtEpochMs: Map<String, Long> = emptyMap(),
    val matchesCompleted: Int = 0,
    val totalWins: Int = 0,
    val totalDealsClosed: Int = 0,
    val totalCashSpent: Int = 0,
    val totalMonopoliesBuilt: Int = 0,
) {
    fun isUnlocked(id: AchievementId): Boolean = id.name in unlockedIds
    val unlockedCount: Int get() = AchievementCatalog.all.count { it.id.name in unlockedIds }
}

data class UnlockedBadgeAward(
    val spec: AchievementSpec,
    val earnedByPlayerName: String,
    val earnedByAvatarId: Int,
    val isFirstTimeUnlock: Boolean,
)

data class MatchAchievementResult(
    val newlyUnlocked: List<UnlockedBadgeAward>,
    val matchMilestones: List<UnlockedBadgeAward>,
    val updatedState: LocalAchievementState,
)

object AchievementCatalog {
    val all: List<AchievementSpec> = listOf(
        AchievementSpec(
            id = AchievementId.FIRST_MONOPOLY,
            tier = AchievementTier.GOLD,
            titleEn = "First Monopoly",
            titleFa = "اولین انحصار",
            descEn = "Complete a full-size adjacent business chain on Mott Street.",
            descFa = "یک زنجیره کسب‌وکار کامل در خیابان مات بسازید.",
        ),
        AchievementSpec(
            id = AchievementId.BIG_SPENDER,
            tier = AchievementTier.SILVER,
            titleEn = "Big Spender",
            titleFa = "ولخرج بزرگ",
            descEn = "Spend $100,000 or more in cash across trade deals in a single match.",
            descFa = "در طول یک بازی حداقل ۱۰۰٬۰۰۰ دلار پول نقد در معاملات خرج کنید.",
        ),
        AchievementSpec(
            id = AchievementId.MASTER_TRADER,
            tier = AchievementTier.GOLD,
            titleEn = "Master Trader",
            titleFa = "استاد معامله",
            descEn = "Close 5 or more deals at the Trade Desk in one match.",
            descFa = "در یک بازی حداقل ۵ معامله موفق روی میز معامله ببندید.",
        ),
        AchievementSpec(
            id = AchievementId.GRAND_RESTAURATEUR,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Grand Empire",
            titleFa = "امپراتور ۶ قطعه‌ای",
            descEn = "Complete a 6-plot Restaurant, Antiques, or Factory chain ($140K/yr).",
            descFa = "یک زنجیره کامل ۶ قطعه‌ای (رستوران، عتیقه یا کارخانه) تکمیل کنید.",
        ),
        AchievementSpec(
            id = AchievementId.MOTT_STREET_TYCOON,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Mott Street Tycoon",
            titleFa = "ثروتمند خیابان مات",
            descEn = "Finish Year 6 with a fortune of $750,000 or more.",
            descFa = "پایان سال ششم را با ثروت ۷۵۰٬۰۰۰ دلار یا بیشتر تمام کنید.",
        ),
        AchievementSpec(
            id = AchievementId.EMPIRE_ARCHITECT,
            tier = AchievementTier.GOLD,
            titleEn = "Empire Architect",
            titleFa = "معمار امپراتوری",
            descEn = "Own 3 or more completed business chains at the end of Year 6.",
            descFa = "در پایان بازی مالک ۳ یا بیشتر زنجیره کسب‌وکار تکمیل‌شده باشید.",
        ),
        AchievementSpec(
            id = AchievementId.BLOCK_BARON,
            tier = AchievementTier.SILVER,
            titleEn = "Block Baron",
            titleFa = "بارون بلوک",
            descEn = "Control 6 or more plots inside a single Chinatown city block.",
            descFa = "کنترل ۶ قطعه زمین یا بیشتر را در یک بلوک شهری به دست بگیرید.",
        ),
        AchievementSpec(
            id = AchievementId.FIRST_VICTORY,
            tier = AchievementTier.GOLD,
            titleEn = "Chinatown Champion",
            titleFa = "قهرمان محله چینی‌ها",
            descEn = "Claim 1st place on the Year 6 Final Standings podium.",
            descFa = "مقام اول را در رده‌بندی نهایی سال ششم به دست آورید.",
        ),
        AchievementSpec(
            id = AchievementId.HIGH_ROLLER_YEAR,
            tier = AchievementTier.SILVER,
            titleEn = "Golden Harvest",
            titleFa = "برداشت طلایی",
            descEn = "Collect $200,000 or more in your Year 6 income payout.",
            descFa = "در درآمد پایان سال ششم حداقل ۲۰۰٬۰۰۰ دلار دریافت کنید.",
        ),
        AchievementSpec(
            id = AchievementId.VETERAN_MERCHANT,
            tier = AchievementTier.BRONZE,
            titleEn = "Seasoned Merchant",
            titleFa = "تاجر کهنه‌کار",
            descEn = "Complete 3 full 6-year matches on this device.",
            descFa = "۳ بازی کامل ۶ ساله را در این دستگاه به پایان برسانید.",
        ),
        AchievementSpec(
            id = AchievementId.RISK_FIRST_CONQUEST,
            tier = AchievementTier.BRONZE,
            titleEn = "First Campaign",
            titleFa = "نخستین لشکرکشی",
            descEn = "Conquer 5 or more territories in a single Risk match.",
            descFa = "در یک مسابقه ریسک حداقل ۵ سرزمین را فتح کنید.",
            gameId = GameCatalog.RISK_ID,
        ),
        AchievementSpec(
            id = AchievementId.RISK_CONTINENT_MARSHAL,
            tier = AchievementTier.SILVER,
            titleEn = "Continent Marshal",
            titleFa = "مارشال قاره",
            descEn = "Hold at least 1 full continent simultaneously in Risk.",
            descFa = "کنترل کامل حداقل ۱ قاره را در بازی ریسک به دست آورید.",
            gameId = GameCatalog.RISK_ID,
        ),
        AchievementSpec(
            id = AchievementId.RISK_CARD_STRATEGIST,
            tier = AchievementTier.SILVER,
            titleEn = "Supply Line Strategist",
            titleFa = "استراتژیست تدارکات",
            descEn = "Trade in 2 or more War Card sets during a single Risk match.",
            descFa = "در یک مسابقه ریسک حداقل ۲ دست کارت جنگی مبادله کنید.",
            gameId = GameCatalog.RISK_ID,
        ),
        AchievementSpec(
            id = AchievementId.RISK_BLITZ_COMMANDER,
            tier = AchievementTier.GOLD,
            titleEn = "Blitz Commander",
            titleFa = "فرمانده حمله برق‌آسا",
            descEn = "Win 10 or more battles in a single Risk campaign.",
            descFa = "در یک مسابقه ریسک حداقل ۱۰ نبرد را پیروز شوید.",
            gameId = GameCatalog.RISK_ID,
        ),
        AchievementSpec(
            id = AchievementId.RISK_GLOBAL_VICTOR,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Supreme Commander",
            titleFa = "فرمانده کل جهان",
            descEn = "Win a match of Risk: Global Conquest via Domination or Secret Mission.",
            descFa = "در یک مسابقه ریسک: فتح جهان از طریق سلطه جهانی یا مأموریت مخفی پیروز شوید.",
            gameId = GameCatalog.RISK_ID,
        ),
        AchievementSpec(
            id = AchievementId.MARS_FIRST_MISSION,
            tier = AchievementTier.BRONZE,
            titleEn = "Red Horizon",
            titleFa = "افق سرخ",
            descEn = "Complete your first expedition in Terraforming Mars.",
            descFa = "نخستین مأموریت خود در زمینی‌سازی مریخ را به پایان برسانید.",
            gameId = GameCatalog.MARS_ID,
        ),
        AchievementSpec(
            id = AchievementId.MARS_MILESTONE_HUNTER,
            tier = AchievementTier.SILVER,
            titleEn = "Tharsis Pioneer",
            titleFa = "پیشگام تارسیس",
            descEn = "Reach a Terraform Rating of 40 or higher in a single Mars match.",
            descFa = "در یک بازی زمینی‌سازی مریخ به رتبه TR ۴۰ یا بالاتر برسید.",
            gameId = GameCatalog.MARS_ID,
        ),
        AchievementSpec(
            id = AchievementId.MARS_SOLO_CONQUEROR,
            tier = AchievementTier.GOLD,
            titleEn = "14-Gen Solo Victor",
            titleFa = "فاتح تک‌نفره ۱۴ نسلی",
            descEn = "Terraform Mars completely within 14 generations in Solo mode.",
            descFa = "در حالت تک‌نفره تا پایان نسل چهاردهم مریخ را کاملاً زمینی‌سازی کنید.",
            gameId = GameCatalog.MARS_ID,
        ),
        AchievementSpec(
            id = AchievementId.MARS_VP_CENTURY,
            tier = AchievementTier.GOLD,
            titleEn = "Centurion Architect",
            titleFa = "معمار صد امتیازی",
            descEn = "Score 100 or more Victory Points in a Terraforming Mars match.",
            descFa = "در یک بازی زمینی‌سازی مریخ ۱۰۰ امتیاز یا بیشتر کسب کنید.",
            gameId = GameCatalog.MARS_ID,
        ),
        AchievementSpec(
            id = AchievementId.MARS_TERRAFORM_MASTER,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Architect of Mars",
            titleFa = "معمار بزرگ مریخ",
            descEn = "Win a match of Terraforming Mars (Solo or Multiplayer).",
            descFa = "در یک مسابقه زمینی‌سازی مریخ (تک‌نفره یا چندنفره) پیروز شوید.",
            gameId = GameCatalog.MARS_ID,
        ),
        AchievementSpec(
            id = AchievementId.DOW_FIRST_SURVIVAL,
            tier = AchievementTier.BRONZE,
            titleEn = "First Winter",
            titleFa = "نخستین زمستان",
            descEn = "Finish your first Dead of Winter colony story.",
            descFa = "نخستین داستان کلنی خود در مردگان زمستان را به پایان برسانید.",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
        ),
        AchievementSpec(
            id = AchievementId.DOW_COLONY_GUARDIAN,
            tier = AchievementTier.GOLD,
            titleEn = "Colony Guardian",
            titleFa = "نگهبان کلنی",
            descEn = "Win a Dead of Winter story with at least 6 morale.",
            descFa = "یک داستان مردگان زمستان را با حداقل ۶ روحیه ببرید.",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
        ),
        AchievementSpec(
            id = AchievementId.DOW_BETRAYER_VICTORY,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Long Betrayal",
            titleFa = "خیانت طولانی",
            descEn = "Win as the secret betrayer.",
            descFa = "به‌عنوان خیانتکار پنهان پیروز شوید.",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
        ),
        AchievementSpec(
            id = AchievementId.DOW_ZOMBIE_SLAYER,
            tier = AchievementTier.SILVER,
            titleEn = "Winter Butcher",
            titleFa = "قصاب زمستان",
            descEn = "Kill 20 or more zombies across a colony story.",
            descFa = "در یک داستان کلنی ۲۰ زامبی یا بیشتر بکشید.",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
        ),
        AchievementSpec(
            id = AchievementId.DOW_EXILE_JUSTICE,
            tier = AchievementTier.GOLD,
            titleEn = "The Colony Votes",
            titleFa = "کلنی رأی می‌دهد",
            descEn = "Win a betrayal story and survive an exile vote.",
            descFa = "یک داستان خیانت را ببرید و از رأی تبعید جان سالم به در ببرید.",
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
        ),
        AchievementSpec(
            id = AchievementId.SHELEM_FIRST_VICTORY,
            tier = AchievementTier.BRONZE,
            titleEn = "Parlor Debut",
            titleFa = "پیروزی نخست شلم",
            descEn = "Win your first full match of Shelem.",
            descFa = "نخستین مسابقه کامل شلم خود را با پیروزی به پایان برسانید.",
            gameId = GameCatalog.SHELEM_ID,
        ),
        AchievementSpec(
            id = AchievementId.SHELEM_GRAND_SLAM,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Grand Shelem",
            titleFa = "شلم کبیر",
            descEn = "Bid and fulfill an all-points Shelem slam contract.",
            descFa = "قرارداد کامل شلم (تمام امتیاز میز) را اعلام و با موفقیت تکمیل کنید.",
            gameId = GameCatalog.SHELEM_ID,
        ),
        AchievementSpec(
            id = AchievementId.SHELEM_TRIPLE_THREAT,
            tier = AchievementTier.GOLD,
            titleEn = "Triple Threat",
            titleFa = "استاد میز سه‌نفره",
            descEn = "Win a 3-player rotating solo-declarer Shelem match.",
            descFa = "در یک مسابقه شلم سه‌نفره با حاکم چرخشی پیروز شوید.",
            gameId = GameCatalog.SHELEM_ID,
        ),
        AchievementSpec(
            id = AchievementId.SHELEM_BARCODE_BARON,
            tier = AchievementTier.GOLD,
            titleEn = "Barcode Baron",
            titleFa = "ارباب بارکد",
            descEn = "Win a 5-player Shelem match featuring the 25-point Barcode.",
            descFa = "در یک مسابقه شلم پنج‌نفره با کارت ۲۵ امتیازی بارکد پیروز شوید.",
            gameId = GameCatalog.SHELEM_ID,
        ),
        AchievementSpec(
            id = AchievementId.SHELEM_SHARK_DEFENDER,
            tier = AchievementTier.SILVER,
            titleEn = "Double-Negative Shark",
            titleFa = "مدافع منفی دوبرابر",
            descEn = "Force an opponent declarer into a double-negative penalty.",
            descFa = "حاکم حریف را در یک دست گرفتار جریمه منفی دوبرابر کنید.",
            gameId = GameCatalog.SHELEM_ID,
        ),
        AchievementSpec(
            id = AchievementId.HOKM_FIRST_VICTORY,
            tier = AchievementTier.BRONZE,
            titleEn = "Court of the Hakem",
            titleFa = "پیروزی نخست حُکم",
            descEn = "Win your first 4-player partnership match of Hokm.",
            descFa = "نخستین مسابقه چهارنفره حُکم خود را با پیروزی به پایان برسانید.",
            gameId = GameCatalog.HOKM_ID,
        ),
        AchievementSpec(
            id = AchievementId.HOKM_KOT_MASTER,
            tier = AchievementTier.SILVER,
            titleEn = "Seven-Nil Sweep (Kot)",
            titleFa = "استاد کُت",
            descEn = "Shut out opponents 7–0 to score a Kot (+2 points) in Hokm.",
            descFa = "حریفان را ۷–۰ شکست دهید و امتیاز کُت (+۲) بگیرید.",
            gameId = GameCatalog.HOKM_ID,
        ),
        AchievementSpec(
            id = AchievementId.HOKM_HAKEM_KOTI_LEGEND,
            tier = AchievementTier.GOLD,
            titleEn = "Hakem Koti",
            titleFa = "حاکم کُتی",
            descEn = "Shut out the Hakem's team 7–0 as defenders for +3 points.",
            descFa = "به‌عنوان مدافع تیم حاکم را ۷–۰ شکست دهید و حاکم کُتی (+۳) بزنید.",
            gameId = GameCatalog.HOKM_ID,
        ),
        AchievementSpec(
            id = AchievementId.HOKM_BAAM_GRAND_SLAM,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Baam 13–0 Sovereign",
            titleFa = "سلطان بام ۱۳–۰",
            descEn = "Push past 7–0 and sweep all 13 tricks (Baam / Par-Baam) for an instant match victory.",
            descFa = "پس از ۷–۰ برای بام ادامه دهید و با بردن هر ۱۳ دست فوراً برنده کل مسابقه شوید.",
            gameId = GameCatalog.HOKM_ID,
        ),
        AchievementSpec(
            id = AchievementId.HOKM_NO_TRUMP_TACTICIAN,
            tier = AchievementTier.GOLD,
            titleEn = "Saras & Naras Tactician",
            titleFa = "استاد سرس و نرس",
            descEn = "Win a No-Trump hand (Saras or Naras) during a Hokm match.",
            descFa = "در یک مسابقه حُکم، یک دست بدون حکم (سرس یا نرس) را پیروز شوید.",
            gameId = GameCatalog.HOKM_ID,
        ),
        AchievementSpec(
            id = AchievementId.HEARTS_FIRST_VICTORY,
            tier = AchievementTier.BRONZE,
            titleEn = "Ruby Salon Victor",
            titleFa = "پیروزی نخست هارتس",
            descEn = "Win your first match of Hearts with the lowest score.",
            descFa = "نخستین مسابقه هارتس را با کمترین امتیاز ببرید.",
            gameId = GameCatalog.HEARTS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HEARTS_CLEAN_SLATE,
            tier = AchievementTier.SILVER,
            titleEn = "Clean Slate",
            titleFa = "دست پاک صفر امتیازی",
            descEn = "Finish a full Hearts hand with 0 or fewer penalty points.",
            descFa = "یک دست کامل هارتس را با صفر امتیاز جریمه یا کمتر تمام کنید.",
            gameId = GameCatalog.HEARTS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HEARTS_QUEEN_DODGER,
            tier = AchievementTier.GOLD,
            titleEn = "Queen Dodger",
            titleFa = "فرار از بی‌بی پیک",
            descEn = "Complete an entire Hearts match without ever capturing the Queen of Spades.",
            descFa = "یک مسابقه کامل هارتس را بدون اینکه حتی یک بار بی‌بی پیک بگیرید به پایان برسانید.",
            gameId = GameCatalog.HEARTS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HEARTS_SHOOT_THE_MOON,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Lunar Sovereign",
            titleFa = "فاتح ماه",
            descEn = "Shoot the Moon by sweeping all 13 Hearts and the Queen of Spades in one hand.",
            descFa = "با گرفتن همه ۱۳ کارت دل و بی‌بی پیک در یک دست، ماه را تسخیر کنید.",
            gameId = GameCatalog.HEARTS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HEARTS_DIAMOND_OMNIBUS,
            tier = AchievementTier.SILVER,
            titleEn = "Diamond Omnibus",
            titleFa = "شکارچی سرباز خشت",
            descEn = "Capture the -10 Jack of Diamonds bonus with the Omnibus variant active.",
            descFa = "با فعال بودن قانون سرباز خشت، پاداش ۱۰− امتیازی سرباز خشت را بگیرید.",
            gameId = GameCatalog.HEARTS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HAFT_KHABIS_FIRST_VICTORY,
            tier = AchievementTier.BRONZE,
            titleEn = "Emerald Salon Victor",
            titleFa = "پیروزی نخست هفت خبیث",
            descEn = "Win your first match of Haft Khabis.",
            descFa = "نخستین مسابقه هفت خبیث را پیروز شوید.",
            gameId = GameCatalog.HAFT_KHABIS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HAFT_KHABIS_EVIL_SEVEN_CHAIN,
            tier = AchievementTier.GOLD,
            titleEn = "Chain of Sevens",
            titleFa = "زنجیره هفت‌های خبیث",
            descEn = "Stack an Evil 7 onto an active +2 penalty to build a +4 or bigger chain.",
            descFa = "با انداختن ۷ خبیث روی جریمه فعال، زنجیره ۴+ یا بیشتر بسازید.",
            gameId = GameCatalog.HAFT_KHABIS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HAFT_KHABIS_TAK_KART_HUNTER,
            tier = AchievementTier.SILVER,
            titleEn = "Tak-Kart Catcher",
            titleFa = "شکارچی مچ‌گیری",
            descEn = "Catch an opponent who forgot to declare Tak-Kart on their final card.",
            descFa = "مچ حریفی را بگیرید که فراموش کرده تک‌کارت اعلام کند.",
            gameId = GameCatalog.HAFT_KHABIS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HAFT_KHABIS_SURVIVOR,
            tier = AchievementTier.GOLD,
            titleEn = "Unscathed Tactician",
            titleFa = "نجات‌یافته بی‌گزند",
            descEn = "Win a Haft Khabis match without ever drawing a stacked +2 Evil 7 penalty.",
            descFa = "مسابقه هفت خبیث را بدون برداشتن جریمه ۷ خبیث به پیروزی برسانید.",
            gameId = GameCatalog.HAFT_KHABIS_ID,
        ),
        AchievementSpec(
            id = AchievementId.HAFT_KHABIS_ROYAL_FINISHER,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Royal Finisher",
            titleFa = "پایان سلطنتی",
            descEn = "Empty your hand cleanly using a special power card (7, 2, 8, 10, A, or J) to win.",
            descFa = "دست خود را با یک کارت ویژه (۷، ۲، ۸، ۱۰، آس یا سرباز) تمام کنید و ببرید.",
            gameId = GameCatalog.HAFT_KHABIS_ID,
        ),
        AchievementSpec(
            id = AchievementId.MONOPOLY_FIRST_VICTORY,
            tier = AchievementTier.BRONZE,
            titleEn = "Boardwalk Tycoon",
            titleFa = "سلطان بوردواک",
            descEn = "Win your first Atlantic City match of Monopoly Classic.",
            descFa = "نخستین مسابقه مونوپولی کلاسیک خود در آتلانتیک سیتی را ببرید.",
            gameId = GameCatalog.MONOPOLY_ID,
        ),
        AchievementSpec(
            id = AchievementId.MONOPOLY_AUCTIONEER,
            tier = AchievementTier.SILVER,
            titleEn = "Master Auctioneer",
            titleFa = "استاد مزایده",
            descEn = "Win 2 or more properties through live auctions in one match.",
            descFa = "در یک مسابقه حداقل ۲ ملک را از طریق مزایده زنده به دست آورید.",
            gameId = GameCatalog.MONOPOLY_ID,
        ),
        AchievementSpec(
            id = AchievementId.MONOPOLY_HOTEL_MAGNATE,
            tier = AchievementTier.GOLD,
            titleEn = "Hotel Magnate",
            titleFa = "امپراتور هتل‌ها",
            descEn = "Own 3 or more crimson Hotels simultaneously on Atlantic City streets.",
            descFa = "همزمان مالک ۳ هتل یا بیشتر در خیابان‌های آتلانتیک سیتی باشید.",
            gameId = GameCatalog.MONOPOLY_ID,
        ),
        AchievementSpec(
            id = AchievementId.MONOPOLY_DEBT_FREE_VICTOR,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Debt-Free Mogul",
            titleFa = "سرمایه‌دار بی‌بدهی",
            descEn = "Win a Monopoly Classic match without ever mortgaging a single property.",
            descFa = "مسابقه مونوپولی کلاسیک را بدون رهن گذاشتن حتی یک ملک پیروز شوید.",
            gameId = GameCatalog.MONOPOLY_ID,
        ),
        AchievementSpec(
            id = AchievementId.MONOPOLY_RAILROAD_BARON,
            tier = AchievementTier.GOLD,
            titleEn = "Railroad Baron",
            titleFa = "بارون خطوط راه‌آهن",
            descEn = "Control all 4 Atlantic City Railroads simultaneously at match end.",
            descFa = "در پایان مسابقه مالک هر ۴ خط راه‌آهن آتلانتیک سیتی باشید.",
            gameId = GameCatalog.MONOPOLY_ID,
        ),
        AchievementSpec(
            id = AchievementId.CATAN_FIRST_VICTORY,
            tier = AchievementTier.BRONZE,
            titleEn = "Island Founder",
            titleFa = "بنیان‌گذار جزیره",
            descEn = "Reach the target Victory Points to win your first match of Catan Classic.",
            descFa = "با رسیدن به امتیاز پیروزی هدف، نخستین مسابقه کاتان کلاسیک را ببرید.",
            gameId = GameCatalog.CATAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.CATAN_LONGEST_ROAD,
            tier = AchievementTier.SILVER,
            titleEn = "Master Roadwright",
            titleFa = "استاد جاده‌سازی",
            descEn = "Finish a Catan Classic match holding the Longest Road trophy (+2 VP).",
            descFa = "مسابقه کاتان را با در اختیار داشتن نشان بلندترین جاده (+۲ امتیاز) به پایان برسانید.",
            gameId = GameCatalog.CATAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.CATAN_LARGEST_ARMY,
            tier = AchievementTier.GOLD,
            titleEn = "Marshal of Knights",
            titleFa = "فرمانده شوالیه‌ها",
            descEn = "Finish a Catan Classic match holding the Largest Army trophy (+2 VP).",
            descFa = "مسابقه کاتان را با در اختیار داشتن نشان بزرگ‌ترین ارتش (+۲ امتیاز) به پایان برسانید.",
            gameId = GameCatalog.CATAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.CATAN_METROPOLIS_BUILDER,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Grand Architect",
            titleFa = "معمار اعظم",
            descEn = "Upgrade 3 or more Settlements into Cities on the Catan island in one match.",
            descFa = "در یک مسابقه حداقل ۳ آبادی خود را به شهر ارتقا دهید.",
            gameId = GameCatalog.CATAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.CATAN_HARBOR_MERCHANT,
            tier = AchievementTier.GOLD,
            titleEn = "Harbor Guildmaster",
            titleFa = "استاد تجارت بندری",
            descEn = "Complete 4 or more player or maritime harbor trades in a single match.",
            descFa = "در یک مسابقه حداقل ۴ معامله بازیکنی یا بندری انجام دهید.",
            gameId = GameCatalog.CATAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.WINGSPAN_FIRST_EXPEDITION,
            tier = AchievementTier.BRONZE,
            titleEn = "First Flight",
            titleFa = "نخستین پرواز",
            descEn = "Complete your first Wingspan expedition through all four rounds.",
            descFa = "نخستین سفر وینگ‌اسپن خود را در هر چهار دور به پایان برسانید.",
            gameId = GameCatalog.WINGSPAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.WINGSPAN_GRAND_AVIARY,
            tier = AchievementTier.GOLD,
            titleEn = "Grand Aviary",
            titleFa = "پرنده‌ستان باشکوه",
            descEn = "Win a Wingspan expedition with 80 or more victory points.",
            descFa = "یک سفر وینگ‌اسپن را با ۸۰ امتیاز یا بیشتر ببرید.",
            gameId = GameCatalog.WINGSPAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.WINGSPAN_ALL_EXPANSIONS,
            tier = AchievementTier.SILVER,
            titleEn = "Four Horizons",
            titleFa = "چهار افق",
            descEn = "Finish a Wingspan match with all four expansions enabled.",
            descFa = "یک مسابقه وینگ‌اسپن را با هر چهار بسته الحاقی فعال به پایان برسانید.",
            gameId = GameCatalog.WINGSPAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.WINGSPAN_FULL_TABLE,
            tier = AchievementTier.SILVER,
            titleEn = "Full Flock",
            titleFa = "گله کامل",
            descEn = "Finish a five-player Wingspan expedition.",
            descFa = "یک سفر پنج‌نفره وینگ‌اسپن را به پایان برسانید.",
            gameId = GameCatalog.WINGSPAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.WINGSPAN_MASTER_NATURALIST,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Master Naturalist",
            titleFa = "پرنده‌نگر استاد",
            descEn = "Score 100 or more victory points in a single Wingspan expedition.",
            descFa = "در یک سفر وینگ‌اسپن ۱۰۰ امتیاز یا بیشتر کسب کنید.",
            gameId = GameCatalog.WINGSPAN_ID,
        ),
        AchievementSpec(
            id = AchievementId.POWERGRID_FIRST_GRID,
            tier = AchievementTier.BRONZE,
            titleEn = "First Connection",
            titleFa = "نخستین اتصال",
            descEn = "Complete your first Power Grid match.",
            descFa = "نخستین مسابقه شبکه برق خود را به پایان برسانید.",
            gameId = GameCatalog.POWERGRID_ID,
        ),
        AchievementSpec(
            id = AchievementId.POWERGRID_GRID_ARCHITECT,
            tier = AchievementTier.GOLD,
            titleEn = "Grid Architect",
            titleFa = "معمار شبکه",
            descEn = "Win a Power Grid match while able to power 17 or more cities.",
            descFa = "یک مسابقه شبکه برق را ببرید و توان برق‌رسانی به ۱۷ شهر یا بیشتر داشته باشید.",
            gameId = GameCatalog.POWERGRID_ID,
        ),
        AchievementSpec(
            id = AchievementId.POWERGRID_FULL_EXPANSION,
            tier = AchievementTier.SILVER,
            titleEn = "Full Expansion Grid",
            titleFa = "شبکه با همه بسته‌ها",
            descEn = "Finish a Power Grid match with all ten expansion modules enabled.",
            descFa = "یک مسابقه شبکه برق را با هر ده ماژول الحاقی فعال به پایان برسانید.",
            gameId = GameCatalog.POWERGRID_ID,
        ),
        AchievementSpec(
            id = AchievementId.POWERGRID_FULL_TABLE,
            tier = AchievementTier.SILVER,
            titleEn = "Six-Engineer Table",
            titleFa = "میز شش‌مهندسه",
            descEn = "Finish a six-player Power Grid match.",
            descFa = "یک مسابقه شش‌نفره شبکه برق را به پایان برسانید.",
            gameId = GameCatalog.POWERGRID_ID,
        ),
        AchievementSpec(
            id = AchievementId.POWERGRID_MASTER_ENGINEER,
            tier = AchievementTier.IMPERIAL,
            titleEn = "Master Engineer",
            titleFa = "مهندس ارشد",
            descEn = "Power 18 cities in a match, or win with 150+ Elektro.",
            descFa = "در یک مسابقه به ۱۸ شهر برق برسانید یا با ۱۵۰+ الکترو برنده شوید.",
            gameId = GameCatalog.POWERGRID_ID,
        ),
    )

    fun specFor(id: AchievementId): AchievementSpec = all.first { it.id == id }

    fun byGame(gameId: String?): List<AchievementSpec> =
        if (gameId.isNullOrBlank()) all else all.filter { it.gameId == gameId }
}

object AchievementEvaluator {

    const val BIG_SPENDER_THRESHOLD = 100_000
    const val MASTER_TRADER_DEALS = 5
    const val TYCOON_FORTUNE = 750_000
    const val HIGH_ROLLER_INCOME = 200_000
    const val BLOCK_BARON_PLOTS = 6
    const val EMPIRE_ARCHITECT_CHAINS = 3
    const val VETERAN_MATCHES = 3

    /**
     * Evaluates all end-of-game achievements for the eligible human players in [targetPlayerIds].
     * Returns newly unlocked badges, all milestones earned during this match, and the updated
     * persistent [LocalAchievementState].
     */
    fun evaluateMatchEnd(
        gameState: GameState,
        targetPlayerIds: Set<String>,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        if (gameState.phaseEnum() != GamePhase.GAME_OVER || gameState.players.isEmpty()) {
            return MatchAchievementResult(emptyList(), emptyList(), existingState)
        }

        val candidates = gameState.players.filter { it.id in targetPlayerIds && !it.isBot }
            .ifEmpty { gameState.players.filter { !it.isBot } }
            .ifEmpty { listOf(gameState.players.first()) }

        val chains = ChinatownEngine.computeAllBusinessChains(gameState.boardLots)
        val rankedAll = ChinatownEngine.rankPlayers(gameState)
        val topWinnerId = rankedAll.firstOrNull()?.id
        val rankIndex = rankedAll.mapIndexed { idx, p -> p.id to idx }.toMap()
        val nextMatchesCompleted = existingState.matchesCompleted + 1

        // Map each earned AchievementId -> best achieving PlayerState in this match
        val earnedInMatch = linkedMapOf<AchievementId, PlayerState>()

        fun record(id: AchievementId, player: PlayerState) {
            if (id !in earnedInMatch) {
                earnedInMatch[id] = player
            }
        }

        // Order candidates by canonical rank so tie-breaker winner is credited
        val orderedCandidates = candidates.sortedBy { rankIndex[it.id] ?: Int.MAX_VALUE }

        var matchWins = 0
        var matchDeals = 0
        var matchSpent = 0
        var matchMonopolies = 0

        for (player in orderedCandidates) {
            val playerChains = chains.filter { it.ownerId == player.id }
            val completedChains = playerChains.filter { it.complete }
            val completedCount = completedChains.size
            val ownedLots = ChinatownEngine.ownedLotsForPlayer(gameState, player.id)
            val maxLotsInOneBlock = ownedLots
                .mapNotNull { ChinatownBoardLayout.lotById[it.lotId]?.blockId }
                .groupingBy { it }
                .eachCount()
                .values
                .maxOrNull() ?: 0

            val isWinner = player.id == topWinnerId
            if (isWinner) matchWins++
            matchDeals += player.dealsClosed
            matchSpent += player.cashSpentInTrades
            matchMonopolies += completedCount

            if (completedCount >= 1) {
                record(AchievementId.FIRST_MONOPOLY, player)
            }
            if (player.cashSpentInTrades >= BIG_SPENDER_THRESHOLD) {
                record(AchievementId.BIG_SPENDER, player)
            }
            if (player.dealsClosed >= MASTER_TRADER_DEALS) {
                record(AchievementId.MASTER_TRADER, player)
            }
            if (completedChains.any { it.lotIds.size >= 6 }) {
                record(AchievementId.GRAND_RESTAURATEUR, player)
            }
            if (player.cash >= TYCOON_FORTUNE) {
                record(AchievementId.MOTT_STREET_TYCOON, player)
            }
            if (completedCount >= EMPIRE_ARCHITECT_CHAINS) {
                record(AchievementId.EMPIRE_ARCHITECT, player)
            }
            if (maxLotsInOneBlock >= BLOCK_BARON_PLOTS) {
                record(AchievementId.BLOCK_BARON, player)
            }
            if (isWinner) {
                record(AchievementId.FIRST_VICTORY, player)
            }
            if (player.lastRoundIncome >= HIGH_ROLLER_INCOME) {
                record(AchievementId.HIGH_ROLLER_YEAR, player)
            }
        }

        if (nextMatchesCompleted >= VETERAN_MATCHES) {
            record(AchievementId.VETERAN_MERCHANT, orderedCandidates.first())
        }

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()

        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        // Emit awards in catalog display order (First Monopoly, Big Spender, Master Trader first!)
        for (spec in AchievementCatalog.all) {
            val earner = earnedInMatch[spec.id] ?: continue
            val isFirstTime = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = earner.name,
                earnedByAvatarId = earner.avatarId,
                isFirstTimeUnlock = isFirstTime,
            )
            matchMilestones.add(award)
            if (isFirstTime) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = nextMatchesCompleted,
            totalWins = existingState.totalWins + matchWins.coerceAtMost(1),
            totalDealsClosed = existingState.totalDealsClosed + matchDeals,
            totalCashSpent = existingState.totalCashSpent + matchSpent,
            totalMonopoliesBuilt = existingState.totalMonopoliesBuilt + matchMonopolies,
        )

        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Risk achievements for the local/human commander summary.
     */
    fun evaluateRiskMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        territoriesConquered: Int,
        battlesWon: Int,
        continentsHeldPeak: Int,
        cardSetsTraded: Int,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        if (territoriesConquered >= 5) earned.add(AchievementId.RISK_FIRST_CONQUEST)
        if (continentsHeldPeak >= 1) earned.add(AchievementId.RISK_CONTINENT_MARSHAL)
        if (cardSetsTraded >= 2) earned.add(AchievementId.RISK_CARD_STRATEGIST)
        if (battlesWon >= 10) earned.add(AchievementId.RISK_BLITZ_COMMANDER)
        if (won) earned.add(AchievementId.RISK_GLOBAL_VICTOR)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.RISK_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Terraforming Mars achievements for the local director summary.
     */
    fun evaluateMarsMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        isSolo: Boolean,
        localVp: Int,
        localTr: Int,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        earned.add(AchievementId.MARS_FIRST_MISSION)
        if (localTr >= 40) earned.add(AchievementId.MARS_MILESTONE_HUNTER)
        if (isSolo && won) earned.add(AchievementId.MARS_SOLO_CONQUEROR)
        if (localVp >= 100) earned.add(AchievementId.MARS_VP_CENTURY)
        if (won) earned.add(AchievementId.MARS_TERRAFORM_MASTER)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.MARS_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Dead of Winter achievements for the local survivor summary.
     */
    fun evaluateDowMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        wasBetrayer: Boolean,
        morale: Int,
        zombiesKilled: Int,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        earned.add(AchievementId.DOW_FIRST_SURVIVAL)
        if (won && morale >= 6) earned.add(AchievementId.DOW_COLONY_GUARDIAN)
        if (won && wasBetrayer) earned.add(AchievementId.DOW_BETRAYER_VICTORY)
        if (zombiesKilled >= 20) earned.add(AchievementId.DOW_ZOMBIE_SLAYER)
        if (won && !wasBetrayer) earned.add(AchievementId.DOW_EXILE_JUSTICE)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.DEAD_OF_WINTER_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Shelem achievements for the local seat summary.
     */
    fun evaluateShelemMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        playerCount: Int,
        madeGrandSlam: Boolean,
        forcedDoubleNegative: Boolean,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        if (won) earned.add(AchievementId.SHELEM_FIRST_VICTORY)
        if (madeGrandSlam) earned.add(AchievementId.SHELEM_GRAND_SLAM)
        if (won && playerCount == 3) earned.add(AchievementId.SHELEM_TRIPLE_THREAT)
        if (won && playerCount == 5) earned.add(AchievementId.SHELEM_BARCODE_BARON)
        if (forcedDoubleNegative) earned.add(AchievementId.SHELEM_SHARK_DEFENDER)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.SHELEM_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Hokm Royal achievements for the local seat summary.
     */
    fun evaluateHokmMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        wonWithKot: Boolean,
        wonWithHakemKoti: Boolean,
        wonWithBaam: Boolean,
        wonNoTrumpHand: Boolean,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        if (won) earned.add(AchievementId.HOKM_FIRST_VICTORY)
        if (wonWithKot) earned.add(AchievementId.HOKM_KOT_MASTER)
        if (wonWithHakemKoti) earned.add(AchievementId.HOKM_HAKEM_KOTI_LEGEND)
        if (wonWithBaam) earned.add(AchievementId.HOKM_BAAM_GRAND_SLAM)
        if (wonNoTrumpHand) earned.add(AchievementId.HOKM_NO_TRUMP_TACTICIAN)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.HOKM_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Hearts Royal achievements for the local seat summary.
     */
    fun evaluateHeartsMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        cleanZeroHand: Boolean,
        dodgedQueenEntireMatch: Boolean,
        shotTheMoon: Boolean,
        capturedJackOfDiamonds: Boolean,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        if (won) earned.add(AchievementId.HEARTS_FIRST_VICTORY)
        if (cleanZeroHand) earned.add(AchievementId.HEARTS_CLEAN_SLATE)
        if (dodgedQueenEntireMatch) earned.add(AchievementId.HEARTS_QUEEN_DODGER)
        if (shotTheMoon) earned.add(AchievementId.HEARTS_SHOOT_THE_MOON)
        if (capturedJackOfDiamonds) earned.add(AchievementId.HEARTS_DIAMOND_OMNIBUS)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.HEARTS_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Haft Khabis Royal achievements for the local seat summary.
     */
    fun evaluateHaftKhabisMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        chainedEvilSeven: Boolean,
        caughtTakKartOpponent: Boolean,
        neverDrewSevenPenalty: Boolean,
        wonWithSpecialCard: Boolean,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        if (won) earned.add(AchievementId.HAFT_KHABIS_FIRST_VICTORY)
        if (chainedEvilSeven) earned.add(AchievementId.HAFT_KHABIS_EVIL_SEVEN_CHAIN)
        if (caughtTakKartOpponent) earned.add(AchievementId.HAFT_KHABIS_TAK_KART_HUNTER)
        if (won && neverDrewSevenPenalty) earned.add(AchievementId.HAFT_KHABIS_SURVIVOR)
        if (won && wonWithSpecialCard) earned.add(AchievementId.HAFT_KHABIS_ROYAL_FINISHER)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.HAFT_KHABIS_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Monopoly Classic achievements for the local tycoon summary.
     */
    fun evaluateMonopolyMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        auctionsWon: Int,
        highestHotelsOwned: Int,
        everMortgaged: Boolean,
        ownedRailroads: Int,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        if (won) earned.add(AchievementId.MONOPOLY_FIRST_VICTORY)
        if (auctionsWon >= 2) earned.add(AchievementId.MONOPOLY_AUCTIONEER)
        if (highestHotelsOwned >= 3) earned.add(AchievementId.MONOPOLY_HOTEL_MAGNATE)
        if (won && !everMortgaged) earned.add(AchievementId.MONOPOLY_DEBT_FREE_VICTOR)
        if (ownedRailroads >= 4) earned.add(AchievementId.MONOPOLY_RAILROAD_BARON)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.MONOPOLY_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Catan Classic achievements for the local settler summary.
     */
    fun evaluateCatanMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        hadLongestRoad: Boolean,
        hadLargestArmy: Boolean,
        citiesBuilt: Int,
        tradesCompleted: Int,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        if (won) earned.add(AchievementId.CATAN_FIRST_VICTORY)
        if (hadLongestRoad) earned.add(AchievementId.CATAN_LONGEST_ROAD)
        if (hadLargestArmy) earned.add(AchievementId.CATAN_LARGEST_ARMY)
        if (citiesBuilt >= 3) earned.add(AchievementId.CATAN_METROPOLIS_BUILDER)
        if (tradesCompleted >= 4) earned.add(AchievementId.CATAN_HARBOR_MERCHANT)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.CATAN_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Wingspan achievements for the local naturalist summary.
     */
    fun evaluateWingspanMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        totalVp: Int,
        playerCount: Int,
        allExpansions: Boolean,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        earned.add(AchievementId.WINGSPAN_FIRST_EXPEDITION)
        if (won && totalVp >= 80) earned.add(AchievementId.WINGSPAN_GRAND_AVIARY)
        if (allExpansions) earned.add(AchievementId.WINGSPAN_ALL_EXPANSIONS)
        if (playerCount >= 5) earned.add(AchievementId.WINGSPAN_FULL_TABLE)
        if (totalVp >= 100) earned.add(AchievementId.WINGSPAN_MASTER_NATURALIST)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.WINGSPAN_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }

    /**
     * Evaluates end-of-match Power Grid achievements for the local engineer summary.
     */
    fun evaluatePowerGridMatchEnd(
        playerName: String,
        avatarId: Int,
        won: Boolean,
        localPowerableCities: Int,
        localMoney: Int,
        playerCount: Int,
        modulesCount: Int,
        existingState: LocalAchievementState,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): MatchAchievementResult {
        val earned = linkedSetOf<AchievementId>()
        earned.add(AchievementId.POWERGRID_FIRST_GRID)
        if (won && localPowerableCities >= 17) earned.add(AchievementId.POWERGRID_GRID_ARCHITECT)
        if (modulesCount >= 10) earned.add(AchievementId.POWERGRID_FULL_EXPANSION)
        if (playerCount >= 6) earned.add(AchievementId.POWERGRID_FULL_TABLE)
        if (localPowerableCities >= 18 || (won && localMoney >= 150)) earned.add(AchievementId.POWERGRID_MASTER_ENGINEER)

        val updatedUnlockedIds = existingState.unlockedIds.toMutableSet()
        val updatedTimestamps = existingState.unlockedAtEpochMs.toMutableMap()
        val newlyUnlocked = mutableListOf<UnlockedBadgeAward>()
        val matchMilestones = mutableListOf<UnlockedBadgeAward>()

        for (spec in AchievementCatalog.byGame(GameCatalog.POWERGRID_ID)) {
            if (spec.id !in earned) continue
            val isFirst = spec.id.name !in existingState.unlockedIds
            val award = UnlockedBadgeAward(
                spec = spec,
                earnedByPlayerName = playerName,
                earnedByAvatarId = avatarId,
                isFirstTimeUnlock = isFirst,
            )
            matchMilestones.add(award)
            if (isFirst) {
                newlyUnlocked.add(award)
                updatedUnlockedIds.add(spec.id.name)
                updatedTimestamps[spec.id.name] = nowEpochMs
            }
        }

        val updatedState = existingState.copy(
            unlockedIds = updatedUnlockedIds,
            unlockedAtEpochMs = updatedTimestamps,
            matchesCompleted = existingState.matchesCompleted + 1,
            totalWins = existingState.totalWins + if (won) 1 else 0,
        )
        return MatchAchievementResult(
            newlyUnlocked = newlyUnlocked,
            matchMilestones = matchMilestones,
            updatedState = updatedState,
        )
    }
}
