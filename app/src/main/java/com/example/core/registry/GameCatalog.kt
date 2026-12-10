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
