package com.example.core.registry

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R

/**
 * Standardized multiplayer modes required by every game in GuildHall.
 */
enum class GuildPlayMode {
    NEARBY_LOCAL,
    PASS_AND_PLAY,
    ONLINE,
}

/**
 * Curated game categories in the GuildHall bundle.
 * Empty categories are hidden automatically from the Home Hub via [GameCatalog.nonEmptyCategories].
 */
enum class GameCategory(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val subtitleEn: String,
    val subtitleFa: String,
    @DrawableRes val iconRes: Int,
    val accentHex: Long,
) {
    BOARD_GAMES(
        id = "board_games",
        titleEn = "Board Games",
        titleFa = "بازی‌های رومیزی",
        subtitleEn = "Strategy, negotiation, and tabletop classics",
        subtitleFa = "استراتژی، مذاکره و کلاسیک‌های رومیزی",
        iconRes = R.drawable.img_cat_board_games_1795945318188,
        accentHex = 0xFFA31C1CL,
    ),
    CARDS(
        id = "cards",
        titleEn = "Cards",
        titleFa = "بازی‌های کارتی",
        subtitleEn = "Trick-taking, bluffing, and parlor decks",
        subtitleFa = "بلوف، دست‌خوانی و بازی‌های کارتی",
        iconRes = R.drawable.img_cat_cards_1795945319606,
        accentHex = 0xFFC9931AL,
    ),
    SHOOTER(
        id = "shooter",
        titleEn = "Shooter",
        titleFa = "تیراندازی",
        subtitleEn = "Fast-reflex arena duels and tactical aim",
        subtitleFa = "دوئل‌های سریع و نشانه‌گیری تاکتیکی",
        iconRes = R.drawable.img_cat_shooter_1795945317992,
        accentHex = 0xFF1B6B52L,
    ),
    OTHERS(
        id = "others",
        titleEn = "Others",
        titleFa = "سایر بازی‌ها",
        subtitleEn = "Party challenges, puzzles, and guild favorites",
        subtitleFa = "چالش‌های گروهی، معما و بازی‌های متنوع",
        iconRes = R.drawable.img_cat_others_1795945321033,
        accentHex = 0xFF6A2C70L,
    );

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun subtitle(isPersian: Boolean): String = if (isPersian) subtitleFa else subtitleEn
}

/**
 * Metadata contract describing a playable game module registered inside GuildHall.
 * Every game added to [GameCatalog.allGames] inherits the global GuildHall theme,
 * profile/avatar system, EN/FA localization, and standardized 3-mode launch flow.
 */
@Immutable
data class GameDescriptor(
    val gameId: String,
    val category: GameCategory,
    val titleEn: String,
    val titleFa: String,
    val subtitleEn: String,
    val subtitleFa: String,
    val badgeEn: String,
    val badgeFa: String,
    @DrawableRes val iconRes: Int,
    @DrawableRes val bannerRes: Int,
    val minPlayers: Int,
    val maxPlayers: Int,
    val estimatedMinutes: Int,
    val supportedModes: List<GuildPlayMode> = listOf(
        GuildPlayMode.NEARBY_LOCAL,
        GuildPlayMode.PASS_AND_PLAY,
        GuildPlayMode.ONLINE,
    ),
    val hasInteractiveTutorial: Boolean = false,
    val hasRulesAid: Boolean = false,
) {
    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun subtitle(isPersian: Boolean): String = if (isPersian) subtitleFa else subtitleEn
    fun badge(isPersian: Boolean): String = if (isPersian) badgeFa else badgeEn
}

/**
 * Central GuildHall Game Registry.
 * Adding a [GameDescriptor] to [allGames] automatically reveals its [GameCategory] shelf
 * on the GuildHall Home Hub and registers its `gameId` across Online Rooms & Trophy Hall.
 */
object GameCatalog {

    const val CHINATOWN_ID = "chinatown_1965"
    const val RISK_ID = "risk_world"
    const val MARS_ID = "terraforming_mars"
    const val DEAD_OF_WINTER_ID = "dead_of_winter"
    const val SHELEM_ID = "shelem_classic"
    const val HOKM_ID = "hokm_classic"
    const val HEARTS_ID = "hearts_classic"
    const val HAFT_KHABIS_ID = "haft_khabis"
    const val MONOPOLY_ID = "monopoly_classic"
    const val CATAN_ID = "catan_classic"
    const val WINGSPAN_ID = "wingspan"
    const val POWERGRID_ID = "power_grid"

    val allGames: List<GameDescriptor> = listOf(
        GameDescriptor(
            gameId = CHINATOWN_ID,
            category = GameCategory.BOARD_GAMES,
            titleEn = "Chinatown 1965",
            titleFa = "محله چینی‌ها ۱۹۶۵",
            subtitleEn = "Six years of deals, plots, and neighborhood empires on Mott Street.",
            subtitleFa = "شش سال معامله، ملک‌داری و ساخت امپراتوری محلی در خیابان مات.",
            badgeEn = "MOTT STREET · 1965",
            badgeFa = "خیابان مات · ۱۹۶۵",
            iconRes = R.drawable.img_chinatown_icon_1795885133362,
            bannerRes = R.drawable.img_chinatown_hero_1795885132795,
            minPlayers = 3,
            maxPlayers = 5,
            estimatedMinutes = 30,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = RISK_ID,
            category = GameCategory.BOARD_GAMES,
            titleEn = "Risk: Global Conquest",
            titleFa = "ریسک: فتح جهان",
            subtitleEn = "Command armies across 42 territories, trade war cards, and claim the globe.",
            subtitleFa = "فرماندهی ارتش‌ها در ۴۲ سرزمین، مبادله کارت‌های جنگی و فتح جهان.",
            badgeEn = "42 TERRITORIES · CLASSIC",
            badgeFa = "۴۲ سرزمین · کلاسیک",
            iconRes = R.drawable.img_risk_icon_1795960154098,
            bannerRes = R.drawable.img_risk_hero_1795960153640,
            minPlayers = 2,
            maxPlayers = 6,
            estimatedMinutes = 35,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = MARS_ID,
            category = GameCategory.BOARD_GAMES,
            titleEn = "Terraforming Mars",
            titleFa = "زمینی‌سازی مریخ",
            subtitleEn = "Lead rival megacorporations across 208 projects, 12 corps, and the 61-hex Tharsis atlas.",
            subtitleFa = "رهبری ابرشرکت‌ها در ۲۰۸ پروژه، ۱۲ شرکت و نقشه ۶۱خانه‌ای تارسیس.",
            badgeEn = "THARSIS · 208 CARDS",
            badgeFa = "تارسیس · ۲۰۸ کارت",
            iconRes = R.drawable.img_mars_icon,
            bannerRes = R.drawable.img_mars_hero,
            minPlayers = 1,
            maxPlayers = 5,
            estimatedMinutes = 45,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = DEAD_OF_WINTER_ID,
            category = GameCategory.BOARD_GAMES,
            titleEn = "Dead of Winter",
            titleFa = "مردگان زمستان",
            subtitleEn = "Survive the frozen apocalypse, resolve crises, face Crossroads, and unmask the hidden betrayer.",
            subtitleFa = "در آخرالزمان یخ‌زده زنده بمانید، بحران‌ها را حل کنید، با چهارراه‌ها روبه‌رو شوید و خیانتکار پنهان را بشناسید.",
            badgeEn = "COLONY · CROSSROADS · 2-5P",
            badgeFa = "کلنی · چهارراه · ۲ تا ۵ نفر",
            iconRes = R.drawable.img_dead_of_winter_icon,
            bannerRes = R.drawable.img_dead_of_winter_hero,
            minPlayers = 2,
            maxPlayers = 5,
            estimatedMinutes = 60,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = SHELEM_ID,
            category = GameCategory.CARDS,
            titleEn = "Shelem",
            titleFa = "شلم",
            subtitleEn = "Persian bidding and trick-taking for 3 to 5 players with Jokers, Barcode, and Slam contracts.",
            subtitleFa = "بازی کارتی اصیل ایرانی برای ۳ تا ۵ نفر با حراج، جوکر، بارکد پنج‌نفره و قرارداد شلم.",
            badgeEn = "3–5P · JOKERS & BARCODE",
            badgeFa = "۳ تا ۵ نفر · جوکر و بارکد",
            iconRes = R.drawable.img_shelem_icon,
            bannerRes = R.drawable.img_shelem_banner,
            minPlayers = 3,
            maxPlayers = 5,
            estimatedMinutes = 25,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = HOKM_ID,
            category = GameCategory.CARDS,
            titleEn = "Hokm",
            titleFa = "حُکم",
            subtitleEn = "Classic 4-player Persian trump with 5+8 deal, Kot, Hakem Koti, 13–0 Baam, and optional Saras & Naras.",
            subtitleFa = "بازی کارتی اصیل چهارنفره ایرانی با پخش ۵+۸، کُت، حاکم کُتی، بام ۱۳–۰ و حالت اختیاری سرس و نرس.",
            badgeEn = "4P · KOT & BAAM",
            badgeFa = "۴ نفره · کُت و بام",
            iconRes = R.drawable.img_hokm_icon_royal,
            bannerRes = R.drawable.img_hokm_banner_royal,
            minPlayers = 4,
            maxPlayers = 4,
            estimatedMinutes = 20,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = HEARTS_ID,
            category = GameCategory.CARDS,
            titleEn = "Hearts",
            titleFa = "دل (هارتس)",
            subtitleEn = "2–5 player trick-avoidance with 2P Draw Stock, Hearts Broken shatter, Shoot the Moon, and optional J♦ (-10).",
            subtitleFa = "بازی کارتی ۲ تا ۵ نفره با دسته کشیدنی ۲ نفره، افکت شکستن دل، تسخیر ماه و قانون اختیاری سرباز خشت (۱۰−).",
            badgeEn = "2–5P · SHOOT THE MOON",
            badgeFa = "۲ تا ۵ نفر · تسخیر ماه",
            iconRes = R.drawable.img_hearts_icon_royal,
            bannerRes = R.drawable.img_hearts_banner_royal,
            minPlayers = 2,
            maxPlayers = 5,
            estimatedMinutes = 20,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = HAFT_KHABIS_ID,
            category = GameCategory.CARDS,
            titleEn = "Haft Khabis",
            titleFa = "هفت خبیث",
            subtitleEn = "Classic Iranian 2–5 player shedding game with stackable Evil 7 (+2), targeted 2, 8 bonus, 10 reverse, Ace skip, wild Jack, and Tak-Kart!",
            subtitleFa = "بازی کارتی محبوب ایرانی ۲ تا ۵ نفره با هفت خبیث انباشتی (+۲)، کارت ۲ هدف‌دار، جایزه ۸، ۱۰ برعکس، آس، سرباز حکم و تک‌کارت!",
            badgeEn = "2–5P · EVIL 7 & TAK-KART",
            badgeFa = "۲ تا ۵ نفر · ۷ انباشتی و تک‌کارت",
            iconRes = R.drawable.img_haft_khabis_icon_royal,
            bannerRes = R.drawable.img_haft_khabis_banner_royal,
            minPlayers = 2,
            maxPlayers = 5,
            estimatedMinutes = 15,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = WINGSPAN_ID,
            category = GameCategory.BOARD_GAMES,
            titleEn = "Wingspan",
            titleFa = "وینگ‌اسپن",
            subtitleEn = "Build a dawn aviary across forest, grassland, and wetland with 72 real bird species and all four expansions.",
            subtitleFa = "در جنگل، چمنزار و تالاب یک پرنده‌ستان بسازید؛ با ۷۲ گونه پرنده واقعی و هر چهار بسته الحاقی.",
            badgeEn = "4 ROUNDS · 72 BIRDS · 4 EXPANSIONS",
            badgeFa = "۴ دور · ۷۲ پرنده · ۴ بسته الحاقی",
            iconRes = R.drawable.img_wingspan_icon,
            bannerRes = R.drawable.img_wingspan_hero,
            minPlayers = 1,
            maxPlayers = 5,
            estimatedMinutes = 45,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = POWERGRID_ID,
            category = GameCategory.BOARD_GAMES,
            titleEn = "Power Grid",
            titleFa = "شبکه برق",
            subtitleEn = "Auction power plants, buy fuel, build the network, and power 17 cities across all official maps and expansions.",
            subtitleFa = "مزایده نیروگاه، خرید سوخت، ساخت شبکه و برق‌رسانی به ۱۷ شهر در همه نقشه‌ها و بسته‌های رسمی.",
            badgeEn = "20 MAPS · 10 MODULES · 2–6P",
            badgeFa = "۲۰ نقشه · ۱۰ ماژول · ۲ تا ۶ نفر",
            iconRes = R.drawable.img_powergrid_icon,
            bannerRes = R.drawable.img_powergrid_banner,
            minPlayers = 2,
            maxPlayers = 6,
            estimatedMinutes = 60,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = MONOPOLY_ID,
            category = GameCategory.BOARD_GAMES,
            titleEn = "Monopoly Classic",
            titleFa = "مونوپولی کلاسیک",
            subtitleEn = "Atlantic City real estate in a gilded parlor: live auctions, tap-on-board trades, houses & hotels.",
            subtitleFa = "معاملات املاک آتلانتیک سیتی در سالن طلایی: مزایده زنده، معامله روی نقشه، خانه و هتل.",
            badgeEn = "2–6P · ATLANTIC CITY",
            badgeFa = "۲ تا ۶ نفر · آتلانتیک سیتی",
            iconRes = R.drawable.img_monopoly_icon,
            bannerRes = R.drawable.img_monopoly_banner,
            minPlayers = 2,
            maxPlayers = 6,
            estimatedMinutes = 40,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
        GameDescriptor(
            gameId = CATAN_ID,
            category = GameCategory.BOARD_GAMES,
            titleEn = "Catan Classic",
            titleFa = "کاتان کلاسیک",
            subtitleEn = "Chart the 19–30 hex gilded island (3–6P): harvest resources, trade at harbors, claim Longest Road & Largest Army.",
            subtitleFa = "جزیره ۱۹ تا ۳۰ خانه‌ای کاتان (۳ تا ۶ نفر): برداشت منابع، تجارت بندری، بلندترین جاده و بزرگ‌ترین ارتش.",
            badgeEn = "3–6P · CATAN ISLAND",
            badgeFa = "۳ تا ۶ نفر · جزیره کاتان",
            iconRes = R.drawable.img_catan_icon,
            bannerRes = R.drawable.img_catan_banner,
            minPlayers = 3,
            maxPlayers = 6,
            estimatedMinutes = 40,
            supportedModes = listOf(
                GuildPlayMode.NEARBY_LOCAL,
                GuildPlayMode.PASS_AND_PLAY,
                GuildPlayMode.ONLINE,
            ),
            hasInteractiveTutorial = true,
            hasRulesAid = true,
        ),
    )

    val registeredGameIds: Set<String> = allGames.map { it.gameId }.toSet()

    fun gamesInCategory(category: GameCategory): List<GameDescriptor> =
        allGames.filter { it.category == category }

    /**
     * Returns only categories that currently contain at least one game.
     * Empty categories (e.g., Cards, Shooter, Others when no games are registered yet) are omitted.
     */
    fun nonEmptyCategories(): List<GameCategory> =
        GameCategory.entries.filter { category -> allGames.any { it.category == category } }

    fun gameById(gameId: String?): GameDescriptor? =
        allGames.firstOrNull { it.gameId == gameId }

    fun defaultGame(): GameDescriptor = allGames.first()
}
