package com.example.games.shelem.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.core.theme.ShelemPalette

/**
 * Playable deck stock finishes for Shelem.
 * Default is [GILDED_PARLOR] (warm ivory card stock with antique gold inner border).
 * All pigments resolve exclusively from [ShelemPalette].
 */
enum class ShelemDeckSkin(
    val storageKey: String,
    val nameEn: String,
    val nameFa: String,
    val blurbEn: String,
    val blurbFa: String,
) {
    GILDED_PARLOR(
        storageKey = "GILDED_PARLOR",
        nameEn = "Gilded Parlor",
        nameFa = "عاج زرکوب",
        blurbEn = "Warm ivory parlor stock with antique gold corner frames.",
        blurbFa = "مقوای عاجی گرم با قاب زرکوب و کنج‌های خوانا.",
    ),
    CLASSIC_LINEN(
        storageKey = "CLASSIC_LINEN",
        nameEn = "Classic Linen",
        nameFa = "کتان کلاسیک",
        blurbEn = "Crisp bright linen stock with bold high-contrast indices.",
        blurbFa = "مقوای سفید کتان با اعداد و خال‌های پرکنتراست.",
    ),
    MIDNIGHT_GOLD(
        storageKey = "MIDNIGHT_GOLD",
        nameEn = "Midnight Gold",
        nameFa = "شب طلایی",
        blurbEn = "Obsidian velvet card face inlaid with burnished gold.",
        blurbFa = "کارت‌های آبنوسی تیره با قاب و نقش طلایی.",
    );

    fun title(isPersian: Boolean): String = if (isPersian) nameFa else nameEn
    fun blurb(isPersian: Boolean): String = if (isPersian) blurbFa else blurbEn

    val faceTop: Color
        get() = when (this) {
            GILDED_PARLOR -> ShelemPalette.CardIvoryTop
            CLASSIC_LINEN -> ShelemPalette.CardLinenTop
            MIDNIGHT_GOLD -> ShelemPalette.CardObsidianTop
        }

    val faceBottom: Color
        get() = when (this) {
            GILDED_PARLOR -> ShelemPalette.CardIvoryBottom
            CLASSIC_LINEN -> ShelemPalette.CardLinenBottom
            MIDNIGHT_GOLD -> ShelemPalette.CardObsidianBottom
        }

    val faceBorder: Color
        get() = when (this) {
            GILDED_PARLOR -> ShelemPalette.CardIvoryBorder
            CLASSIC_LINEN -> ShelemPalette.CardLinenBorder
            MIDNIGHT_GOLD -> ShelemPalette.CardObsidianBorder
        }

    val innerFrame: Color
        get() = when (this) {
            GILDED_PARLOR -> ShelemPalette.CardIvoryInnerFrame
            CLASSIC_LINEN -> ShelemPalette.CardLinenBorder
            MIDNIGHT_GOLD -> ShelemPalette.FiligreeGold
        }

    val blackSuitInk: Color
        get() = when (this) {
            MIDNIGHT_GOLD -> ShelemPalette.CardObsidianInk
            else -> ShelemPalette.SuitObsidian
        }

    val redSuitInk: Color
        get() = when (this) {
            MIDNIGHT_GOLD -> ShelemPalette.SuitCrimsonBright
            else -> ShelemPalette.SuitCrimson
        }

    val backColor: Color
        get() = when (this) {
            GILDED_PARLOR -> ShelemPalette.CardBackEmerald
            CLASSIC_LINEN -> ShelemPalette.CardBackCrimson
            MIDNIGHT_GOLD -> ShelemPalette.CardBackNavy
        }
}

/**
 * Tabletop felt finishes for Shelem.
 * Default is [PERSIAN_EMERALD] (deep Persian emerald velvet with gilded filigree).
 * All pigments resolve exclusively from [ShelemPalette].
 */
enum class ShelemTableTheme(
    val storageKey: String,
    val nameEn: String,
    val nameFa: String,
    val blurbEn: String,
    val blurbFa: String,
) {
    PERSIAN_EMERALD(
        storageKey = "PERSIAN_EMERALD",
        nameEn = "Persian Emerald",
        nameFa = "زمرد ایرانی",
        blurbEn = "Deep emerald velvet felt with antique gold arabesque filigree.",
        blurbFa = "مخمل زمردی عمیق با حاشیه طلایی اسلیمی.",
    ),
    ROYAL_CRIMSON(
        storageKey = "ROYAL_CRIMSON",
        nameEn = "Royal Crimson",
        nameFa = "یاقوت شاهانه",
        blurbEn = "Regal Safavid crimson parlor cloth lit by candle gold.",
        blurbFa = "مخمل یاقوتی شاهانه با درخشش طلایی شمع.",
    ),
    MIDNIGHT_OBSIDIAN(
        storageKey = "MIDNIGHT_OBSIDIAN",
        nameEn = "Midnight Obsidian",
        nameFa = "آبنوس نیمه‌شب",
        blurbEn = "Low-glare charcoal-obsidian felt inlaid with burnished gold.",
        blurbFa = "ماهوت آبنوسی نیمه‌شب با قاب زرکوب کم‌نور.",
    );

    fun title(isPersian: Boolean): String = if (isPersian) nameFa else nameEn
    fun blurb(isPersian: Boolean): String = if (isPersian) blurbFa else blurbEn

    val feltDeep: Color
        get() = when (this) {
            PERSIAN_EMERALD -> ShelemPalette.EmeraldFeltDeep
            ROYAL_CRIMSON -> ShelemPalette.PersianRubyDeep
            MIDNIGHT_OBSIDIAN -> ShelemPalette.ObsidianParlorDeep
        }

    val feltMid: Color
        get() = when (this) {
            PERSIAN_EMERALD -> ShelemPalette.EmeraldFeltMid
            ROYAL_CRIMSON -> ShelemPalette.PersianRubyMid
            MIDNIGHT_OBSIDIAN -> ShelemPalette.ObsidianParlorMid
        }

    val feltLight: Color
        get() = when (this) {
            PERSIAN_EMERALD -> ShelemPalette.EmeraldFeltLight
            ROYAL_CRIMSON -> ShelemPalette.PersianRubyLight
            MIDNIGHT_OBSIDIAN -> ShelemPalette.ObsidianParlorLight
        }
}

@Immutable
data class ShelemDealEvent(
    val token: String,
    val seatCount: Int,
    val dealerSeat: Int,
    val startSeat: Int,
    val cardsPerPlayer: Int,
    val widowSize: Int,
)

object ShelemCosmetics {
    val defaultDeckSkin: ShelemDeckSkin = ShelemDeckSkin.GILDED_PARLOR
    val defaultTableTheme: ShelemTableTheme = ShelemTableTheme.PERSIAN_EMERALD

    fun deckSkin(rawKey: String?): ShelemDeckSkin =
        ShelemDeckSkin.entries.firstOrNull { it.storageKey.equals(rawKey, ignoreCase = true) }
            ?: defaultDeckSkin

    fun tableTheme(rawKey: String?): ShelemTableTheme = when {
        rawKey == null -> defaultTableTheme
        rawKey.equals("PERSIAN_RUBY", ignoreCase = true) -> ShelemTableTheme.ROYAL_CRIMSON
        rawKey.equals("OBSIDIAN_PARLOR", ignoreCase = true) ||
            rawKey.equals("ROYAL_SAPPHIRE", ignoreCase = true) -> ShelemTableTheme.MIDNIGHT_OBSIDIAN
        else -> ShelemTableTheme.entries.firstOrNull { it.storageKey.equals(rawKey, ignoreCase = true) }
            ?: defaultTableTheme
    }
}
