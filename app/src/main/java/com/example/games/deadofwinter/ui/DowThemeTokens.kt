package com.example.games.deadofwinter.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BalooBhaijaan2FontFamily
import com.example.core.theme.ChangaFontFamily
import com.example.core.theme.JetBrainsMonoFontFamily
import com.example.core.theme.PlayfairDisplayFontFamily
import com.example.core.theme.PlusJakartaSansFontFamily

/**
 * Paper stocks used by every physical card and sheet in Dead of Winter.
 *
 * INDEX  — warm index stock for items, survivors and location dossiers.
 * FORM   — cool mimeographed stock for crisis, crossroads and reports.
 * MANILA — fibrous envelope stock for secret objectives, envelopes and shelving.
 * PHOTO  — white photo paper for image windows.
 * CARD_BACK — the reverse of a deck; manila board printed in ink.
 */
enum class DowPaperStock { INDEX, FORM, MANILA, PHOTO, CARD_BACK }

/**
 * One coherent art direction for the whole game: a frozen 1950s town printed on aged paper,
 * laid on a dark table, with rust, blood and hazard-yellow only as accents.
 *
 * THE FROSTLINE LEDGER palette. Existing call sites keep the historical property names at the
 * bottom of the object (`Green`, `ColonyNavy`, `Charcoal`, `Gold`, …); new work should prefer the
 * role tokens above them.
 */
object DowTokens {
    // ---------------------------------------------------------------------
    // Table and paper
    // ---------------------------------------------------------------------
    val Table = Color(0xFF120F0C)
    val TableWood = Color(0xFF241A13)
    val TableEdge = Color(0xFF080706)
    val Ink = Color(0xFF1B1917)
    val InkSoft = Color(0xFF39332C)
    val InkMuted = Color(0xFF4A423A)
    val Parchment = Color(0xFFD8C9A6)
    val ParchmentLight = Color(0xFFEDE4CE)
    val ParchmentWarm = Color(0xFFCBB88E)
    val ParchmentDark = Color(0xFFA8926A)
    val PaperIndex = Color(0xFFE6D9B8)
    val PaperForm = Color(0xFFD9D2BF)
    val Manila = Color(0xFFC8AE80)
    val Bone = Color(0xFFF4EEDC)
    val PaperShadow = Color(0xFF6E5C3F)

    // ---------------------------------------------------------------------
    // Printed accents — red is danger/betrayal only.
    // ---------------------------------------------------------------------
    val Oxblood = Color(0xFF6F1D27)
    val Crimson = Color(0xFF9B2340)
    val Blood = Color(0xFF4A1118)
    val ExposureRose = Color(0xFFA64C5A)
    val Rust = Color(0xFF8A4B2A)
    val Hazard = Color(0xFFC9A227)
    val Brass = Color(0xFFB08A4A)
    val Moss = Color(0xFF4F6B4E)
    val MossInk = Color(0xFF3F5A3E)
    val Frost = Color(0xFF8EA3B0)
    val Ice = Color(0xFFBFD2DA)
    val Steel = Color(0xFF5B6B72)
    val ColonyPlate = Color(0xFF2C3D4D)
    val ColonyPlateLight = Color(0xFF3A5062)
    val Snow = Color(0xFFDCE6EA)
    val Purple = Color(0xFF5B4565)
    val Lamp = Color(0xFFE8B968)

    // ---------------------------------------------------------------------
    // Legacy names kept so existing call sites keep compiling. Do not remove.
    // ---------------------------------------------------------------------
    val Charcoal = Color(0xFF24221F)
    val Gold = Hazard
    val Navy = Color(0xFF1F2B38)
    val NavyLight = Color(0xFF2C3D4D)
    val Green = Moss
    val ColonyNavy = Navy
    val ColonyNavyLight = NavyLight

    // ---------------------------------------------------------------------
    // Semantic aliases — prefer these in new chrome.
    // ---------------------------------------------------------------------
    val OnDark = Bone
    val OnDarkMuted = Parchment
    val OnPaper = Ink
    val OnPaperMuted = InkMuted
    val PaperDefault = PaperIndex
    val Danger = Crimson
    val DangerDeep = Oxblood
    val Safe = MossInk
    val Cold = Frost
    val Alert = Hazard
    val Selection = Brass
    val Chrome = Steel
    val ColonySurface = ColonyPlate

    val PlayerColors = listOf(
        Color(0xFFA83232),
        Color(0xFF2E5F86),
        Color(0xFF4C6B4C),
        Color(0xFFB08A2E),
        Color(0xFF684A72),
    )

    fun playerColor(index: Int): Color = PlayerColors[index.coerceIn(0, PlayerColors.lastIndex)]

    // Spacing scale
    val Xxs = 2.dp
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp

    // Shape/line
    val CardRadius = 6.dp
    val CardCorner = CardRadius
    val PanelRadius = 10.dp
    val Hairline = 1.dp
    val StrongLine = 2.dp
}

/**
 * Physical construction constants shared by every paper surface.
 *
 * Cards and tokens all receive a contact shadow, an ambient shadow, a top-left paper-edge
 * highlight, a bottom-right [DowTokens.PaperShadow] rule and exactly one deterministic handling
 * mark. Grain is drawn from a cached bitmap rather than per-frame dot loops.
 */
object DowMaterials {
    val ContactShadowDp = 2.dp
    val ContactShadowAlpha = 0.35f
    val AmbientShadowDp = 8.dp
    val AmbientShadowAlpha = 0.22f
    val EdgeHighlightDp = 1.dp
    val EdgeShadowDp = 1.dp

    /** Grain bitmap tile edge in pixels. The tile is generated once and repeated. */
    const val GrainTilePx = 128
    const val GrainAlpha = 0.055f
    const val MimeoLineAlpha = 0.075f
    const val RustFleckAlpha = 0.075f

    /** Number of deterministic handling marks; choose one with `seed.mod(count)`. */
    const val HandlingMarkCount = 5

    fun baseColor(stock: DowPaperStock): Color = when (stock) {
        DowPaperStock.INDEX -> DowTokens.PaperIndex
        DowPaperStock.FORM -> DowTokens.PaperForm
        DowPaperStock.MANILA -> DowTokens.Manila
        DowPaperStock.PHOTO -> DowTokens.Bone
        DowPaperStock.CARD_BACK -> DowTokens.Manila
    }

    fun lightColor(stock: DowPaperStock): Color = when (stock) {
        DowPaperStock.INDEX -> DowTokens.ParchmentLight
        DowPaperStock.FORM -> Color(0xFFE7E2D6)
        DowPaperStock.MANILA -> Color(0xFFD8C298)
        DowPaperStock.PHOTO -> Color(0xFFFFFFFF)
        DowPaperStock.CARD_BACK -> Color(0xFFD8C298)
    }

    fun shadowColor(stock: DowPaperStock): Color = when (stock) {
        DowPaperStock.INDEX -> DowTokens.ParchmentWarm
        DowPaperStock.FORM -> Color(0xFFC4BCA8)
        DowPaperStock.MANILA -> Color(0xFFAD9468)
        DowPaperStock.PHOTO -> Color(0xFFE3DED2)
        DowPaperStock.CARD_BACK -> Color(0xFFAD9468)
    }

    fun inkColor(stock: DowPaperStock): Color =
        if (stock == DowPaperStock.CARD_BACK) DowTokens.Bone else DowTokens.Ink
}

/**
 * Type roles from the design bible. The English face is Playfair / Plus Jakarta / JetBrains Mono;
 * Persian swaps to Changa / Baloo Bhaijaan 2 with zero tracking.
 *
 * The readability floor is a hard rule: functional copy is never below 11sp, stamps never below
 * 9sp, and only non-essential card codes may use 8sp.
 */
object DowType {
    val BodyFloor = 11.sp
    val StampFloor = 9.sp
    val MicroFloor = 8.sp

    private val FaDisplayWeight = FontWeight(750)

    // English roles -------------------------------------------------------
    val Display = TextStyle(
        fontFamily = PlayfairDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.2).sp,
    )
    val CardTitle = TextStyle(
        fontFamily = PlayfairDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
    )
    val ObjectName = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
    )
    val Body = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    )
    val BodySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    )
    val Label = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.8.sp,
    )
    val Stamp = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 1.1.sp,
    )
    val Instrument = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
    )
    val Micro = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 8.sp,
        lineHeight = 10.sp,
    )

    // Persian roles -------------------------------------------------------
    val DisplayFa = TextStyle(
        fontFamily = ChangaFontFamily,
        fontWeight = FaDisplayWeight,
        fontSize = 32.sp,
        lineHeight = 42.sp,
    )
    val CardTitleFa = TextStyle(
        fontFamily = ChangaFontFamily,
        fontWeight = FaDisplayWeight,
        fontSize = 21.sp,
        lineHeight = 30.sp,
    )
    val ObjectNameFa = TextStyle(
        fontFamily = BalooBhaijaan2FontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )
    val BodyFa = TextStyle(
        fontFamily = BalooBhaijaan2FontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 19.sp,
    )
    val BodySmallFa = TextStyle(
        fontFamily = BalooBhaijaan2FontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 18.sp,
    )
    val LabelFa = TextStyle(
        fontFamily = BalooBhaijaan2FontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    val StampFa = TextStyle(
        fontFamily = BalooBhaijaan2FontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    val InstrumentFa = TextStyle(
        fontFamily = BalooBhaijaan2FontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    )
    val MicroFa = TextStyle(
        fontFamily = BalooBhaijaan2FontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 8.sp,
        lineHeight = 12.sp,
    )

    // Bilingual selectors -------------------------------------------------
    fun display(isPersian: Boolean): TextStyle = if (isPersian) DisplayFa else Display
    fun cardTitle(isPersian: Boolean): TextStyle = if (isPersian) CardTitleFa else CardTitle
    fun objectName(isPersian: Boolean): TextStyle = if (isPersian) ObjectNameFa else ObjectName
    fun body(isPersian: Boolean): TextStyle = if (isPersian) BodyFa else Body
    fun bodySmall(isPersian: Boolean): TextStyle = if (isPersian) BodySmallFa else BodySmall
    fun label(isPersian: Boolean): TextStyle = if (isPersian) LabelFa else Label
    fun stamp(isPersian: Boolean): TextStyle = if (isPersian) StampFa else Stamp
    fun instrument(isPersian: Boolean): TextStyle = if (isPersian) InstrumentFa else Instrument
    fun micro(isPersian: Boolean): TextStyle = if (isPersian) MicroFa else Micro
}

/**
 * Shared layout measurements from the responsive contract. Components may use these instead of
 * inventing local magic numbers; the breakpoint decision itself stays with the host.
 */
object DowLayout {
    val HudPhone = 48.dp
    val HudTablet = 56.dp
    val DeckPhone = 88.dp
    val DeckTablet = 72.dp
    val DeckPortrait = 128.dp

    val TargetMin = 48.dp
    val TargetPrimary = 56.dp

    val RailCardCompactWidth = 136.dp
    val RailCardCompactHeight = 58.dp
    val RailCardTabletWidth = 176.dp
    val RailCardTabletHeight = 216.dp
    val RailTabTabletHeight = 72.dp

    val LocationGridCardWidth = 164.dp
    val LocationGridCardHeight = 112.dp
    val ModuleChipWidth = 72.dp
    val ModuleChipHeight = 64.dp

    val CardMinWidth: Dp = 150.dp
    val SafeMarginPhone = 8.dp
    val SafeMarginTablet = 24.dp
}
