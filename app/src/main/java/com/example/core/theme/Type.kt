package com.example.core.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold),
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
)

/**
 * Bold, expressive open-source Persian display typeface for headlines, titles, and banners.
 */
val LalezarFontFamily = FontFamily(
    Font(R.font.lalezar, FontWeight.Normal),
    Font(R.font.lalezar, FontWeight.Medium),
    Font(R.font.lalezar, FontWeight.SemiBold),
    Font(R.font.lalezar, FontWeight.Bold),
    Font(R.font.lalezar, FontWeight.ExtraBold),
)

/**
 * Multi-weight variable open-source Persian UI typeface (Vazirmatn) with true weight variation
 * on Android 8+ (API 26+) and clean fallback on API 24–25.
 */
@OptIn(ExperimentalTextApi::class)
val VazirmatnFontFamily = FontFamily(
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800)),
    ),
)

/**
 * Native Android Typefaces resolved from bundled res/font assets for custom Canvas drawing
 * (such as cartographic territory labels, continent banners, and army medallions).
 */
data class GuildCanvasTypefaces(
    val display: Typeface,
    val bodyBold: Typeface,
    val monoBold: Typeface,
)

fun loadGuildCanvasTypefaces(context: Context, isPersian: Boolean): GuildCanvasTypefaces {
    val display = runCatching {
        ResourcesCompat.getFont(context, if (isPersian) R.font.lalezar else R.font.playfair_display)
    }.getOrNull() ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)

    val bodyBase = runCatching {
        ResourcesCompat.getFont(context, if (isPersian) R.font.vazirmatn else R.font.plus_jakarta_sans)
    }.getOrNull() ?: Typeface.DEFAULT
    val bodyBold = Typeface.create(bodyBase, Typeface.BOLD)

    val monoBase = runCatching {
        ResourcesCompat.getFont(context, if (isPersian) R.font.vazirmatn else R.font.jetbrains_mono)
    }.getOrNull() ?: Typeface.DEFAULT
    val monoBold = Typeface.create(monoBase, Typeface.BOLD)

    return GuildCanvasTypefaces(
        display = display,
        bodyBold = bodyBold,
        monoBold = monoBold,
    )
}

@Composable
fun rememberGuildCanvasTypefaces(isPersian: Boolean): GuildCanvasTypefaces {
    val context = LocalContext.current
    return remember(context, isPersian) {
        loadGuildCanvasTypefaces(context, isPersian)
    }
}

fun guildHallTypography(isPersian: Boolean): Typography = chinatownTypography(isPersian)

fun chinatownTypography(isPersian: Boolean): Typography {
    // Persian pairs expressive Lalezar display headlines with crisp multi-weight Vazirmatn UI body.
    // All Persian letterSpacing is strictly 0.sp so cursive Arabic/Persian glyphs stay seamlessly connected.
    val display = if (isPersian) LalezarFontFamily else PlayfairDisplayFontFamily
    val body = if (isPersian) VazirmatnFontFamily else PlusJakartaSansFontFamily
    val mono = if (isPersian) VazirmatnFontFamily else JetBrainsMonoFontFamily

    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = if (isPersian) FontWeight.Normal else FontWeight.Bold,
            fontSize = if (isPersian) 34.sp else 34.sp,
            lineHeight = if (isPersian) 48.sp else 44.sp,
            letterSpacing = if (isPersian) 0.sp else (-0.5).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = if (isPersian) FontWeight.Normal else FontWeight.Bold,
            fontSize = if (isPersian) 28.sp else 26.sp,
            lineHeight = if (isPersian) 40.sp else 36.sp,
            letterSpacing = if (isPersian) 0.sp else (-0.25).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = if (isPersian) FontWeight.Normal else FontWeight.Bold,
            fontSize = if (isPersian) 24.sp else 22.sp,
            lineHeight = if (isPersian) 35.sp else 32.sp,
            letterSpacing = 0.sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = if (isPersian) FontWeight.Normal else FontWeight.SemiBold,
            fontSize = if (isPersian) 21.sp else 19.sp,
            lineHeight = if (isPersian) 31.sp else 28.sp,
            letterSpacing = 0.sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = if (isPersian) FontWeight.Normal else FontWeight.Bold,
            fontSize = if (isPersian) 19.sp else 18.sp,
            lineHeight = if (isPersian) 29.sp else 26.sp,
            letterSpacing = 0.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = if (isPersian) display else body,
            fontWeight = if (isPersian) FontWeight.Normal else FontWeight.Bold,
            fontSize = if (isPersian) 19.sp else 17.sp,
            lineHeight = if (isPersian) 28.sp else 25.sp,
            letterSpacing = 0.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Bold,
            fontSize = if (isPersian) 15.sp else 15.sp,
            lineHeight = if (isPersian) 24.sp else 22.sp,
            letterSpacing = 0.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isPersian) 13.5.sp else 13.sp,
            lineHeight = if (isPersian) 22.sp else 20.sp,
            letterSpacing = 0.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = if (isPersian) 15.sp else 15.sp,
            lineHeight = if (isPersian) 26.sp else 24.sp,
            letterSpacing = 0.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = if (isPersian) 13.5.sp else 13.sp,
            lineHeight = if (isPersian) 23.sp else 21.sp,
            letterSpacing = 0.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = if (isPersian) 12.sp else 12.sp,
            lineHeight = if (isPersian) 20.sp else 18.sp,
            letterSpacing = 0.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isPersian) 13.sp else 13.sp,
            lineHeight = if (isPersian) 21.sp else 19.sp,
            letterSpacing = if (isPersian) 0.sp else 0.3.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = mono,
            fontWeight = FontWeight.Medium,
            fontSize = if (isPersian) 12.sp else 12.sp,
            lineHeight = if (isPersian) 19.sp else 18.sp,
            letterSpacing = 0.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = mono,
            fontWeight = FontWeight.Medium,
            fontSize = if (isPersian) 10.5.sp else 10.sp,
            lineHeight = if (isPersian) 17.sp else 15.sp,
            letterSpacing = 0.sp,
        ),
    )
}
