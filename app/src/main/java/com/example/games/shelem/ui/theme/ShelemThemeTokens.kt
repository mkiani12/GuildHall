package com.example.games.shelem.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.core.theme.BalooBhaijaan2FontFamily
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ChangaFontFamily
import com.example.core.theme.PlayfairDisplayFontFamily
import com.example.core.theme.PlusJakartaSansFontFamily

/**
 * Cosmetic palettes for the unified Shelem deck and the carpet tables.
 *
 * Two grammars are merged here:
 *  - **Cinema Majlis** is the stage grammar: ebony proscenium, teal carpet,
 *    brass camera-gate frame, film-leader mono microcopy and cue lamps.
 *  - **Illuminated Court** is the information grammar: arch-top parchment
 *    plaques, manuscript double margins, hand-painted court miniatures,
 *    Persian star medallions and paired EN/FA labels.
 *
 * The stage always stays dark; anything that carries information (scores,
 * seats, the console, dialogs) is a parchment leaf. Faces and backs are drawn
 * procedurally so every card style stays crisp from a 48dp trick slot to a
 * 176dp studio preview, with no shipped bitmaps.
 */
enum class ShelemDeckSkin(
    val storageKey: String,
    val nameEn: String,
    val nameFa: String,
    val blurbEn: String,
    val blurbFa: String,
) {
    CINEMA_MAJLIS(
        storageKey = "CINEMA_MAJLIS",
        nameEn = "Cinema Majlis",
        nameFa = "سینما مجلس",
        blurbEn = "Lacquer teal, brass arabesque and a hand-painted court.",
        blurbFa = "لاک فیروزه‌ای، نگاره طلایی و دربار نقاشی‌شده.",
    ),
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
    EBONY_CINEMA(
        storageKey = "EBONY_CINEMA",
        nameEn = "Ebony Cinema",
        nameFa = "سینمای آبنوس",
        blurbEn = "Ebony proscenium, a teal carpet and a brass camera gate.",
        blurbFa = "پیش‌صحنه آبنوسی، فرش فیروزه‌ای و دروازه برنجی دوربین.",
    ),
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
    ;

    companion object {
        /**
         * Alias kept for design documents that call the merged table
         * "Cinema Majlis". The persisted identity is [EBONY_CINEMA].
         */
        val CINEMA_MAJLIS: ShelemTableTheme get() = EBONY_CINEMA
    }
}

/** Coarse filling motif of a card back. Never a repeated generic diamond tile. */
enum class ShelemBackMotif {
    /** Cinema Majlis: brass arabesque, diagonal hairline field and star. */
    MAJLIS_ARABESQUE,

    /** Shiraz Rose: crossing 45-degree lattice. */
    SHIRAZ_LATTICE,

    /** Isfahan Azure: square tile grid. */
    ISFAHAN_GRID,

    /** Qajar Noir: concentric lacquer diamonds. */
    QAJAR_DIAMOND,

    /** Saffron Garden: two-angle garden lattice. */
    SAFFRON_GARDEN,
}

/**
 * Front paper and ink for one deck skin.
 *
 * [paperHi] is the glaze at the light corner, [paperLo] the aged lower edge,
 * [line] is the inner ink rule, [fiber] the two fine fiber gradients.
 */
@Immutable
data class ShelemFacePalette(
    val paperTop: Color,
    val paperBottom: Color,
    val paperHi: Color,
    val paperLo: Color,
    val ink: Color,
    val redInk: Color,
    val brass: Color,
    val brassHi: Color,
    val line: Color,
    val fiber: Color,
)

/**
 * Card back for one deck skin.
 *
 * Every field is required: a skin without a back palette fails the unit test
 * rather than a visual review. [edge] is the 1dp gold outer edge,
 * [innerLine] the two manuscript margins, [ink] the dark bed behind the star.
 */
@Immutable
data class ShelemBackPalette(
    val fieldTop: Color,
    val fieldBottom: Color,
    val pattern: Color,
    val accent: Color,
    val edge: Color,
    val innerLine: Color,
    val ink: Color,
    val wordmark: Color,
    val wordmarkSub: Color,
    val motif: ShelemBackMotif,
)

/**
 * Suit-coded court colours: H crimson, D burnt orange, C jade, S lapis.
 * The miniature itself is shared; only sky, robe and halo change.
 */
@Immutable
data class ShelemCourtTone(
    val skyTop: Color,
    val skyBottom: Color,
    val robe: Color,
    val robeDeep: Color,
    val halo: Color,
)

/** Shared drawing ink for the hand-painted court alcove. */
@Immutable
data class ShelemCourtPalette(
    val crimson: ShelemCourtTone,
    val diamond: ShelemCourtTone,
    val club: ShelemCourtTone,
    val spade: ShelemCourtTone,
    val gold: Color,
    val goldSoft: Color,
    val skin: Color,
    val hair: Color,
    val line: Color,
) {
    /** The tone for [suit]; jokers fall back to the spade court. */
    fun tone(suit: com.example.games.shelem.model.ShelemSuit?): ShelemCourtTone = when (suit) {
        com.example.games.shelem.model.ShelemSuit.HEARTS -> crimson
        com.example.games.shelem.model.ShelemSuit.DIAMONDS -> diamond
        com.example.games.shelem.model.ShelemSuit.CLUBS -> club
        else -> spade
    }
}

/**
 * Full structural style of one deck skin.
 *
 * [legacy] keeps the flat [ShelemDeckPalette] contract alive for callers that
 * still read `ShelemCosmetics.deckPalette(skin)`; the card renderer reads
 * [face], [back] and [court] directly.
 */
@Immutable
data class ShelemCardStyle(
    val face: ShelemFacePalette,
    val back: ShelemBackPalette,
    val court: ShelemCourtPalette,
    val legacy: ShelemDeckPalette,
)

/**
 * Flat deck palette kept for source compatibility (match screen chrome,
 * lobby swatches, tutorial). New drawing code should read [ShelemCardStyle].
 */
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

/**
 * Table/carpet palette.
 *
 * The first ten fields keep the original four themes untouched. The manuscript
 * fields carry the Illuminated Court surfaces: [parchment] for information
 * leaves, [parchmentInk] for their text, [lapis]/[crimson]/[jade] for side
 * semantics and [hairline] for brass rules on dark stage surfaces.
 */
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
    val parchment: Color = Color(0xFFF2E6D0),
    val parchmentInk: Color = Color(0xFF2B2118),
    val parchmentInkSoft: Color = Color(0xFF6A5540),
    val lapis: Color = Color(0xFF1E3A62),
    val crimson: Color = Color(0xFF8F2233),
    val jade: Color = Color(0xFF2D6A50),
    val hairline: Color = Color(0x40C99A4C),
    val cue: Color = Color(0xFFC65A28),
)

/**
 * Canonical tokens of the merged visual system. Names are shared with the
 * motion controller and its comments so implementers speak one language.
 */
object ShelemMajlisColor {
    val Ebony = Color(0xFF0B0908)
    val Lacquer = Color(0xFF12100D)
    val Tobacco = Color(0xFF1B1713)
    val Bone = Color(0xFFF0E5D0)
    val BoneDim = Color(0xFFAB9C85)
    val Brass = Color(0xFFC99A4C)
    val BrassHi = Color(0xFFEFD29A)
    val BrassDeep = Color(0xFF8B652D)
    val CueOrange = Color(0xFFC65A28)

    val StageTeal = Color(0xFF0D5B59)
    val StageTealDeep = Color(0xFF073B3A)
    val TealHi = Color(0xFF73C3BA)

    val Parchment = Color(0xFFF2E6D0)
    val ParchmentHi = Color(0xFFFBF2E1)
    val ParchmentLo = Color(0xFFE6D1AF)
    val Ink = Color(0xFF2B2118)
    val InkSoft = Color(0xFF6A5540)
    val InkFaint = Color(0xFF947C5E)

    val Lapis = Color(0xFF1E3A62)
    val Crimson = Color(0xFF8F2233)
    val Jade = Color(0xFF2D6A50)

    /** Brass hairline at 25%, the standard rule on a dark stage. */
    val Hairline = Color(0x40C99A4C)

    /** Brass hairline at 12%, for secondary ticks. */
    val HairlineSoft = Color(0x1FC99A4C)

    /** Ink rule on parchment at 22%, the inner manuscript margin. */
    val InkRule = Color(0x382B2118)

    /** BrassDeep at 55%, the outer manuscript margin. */
    val BrassRule = Color(0x8C8B652D)
}

/**
 * Typography of the merged system.
 *
 * Display = Playfair Display / Changa, body = Plus Jakarta Sans / Baloo
 * Bhaijaan 2, leader microcopy = monospace at 6-8sp with 0.16-0.20em
 * tracking. Persian digits must never use the display face; they go through
 * the body (Changa) face via [faFigure].
 */
object ShelemMajlisType {
    val Mono: FontFamily = FontFamily.Monospace

    fun display(isPersian: Boolean): FontFamily = ShelemCosmetics.displayFont(isPersian)

    fun body(isPersian: Boolean): FontFamily = ShelemCosmetics.bodyFont(isPersian)

    /** Film-leader microcopy: mono, tracked, usually uppercase. */
    fun leader(
        color: Color,
        size: TextUnit = 7.sp,
        tracking: TextUnit = 0.18.em,
        weight: FontWeight = FontWeight.Medium,
    ): TextStyle = TextStyle(
        fontFamily = Mono,
        fontSize = size,
        letterSpacing = tracking,
        fontWeight = weight,
        lineHeight = size * 1.25f,
        color = color,
    )

    /** EN half of a bilingual caption: 8sp sans, uppercase, tracked. */
    fun captionEn(color: Color, size: TextUnit = 8.sp): TextStyle = TextStyle(
        fontFamily = body(false),
        fontSize = size,
        letterSpacing = 0.16.em,
        fontWeight = FontWeight.SemiBold,
        color = color,
    )

    /** FA half of a bilingual caption: Changa, 1-2sp larger than the EN half. */
    fun captionFa(color: Color, size: TextUnit = 9.5.sp): TextStyle = TextStyle(
        fontFamily = display(true),
        fontSize = size,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        lineHeight = size * 1.45f,
    )

    /** Score figures: display face, tabular numerals. */
    fun scoreFigure(color: Color, size: TextUnit = 22.sp): TextStyle = TextStyle(
        fontFamily = display(false),
        fontSize = size,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum",
        lineHeight = size,
        color = color,
    )

    /** Persian figures: Changa, never the display face. */
    fun faFigure(color: Color, size: TextUnit = 13.sp): TextStyle = TextStyle(
        fontFamily = display(true),
        fontSize = size,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = size * 1.3f,
        color = color,
    )
}

/**
 * Motion vocabulary, shared by the controller and the components.
 *
 * Flight (arc travel), Stamp (scale/squash), Gather (converge on winner),
 * Count (score count-up), Sweep (brass band across parchment), Pulse (cue
 * lamp) and Unfurl (hand reveal). Each value is the single source so the
 * match screen does not invent a second timing.
 */
object ShelemMajlisMotion {
    const val FlightLocalMs = 260
    const val FlightRemoteMs = 300
    const val FlightArcDp = 18f

    const val StampMs = 260
    const val GatherMs = 360
    const val CountMs = 520
    const val CountBump = 1.08f
    const val SweepMs = 600
    const val PulseMs = 980
    const val UnfurlMs = 380
    const val UnfurlStaggerMs = 18

    const val DealBlockMs = 230
    const val DealBudgetMs = 1200

    /** Flight easing: fast leaving the hand, soft landing. */
    val FlightEasing: Easing = CubicBezierEasing(0.2f, 0.75f, 0.2f, 1f)

    /** Deal stagger per table size; the number is also the per-seat flash window. */
    fun dealStaggerMs(seatCount: Int): Int = when (seatCount) {
        3 -> 210
        4 -> 175
        5 -> 150
        else -> 175
    }

    /**
     * Total block-deal duration: every block starts on its stagger slot and
     * the last flight still takes [DealBlockMs]. A widow block adds one slot.
     * 3p = 860 (1070 with widow), 4p = 930 (1105), 5p = 980 (1130).
     */
    fun dealTotalMs(seatCount: Int, includeWidow: Boolean): Int {
        val count = seatCount.coerceAtLeast(1)
        val stagger = dealStaggerMs(count)
        return count * stagger + DealBlockMs + if (includeWidow) stagger else 0
    }

    /** The local fan may start revealing after this delay from the deal start. */
    fun handRevealDelayMs(localStepIndex: Int, seatCount: Int): Int =
        localStepIndex * dealStaggerMs(seatCount) + 184
}

/** Corner radii and rule widths of the merged system. */
object ShelemMajlisShape {
    /** Card corner radius is 7% of the card width, never a fixed dp. */
    const val CardCornerFraction = 0.07f

    fun card(width: Dp): RoundedCornerShape {
        val radius = width * CardCornerFraction
        return RoundedCornerShape(radius)
    }

    /** Arch-top seat plaque: 46% top corners, a shallow 6dp base. */
    fun arch(bottom: Dp = 6.dp): RoundedCornerShape = RoundedCornerShape(
        topStart = CornerSize(46),
        topEnd = CornerSize(46),
        bottomEnd = CornerSize(bottom),
        bottomStart = CornerSize(bottom),
    )

    /** Console leaf and dialogs: 24dp top corners, softer base. */
    fun leaf(top: Dp = 24.dp, bottom: Dp = 18.dp): RoundedCornerShape = RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )

    val Folio = RoundedCornerShape(3.dp)
    val Slot = RoundedCornerShape(4.dp)

    val HairlineWidth = 0.8.dp
    val BrassRuleWidth = 1.dp
    val StageGateInset = 10.dp
}

object ShelemCosmetics {
    val defaultDeckSkin = ShelemDeckSkin.CINEMA_MAJLIS
    val defaultTableTheme = ShelemTableTheme.EBONY_CINEMA

    fun deckSkin(key: String?): ShelemDeckSkin =
        ShelemDeckSkin.entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) }
            ?: defaultDeckSkin

    fun tableTheme(key: String?): ShelemTableTheme {
        // Accept the design-document alias as well as the persisted key.
        if (key.equals(ShelemTableTheme.CINEMA_MAJLIS.storageKey, ignoreCase = true) ||
            key.equals("CINEMA_MAJLIS", ignoreCase = true)
        ) {
            return ShelemTableTheme.EBONY_CINEMA
        }
        return ShelemTableTheme.entries
            .firstOrNull { it.storageKey.equals(key, ignoreCase = true) }
            ?: defaultTableTheme
    }

    /**
     * Full structural style for [skin]. Every skin populates face, back and
     * court; [ShelemCardStyle.legacy] mirrors the flat palette contract.
     */
    fun cardStyle(skin: ShelemDeckSkin): ShelemCardStyle = when (skin) {
        ShelemDeckSkin.CINEMA_MAJLIS -> ShelemCardStyle(
            face = ShelemFacePalette(
                paperTop = Color(0xFFF4EBD9),
                paperBottom = Color(0xFFE8D6BA),
                paperHi = Color(0xFFFBF2E1),
                paperLo = Color(0xFFE0C9A4),
                ink = Color(0xFF241E19),
                redInk = Color(0xFFA63A2C),
                brass = Color(0xFFC99A4C),
                brassHi = Color(0xFFEFD29A),
                line = Color(0xFF6A5540),
                fiber = Color(0xFF5A4022),
            ),
            back = ShelemBackPalette(
                fieldTop = Color(0xFF0D5B59),
                fieldBottom = Color(0xFF073B3A),
                pattern = Color(0xFFC99A4C),
                accent = Color(0xFFEFD29A),
                edge = Color(0xFFC99A4C),
                innerLine = Color(0x66C99A4C),
                ink = Color(0xFF06201F),
                wordmark = Color(0xFFEFD29A),
                wordmarkSub = Color(0xFFC99A4C),
                motif = ShelemBackMotif.MAJLIS_ARABESQUE,
            ),
            court = ShelemCourtPalette(
                gold = Color(0xFFC99A4C),
                goldSoft = Color(0xFFEFD29A),
                skin = Color(0xFFE3BD94),
                hair = Color(0xFF34271F),
                line = Color(0xFF3A2B20),
                crimson = ShelemCourtTone(
                    skyTop = Color(0xFFF8E8D8),
                    skyBottom = Color(0xFFEFD4BA),
                    robe = Color(0xFF8F2233),
                    robeDeep = Color(0xFF651320),
                    halo = Color(0x61D7AA54),
                ),
                diamond = ShelemCourtTone(
                    skyTop = Color(0xFFF7EAD5),
                    skyBottom = Color(0xFFEED8B7),
                    robe = Color(0xFFA6532A),
                    robeDeep = Color(0xFF733717),
                    halo = Color(0x66D39E3F),
                ),
                club = ShelemCourtTone(
                    skyTop = Color(0xFFE8E7D3),
                    skyBottom = Color(0xFFD6D5BB),
                    robe = Color(0xFF2D6A50),
                    robeDeep = Color(0xFF1C4737),
                    halo = Color(0x5CC59E52),
                ),
                spade = ShelemCourtTone(
                    skyTop = Color(0xFFE8E3D6),
                    skyBottom = Color(0xFFD5CBBE),
                    robe = Color(0xFF1E3A62),
                    robeDeep = Color(0xFF132846),
                    halo = Color(0x59BE9E5C),
                ),
            ),
            legacy = legacyPalette(skin),
        )

        ShelemDeckSkin.SHIRAZ_ROSE -> ShelemCardStyle(
            face = ShelemFacePalette(
                paperTop = Color(0xFFFFFCF3),
                paperBottom = Color(0xFFF6EBD8),
                paperHi = Color(0xFFFFF9EC),
                paperLo = Color(0xFFE9D6BA),
                ink = Color(0xFF261D24),
                redInk = Color(0xFFA31E32),
                brass = Color(0xFFC79A45),
                brassHi = Color(0xFFE4C98A),
                line = Color(0xFF4A3A3E),
                fiber = Color(0xFF6B4A3A),
            ),
            back = ShelemBackPalette(
                fieldTop = Color(0xFF701C2A),
                fieldBottom = Color(0xFF2B0A12),
                pattern = Color(0xFFE6B75F),
                accent = Color(0xFFF3D79B),
                edge = Color(0xFFC79A45),
                innerLine = Color(0x66E6B75F),
                ink = Color(0xFF280A10),
                wordmark = Color(0xFFE6B75F),
                wordmarkSub = Color(0xFFF3D79B),
                motif = ShelemBackMotif.SHIRAZ_LATTICE,
            ),
            court = ShelemCourtPalette(
                gold = Color(0xFFC79A45),
                goldSoft = Color(0xFFE4C98A),
                skin = Color(0xFFE8C29A),
                hair = Color(0xFF2C1C1B),
                line = Color(0xFF3A2420),
                crimson = ShelemCourtTone(
                    skyTop = Color(0xFFF8E8D8),
                    skyBottom = Color(0xFFEFD4BA),
                    robe = Color(0xFF8F2F25),
                    robeDeep = Color(0xFF5E1A16),
                    halo = Color(0x61D7AA54),
                ),
                diamond = ShelemCourtTone(
                    skyTop = Color(0xFFF7EAD5),
                    skyBottom = Color(0xFFEED8B7),
                    robe = Color(0xFFA6532A),
                    robeDeep = Color(0xFF733717),
                    halo = Color(0x66D39E3F),
                ),
                club = ShelemCourtTone(
                    skyTop = Color(0xFFE8E7D3),
                    skyBottom = Color(0xFFD6D5BB),
                    robe = Color(0xFF273B38),
                    robeDeep = Color(0xFF172725),
                    halo = Color(0x5CC59E52),
                ),
                spade = ShelemCourtTone(
                    skyTop = Color(0xFFE8E3D6),
                    skyBottom = Color(0xFFD5CBBE),
                    robe = Color(0xFF2A3A55),
                    robeDeep = Color(0xFF1A2436),
                    halo = Color(0x59BE9E5C),
                ),
            ),
            legacy = legacyPalette(skin),
        )

        ShelemDeckSkin.ISFAHAN_AZURE -> ShelemCardStyle(
            face = ShelemFacePalette(
                paperTop = Color(0xFFFCFBF4),
                paperBottom = Color(0xFFEAF2EE),
                paperHi = Color(0xFFF8FBF7),
                paperLo = Color(0xFFD8E6DF),
                ink = Color(0xFF102A33),
                redInk = Color(0xFFB63A48),
                brass = Color(0xFFC8A04F),
                brassHi = Color(0xFFE7D29B),
                line = Color(0xFF2E4A50),
                fiber = Color(0xFF3E625E),
            ),
            back = ShelemBackPalette(
                fieldTop = Color(0xFF0C5065),
                fieldBottom = Color(0xFF06222F),
                pattern = Color(0xFF79D3D0),
                accent = Color(0xFFF0CE7A),
                edge = Color(0xFFC8A04F),
                innerLine = Color(0x6679D3D0),
                ink = Color(0xFF05202A),
                wordmark = Color(0xFFF0CE7A),
                wordmarkSub = Color(0xFF79D3D0),
                motif = ShelemBackMotif.ISFAHAN_GRID,
            ),
            court = ShelemCourtPalette(
                gold = Color(0xFFC8A04F),
                goldSoft = Color(0xFFE7D29B),
                skin = Color(0xFFE8C29A),
                hair = Color(0xFF22302C),
                line = Color(0xFF2A3C3A),
                crimson = ShelemCourtTone(
                    skyTop = Color(0xFFF5EBDA),
                    skyBottom = Color(0xFFE7D6BC),
                    robe = Color(0xFFA94525),
                    robeDeep = Color(0xFF6F2A15),
                    halo = Color(0x61D7AA54),
                ),
                diamond = ShelemCourtTone(
                    skyTop = Color(0xFFF6EEDA),
                    skyBottom = Color(0xFFE9DDBE),
                    robe = Color(0xFFB05C2C),
                    robeDeep = Color(0xFF7A3A17),
                    halo = Color(0x66D39E3F),
                ),
                club = ShelemCourtTone(
                    skyTop = Color(0xFFE4EDE6),
                    skyBottom = Color(0xFFCDDCD3),
                    robe = Color(0xFF235C4F),
                    robeDeep = Color(0xFF143C33),
                    halo = Color(0x5CC59E52),
                ),
                spade = ShelemCourtTone(
                    skyTop = Color(0xFFE6E9E0),
                    skyBottom = Color(0xFFCFD6C9),
                    robe = Color(0xFF23406A),
                    robeDeep = Color(0xFF152A48),
                    halo = Color(0x59BE9E5C),
                ),
            ),
            legacy = legacyPalette(skin),
        )

        ShelemDeckSkin.QAJAR_NOIR -> ShelemCardStyle(
            face = ShelemFacePalette(
                paperTop = Color(0xFFF8F1E3),
                paperBottom = Color(0xFFE8DCC6),
                paperHi = Color(0xFFF5EDDE),
                paperLo = Color(0xFFD9C8AC),
                ink = Color(0xFF201D1B),
                redInk = Color(0xFFA64B34),
                brass = Color(0xFFC28745),
                brassHi = Color(0xFFE3BE85),
                line = Color(0xFF4B443E),
                fiber = Color(0xFF6B5137),
            ),
            back = ShelemBackPalette(
                fieldTop = Color(0xFF1E1B19),
                fieldBottom = Color(0xFF090807),
                pattern = Color(0xFFC58A4E),
                accent = Color(0xFFE9C28D),
                edge = Color(0xFFC28745),
                innerLine = Color(0x66C58A4E),
                ink = Color(0xFF080706),
                wordmark = Color(0xFFE9C28D),
                wordmarkSub = Color(0xFFC58A4E),
                motif = ShelemBackMotif.QAJAR_DIAMOND,
            ),
            court = ShelemCourtPalette(
                gold = Color(0xFFC28745),
                goldSoft = Color(0xFFE3BE85),
                skin = Color(0xFFE8C29A),
                hair = Color(0xFF241F1B),
                line = Color(0xFF3A2F26),
                crimson = ShelemCourtTone(
                    skyTop = Color(0xFFF7EEDC),
                    skyBottom = Color(0xFFE9D9BE),
                    robe = Color(0xFFA43C1C),
                    robeDeep = Color(0xFF6C2410),
                    halo = Color(0x61D7AA54),
                ),
                diamond = ShelemCourtTone(
                    skyTop = Color(0xFFF7EEDC),
                    skyBottom = Color(0xFFE9D9BE),
                    robe = Color(0xFFA85A2A),
                    robeDeep = Color(0xFF70391A),
                    halo = Color(0x66D39E3F),
                ),
                club = ShelemCourtTone(
                    skyTop = Color(0xFFE7E2D6),
                    skyBottom = Color(0xFFD2C9B7),
                    robe = Color(0xFF2A4A42),
                    robeDeep = Color(0xFF18302B),
                    halo = Color(0x5CC59E52),
                ),
                spade = ShelemCourtTone(
                    skyTop = Color(0xFFE7E2D6),
                    skyBottom = Color(0xFFD2C9B7),
                    robe = Color(0xFF2A3550),
                    robeDeep = Color(0xFF1A2237),
                    halo = Color(0x59BE9E5C),
                ),
            ),
            legacy = legacyPalette(skin),
        )

        ShelemDeckSkin.SAFFRON_GARDEN -> ShelemCardStyle(
            face = ShelemFacePalette(
                paperTop = Color(0xFFFFFBEE),
                paperBottom = Color(0xFFF7EACF),
                paperHi = Color(0xFFFFF8E9),
                paperLo = Color(0xFFEBD8AE),
                ink = Color(0xFF24332B),
                redInk = Color(0xFFB54A34),
                brass = Color(0xFFD19A3F),
                brassHi = Color(0xFFEBD08D),
                line = Color(0xFF3F5247),
                fiber = Color(0xFF6E5A31),
            ),
            back = ShelemBackPalette(
                fieldTop = Color(0xFF9A681F),
                fieldBottom = Color(0xFF3D2912),
                pattern = Color(0xFFF0C15A),
                accent = Color(0xFF2F7B5B),
                edge = Color(0xFFEBD08D),
                innerLine = Color(0x66F0C15A),
                ink = Color(0xFF33220F),
                wordmark = Color(0xFFF0C15A),
                wordmarkSub = Color(0xFFEBD08D),
                motif = ShelemBackMotif.SAFFRON_GARDEN,
            ),
            court = ShelemCourtPalette(
                gold = Color(0xFFD19A3F),
                goldSoft = Color(0xFFEBD08D),
                skin = Color(0xFFEAC69B),
                hair = Color(0xFF2C2418),
                line = Color(0xFF3F3524),
                crimson = ShelemCourtTone(
                    skyTop = Color(0xFFFBF1D8),
                    skyBottom = Color(0xFFF0DFBE),
                    robe = Color(0xFFB54A34),
                    robeDeep = Color(0xFF7A2A1C),
                    halo = Color(0x61D7AA54),
                ),
                diamond = ShelemCourtTone(
                    skyTop = Color(0xFFFBF1D8),
                    skyBottom = Color(0xFFF0DFBE),
                    robe = Color(0xFFB5652E),
                    robeDeep = Color(0xFF7A3F1A),
                    halo = Color(0x66D39E3F),
                ),
                club = ShelemCourtTone(
                    skyTop = Color(0xFFE9EFE0),
                    skyBottom = Color(0xFFD3E0C8),
                    robe = Color(0xFF2F6B4C),
                    robeDeep = Color(0xFF1D4631),
                    halo = Color(0x5CC59E52),
                ),
                spade = ShelemCourtTone(
                    skyTop = Color(0xFFE6EBE2),
                    skyBottom = Color(0xFFCDD8CA),
                    robe = Color(0xFF33506A),
                    robeDeep = Color(0xFF1F3247),
                    halo = Color(0x59BE9E5C),
                ),
            ),
            legacy = legacyPalette(skin),
        )
    }

    /**
     * Flat palette mirror. Values for the four original skins are byte-for-byte
     * what shipped before, so existing screens and stored preferences keep
     * their exact look.
     */
    fun deckPalette(skin: ShelemDeckSkin): ShelemDeckPalette = legacyPalette(skin)

    private fun legacyPalette(skin: ShelemDeckSkin): ShelemDeckPalette = when (skin) {
        ShelemDeckSkin.CINEMA_MAJLIS -> ShelemDeckPalette(
            faceTop = Color(0xFFF4EBD9),
            faceBottom = Color(0xFFE8D6BA),
            facePaper = Color(0xFFFBF2E1),
            ink = Color(0xFF241E19),
            redInk = Color(0xFFA63A2C),
            border = Color(0xFF8B652D),
            gold = Color(0xFFC99A4C),
            goldSoft = Color(0xFFEFD29A),
            backTop = Color(0xFF0D5B59),
            backBottom = Color(0xFF073B3A),
            backPattern = Color(0xFFC99A4C),
            backAccent = Color(0xFFEFD29A),
            backInk = Color(0xFF06201F),
        )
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
        ShelemTableTheme.EBONY_CINEMA -> ShelemTablePalette(
            backgroundTop = Color(0xFF0B0908),
            backgroundBottom = Color(0xFF050403),
            feltCenter = Color(0xFF0D5B59),
            feltEdge = Color(0xFF073B3A),
            pattern = Color(0xFFC99A4C),
            accent = Color(0xFFEFD29A),
            onTable = Color(0xFFF0E5D0),
            mutedOnTable = Color(0xFFAB9C85),
            railStart = Color(0xFF12100D),
            railEnd = Color(0xFF090807),
            parchment = Color(0xFFF2E6D0),
            parchmentInk = Color(0xFF2B2118),
            parchmentInkSoft = Color(0xFF6A5540),
            lapis = Color(0xFF1E3A62),
            crimson = Color(0xFF8F2233),
            jade = Color(0xFF2D6A50),
            hairline = Color(0x40C99A4C),
            cue = Color(0xFFC65A28),
        )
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
            hairline = Color(0x4078D3CE),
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
            hairline = Color(0x40F0BF63),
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
            parchment = Color(0xFFFFFBEF),
            parchmentInk = Color(0xFF2B2118),
            parchmentInkSoft = Color(0xFF6A5540),
            hairline = Color(0x66C28D3F),
        )
    }

    fun displayFont(isPersian: Boolean): FontFamily =
        if (isPersian) ChangaFontFamily else PlayfairDisplayFontFamily

    fun bodyFont(isPersian: Boolean): FontFamily =
        if (isPersian) BalooBhaijaan2FontFamily else PlusJakartaSansFontFamily

    val tableAccentGold: Color = BurnishedGold
}
