package com.example.games.shelem.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.example.core.theme.BalooBhaijaan2FontFamily
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ChangaFontFamily
import com.example.core.theme.PlayfairDisplayFontFamily
import com.example.core.theme.PlusJakartaSansFontFamily

/**
 * Cosmetic palettes for the unified Shelem deck and the four carpet tables.
 * Faces are drawn procedurally so every card style stays crisp at any size.
 */
enum class ShelemDeckSkin(
    val storageKey: String,
    val nameEn: String,
    val nameFa: String,
    val blurbEn: String,
    val blurbFa: String,
) {
    SHIRAZ_ROSE(
        storageKey = "SHIRAZ_ROSE",
        nameEn = "Shiraz Rose",
        nameFa = "گل سرخ شیراز",
        blurbEn = "Ivory faces, lacquer crimson, and a rose-gold medallion.",
        blurbFa = "روی عاجی، قرمز لاکی و نشان گل‌سرخ طلایی.",
    ),
    ISFAHAN_AZURE(
        storageKey = "ISFAHAN_AZURE",
        nameEn = "Isfahan Azure",
        nameFa = "لاجورد اصفهان",
        blurbEn = "Turquoise tilework, lapis ink, and a gilded courtyard star.",
        blurbFa = "کاشی فیروزه‌ای، جوهر لاجوردی و ستاره طلایی حیاط.",
    ),
    QAJAR_NOIR(
        storageKey = "QAJAR_NOIR",
        nameEn = "Qajar Noir",
        nameFa = "قاجارِ شب",
        blurbEn = "Warm parchment, black lacquer, and copper filigree.",
        blurbFa = "کاغذ گرم، لاک سیاه و نگاره‌های مسی.",
    ),
    SAFFRON_GARDEN(
        storageKey = "SAFFRON_GARDEN",
        nameEn = "Saffron Garden",
        nameFa = "باغ زعفران",
        blurbEn = "Saffron parchment, jade accents, and a garden lattice.",
        blurbFa = "زعفرانی، لهجه‌های یشمی و شبکه باغ ایرانی.",
    ),
}

enum class ShelemTableTheme(
    val storageKey: String,
    val nameEn: String,
    val nameFa: String,
    val blurbEn: String,
    val blurbFa: String,
) {
    PERSIAN_CARPET(
        storageKey = "PERSIAN_CARPET",
        nameEn = "Persian Carpet",
        nameFa = "فرش ایرانی",
        blurbEn = "Deep madder red with a midnight-blue central medallion.",
        blurbFa = "قرمز روناسی با ترنج لاجوردی در دل شب.",
    ),
    TURQUOISE_COURTYARD(
        storageKey = "TURQUOISE_COURTYARD",
        nameEn = "Turquoise Courtyard",
        nameFa = "حیاط فیروزه‌ای",
        blurbEn = "Cool tile blue and aged brass, like an Isfahan dome at dusk.",
        blurbFa = "فیروزه‌ای خنک و برنج کهنه، چون گنبد اصفهان در غروب.",
    ),
    SAFFRON_DUSK(
        storageKey = "SAFFRON_DUSK",
        nameEn = "Saffron Dusk",
        nameFa = "غروب زعفران",
        blurbEn = "Burnt amber, charcoal, and a warm oil-lamp glow.",
        blurbFa = "کهربای سوخته، ذغالی و گرمای چراغ روغنی.",
    ),
    IVORY_DIVAN(
        storageKey = "IVORY_DIVAN",
        nameEn = "Ivory Divan",
        nameFa = "دیوان عاج",
        blurbEn = "A light, parchment table for daylight play.",
        blurbFa = "میز روشن کاغذی برای بازی در روز.",
    ),
}

@Immutable
data class ShelemDeckPalette(
    val faceTop: Color,
    val faceBottom: Color,
    val facePaper: Color,
    val ink: Color,
    val redInk: Color,
    val border: Color,
    val gold: Color,
    val goldSoft: Color,
    val backTop: Color,
    val backBottom: Color,
    val backPattern: Color,
    val backAccent: Color,
    val backInk: Color,
)

@Immutable
data class ShelemTablePalette(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val feltCenter: Color,
    val feltEdge: Color,
    val pattern: Color,
    val accent: Color,
    val onTable: Color,
    val mutedOnTable: Color,
    val railStart: Color,
    val railEnd: Color,
)

object ShelemCosmetics {
    val defaultDeckSkin = ShelemDeckSkin.SHIRAZ_ROSE
    val defaultTableTheme = ShelemTableTheme.PERSIAN_CARPET

    fun deckSkin(key: String?): ShelemDeckSkin =
        ShelemDeckSkin.entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) }
            ?: defaultDeckSkin

    fun tableTheme(key: String?): ShelemTableTheme =
        ShelemTableTheme.entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) }
            ?: defaultTableTheme

    fun deckPalette(skin: ShelemDeckSkin): ShelemDeckPalette = when (skin) {
        ShelemDeckSkin.SHIRAZ_ROSE -> ShelemDeckPalette(
            faceTop = Color(0xFFFFFCF3),
            faceBottom = Color(0xFFF6EBD8),
            facePaper = Color(0xFFFFF9EC),
            ink = Color(0xFF261D24),
            redInk = Color(0xFFA31E32),
            border = Color(0xFF8E1D2E),
            gold = Color(0xFFC79A45),
            goldSoft = Color(0xFFE4C98A),
            backTop = Color(0xFF701C2A),
            backBottom = Color(0xFF2B0A12),
            backPattern = Color(0xFFE6B75F),
            backAccent = Color(0xFFF3D79B),
            backInk = Color(0xFF280A10),
        )
        ShelemDeckSkin.ISFAHAN_AZURE -> ShelemDeckPalette(
            faceTop = Color(0xFFFCFBF4),
            faceBottom = Color(0xFFEAF2EE),
            facePaper = Color(0xFFF8FBF7),
            ink = Color(0xFF102A33),
            redInk = Color(0xFFB63A48),
            border = Color(0xFF146A78),
            gold = Color(0xFFC8A04F),
            goldSoft = Color(0xFFE7D29B),
            backTop = Color(0xFF0C5065),
            backBottom = Color(0xFF06222F),
            backPattern = Color(0xFF79D3D0),
            backAccent = Color(0xFFF0CE7A),
            backInk = Color(0xFF05202A),
        )
        ShelemDeckSkin.QAJAR_NOIR -> ShelemDeckPalette(
            faceTop = Color(0xFFF8F1E3),
            faceBottom = Color(0xFFE8DCC6),
            facePaper = Color(0xFFF5EDDE),
            ink = Color(0xFF201D1B),
            redInk = Color(0xFFA64B34),
            border = Color(0xFF2B2724),
            gold = Color(0xFFC28745),
            goldSoft = Color(0xFFE3BE85),
            backTop = Color(0xFF1E1B19),
            backBottom = Color(0xFF090807),
            backPattern = Color(0xFFC58A4E),
            backAccent = Color(0xFFE9C28D),
            backInk = Color(0xFF080706),
        )
        ShelemDeckSkin.SAFFRON_GARDEN -> ShelemDeckPalette(
            faceTop = Color(0xFFFFFBEE),
            faceBottom = Color(0xFFF7EACF),
            facePaper = Color(0xFFFFF8E9),
            ink = Color(0xFF24332B),
            redInk = Color(0xFFB54A34),
            border = Color(0xFF2F6B4C),
            gold = Color(0xFFD19A3F),
            goldSoft = Color(0xFFEBD08D),
            backTop = Color(0xFF9A681F),
            backBottom = Color(0xFF3D2912),
            backPattern = Color(0xFFF0C15A),
            backAccent = Color(0xFF2F7B5B),
            backInk = Color(0xFF33220F),
        )
    }

    fun tablePalette(theme: ShelemTableTheme): ShelemTablePalette = when (theme) {
        ShelemTableTheme.PERSIAN_CARPET -> ShelemTablePalette(
            backgroundTop = Color(0xFF3A0A11),
            backgroundBottom = Color(0xFF100306),
            feltCenter = Color(0xFF7A1722),
            feltEdge = Color(0xFF3A0911),
            pattern = Color(0xFFD7A24B),
            accent = Color(0xFFE4BD72),
            onTable = Color(0xFFFFF3D7),
            mutedOnTable = Color(0xFFE4C9A0),
            railStart = Color(0xFF2A0A0F),
            railEnd = Color(0xFF100305),
        )
        ShelemTableTheme.TURQUOISE_COURTYARD -> ShelemTablePalette(
            backgroundTop = Color(0xFF072B34),
            backgroundBottom = Color(0xFF041218),
            feltCenter = Color(0xFF0E5861),
            feltEdge = Color(0xFF062E37),
            pattern = Color(0xFF78D3CE),
            accent = Color(0xFFE3C37A),
            onTable = Color(0xFFF1FFFC),
            mutedOnTable = Color(0xFFB8E3DE),
            railStart = Color(0xFF08262C),
            railEnd = Color(0xFF031014),
        )
        ShelemTableTheme.SAFFRON_DUSK -> ShelemTablePalette(
            backgroundTop = Color(0xFF2E1A08),
            backgroundBottom = Color(0xFF120A04),
            feltCenter = Color(0xFF7A4214),
            feltEdge = Color(0xFF3A1E08),
            pattern = Color(0xFFF0BF63),
            accent = Color(0xFFFFD78A),
            onTable = Color(0xFFFFF6E5),
            mutedOnTable = Color(0xFFE8CBA0),
            railStart = Color(0xFF2A1808),
            railEnd = Color(0xFF0E0702),
        )
        ShelemTableTheme.IVORY_DIVAN -> ShelemTablePalette(
            backgroundTop = Color(0xFFEDE4D0),
            backgroundBottom = Color(0xFFCFC0A4),
            feltCenter = Color(0xFF2D6B58),
            feltEdge = Color(0xFF194638),
            pattern = Color(0xFFE8D4A0),
            accent = Color(0xFFC28D3F),
            onTable = Color(0xFFFFFBEF),
            mutedOnTable = Color(0xFFE6D6B8),
            railStart = Color(0xFF8E7A5A),
            railEnd = Color(0xFF5E4B33),
        )
    }

    fun displayFont(isPersian: Boolean): FontFamily =
        if (isPersian) ChangaFontFamily else PlayfairDisplayFontFamily

    fun bodyFont(isPersian: Boolean): FontFamily =
        if (isPersian) BalooBhaijaan2FontFamily else PlusJakartaSansFontFamily

    val tableAccentGold: Color = BurnishedGold
}
