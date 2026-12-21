package com.example.games.deadofwinter.ui.components

import com.example.core.theme.DeadOfWinterArtPalette

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowSurvivors

/** Face silhouettes used by the illustrated survivor portraits. */
enum class DowFaceShape { OVAL, ROUND, SQUARE, HEART, LONG }

/** Hair silhouettes used by the illustrated survivor portraits. */
enum class DowHairStyle {
    CROP, SIDE_PART, LONG_FLOW, BUN, PONYTAIL, MOHAWK, CURLY,
    BALD_FRINGE, BOB, AFRO, BRAIDS, SWEPT_BACK, SHAGGY, PIXIE,
}

/** Facial hair silhouettes. */
enum class DowFacialHair { NONE, STUBBLE, MUSTACHE, GOATEE, FULL_BEARD, LONG_BEARD, MUTTONCHOPS }

/** Headwear silhouettes, including the occasional pair of dog ears. */
enum class DowHeadwear {
    NONE, BEANIE, HOOD, CAP, HARD_HAT, HELMET, POLICE_CAP, USHANKA,
    WIDE_BRIM, SANTA_HAT, NURSE_CAP, BANDANA, BERET, HEADBAND, PARTY_HAT,
    CHEF_HAT, DOG_EARS,
}

/** Eyewear overlays. */
enum class DowEyewear { NONE, GLASSES, SUNGLASSES, GOGGLES, MONOCLE, EYE_PATCH }

/** Brow / mouth expression templates. */
enum class DowExpression { NEUTRAL, DETERMINED, WRY, STOIC, WORRIED, FIERCE, WARM }

/** Shoulder / coat silhouettes. */
enum class DowCoatStyle { PARKA, TRENCH, VEST, UNIFORM, HOODIE, COAT }

/** Coat trim patterns. */
enum class DowCoatPattern { SOLID, ZIP, STRIPE, BUTTONS, PATCH, FUR_TRIM }

/** Scarf wrap shapes. */
enum class DowScarfStyle { WRAPPED, LONG_TAIL, KNOTTED, COLLAR }

/** Winter backdrop composition cue. */
enum class DowBackdropCue {
    SNOW_SUN, MOON_NIGHT, PINE_RIDGE, CITY_SKYLINE, AURORA,
    LAMP_GLOW, ROOFTOPS, BLIZZARD, STAGE_LIGHTS, LAB_GLOW,
}

/** Role-flavored prop pinned to each survivor portrait. */
enum class DowRoleProp {
    BOOK, PISTOL, WHEAT, FLASHLIGHT, GAVEL, CLIPBOARD, HAMMER, STAR, BRIEFCASE, HEART,
    PILL, MOP, MEGAPHONE, WHISTLE, BADGE, KNIFE, FLOWER, CALCULATOR, APPLE, FLASK,
    MUSIC_NOTE, MASK, CROSS, STOPWATCH, PAINTBRUSH, BELL, AXE, STETHOSCOPE, PARTY, COMPASS,
    ROPE, CUP, ENVELOPE, MAGNIFIER, SYRINGE, RIFLE, DYNAMITE, LADLE, SHIELD, WRENCH,
    PEN, GUITAR, WING, BONE, CRYSTAL_BALL, MIC,
}

/** One deterministic snowflake fleck baked into a portrait trait set. */
data class DowSnowFleck(val x: Float, val y: Float, val radius: Float, val alpha: Float)

/**
 * Complete, immutable visual identity for one survivor portrait.
 *
 * All colors and silhouettes are resolved once in [DowSurvivorArtCatalog] and remembered by the
 * composable, so drawing never allocates random state or re-derives traits. [artKey] encodes the
 * full visual combination (not the card id) and is guaranteed unique across the roster.
 */
data class DowSurvivorArtTraits(
    val cardId: String,
    val skin: Color,
    val skinShade: Color,
    val skinLight: Color,
    val faceShape: DowFaceShape,
    val hair: Color,
    val hairLight: Color,
    val brow: Color,
    val hairStyle: DowHairStyle,
    val facialHair: DowFacialHair,
    val headwear: DowHeadwear,
    val headwearColor: Color,
    val headwearTrim: Color,
    val eyewear: DowEyewear,
    val expression: DowExpression,
    val coat: Color,
    val coatShade: Color,
    val coatLight: Color,
    val coatStyle: DowCoatStyle,
    val coatPattern: DowCoatPattern,
    val scarf: Color,
    val scarfShade: Color,
    val scarfStyle: DowScarfStyle,
    val backdrop: DowBackdropCue,
    val skyTop: Color,
    val skyBottom: Color,
    val backdropAccent: Color,
    val prop: DowRoleProp,
    val propAccent: Color,
    val snowflakes: List<DowSnowFleck>,
) {
    val artKey: String = buildString {
        append(faceShape.name).append('|')
        append(skin.toArgb().toUInt().toString(16)).append('|')
        append(hair.toArgb().toUInt().toString(16)).append('|')
        append(hairStyle.name).append('|')
        append(facialHair.name).append('|')
        append(headwear.name).append('|')
        append(headwearColor.toArgb().toUInt().toString(16)).append('|')
        append(headwearTrim.toArgb().toUInt().toString(16)).append('|')
        append(eyewear.name).append('|')
        append(expression.name).append('|')
        append(coat.toArgb().toUInt().toString(16)).append('|')
        append(coatStyle.name).append('|')
        append(coatPattern.name).append('|')
        append(scarf.toArgb().toUInt().toString(16)).append('|')
        append(scarfStyle.name).append('|')
        append(backdrop.name).append('|')
        append(prop.name).append('|')
        append(propAccent.toArgb().toUInt().toString(16))
    }
}

/**
 * Deterministic catalog that maps every Dead of Winter survivor card id to a rich, unique
 * illustrated portrait trait set.
 */
object DowSurvivorArtCatalog {

    private val skinTones = listOf(
        DeadOfWinterArtPalette.C_FFF4D3B8,
        DeadOfWinterArtPalette.C_FFEDC3A3,
        DeadOfWinterArtPalette.C_FFDDA982,
        DeadOfWinterArtPalette.C_FFC99066,
        DeadOfWinterArtPalette.C_FFAC7550,
        DeadOfWinterArtPalette.C_FF8C5B3A,
        DeadOfWinterArtPalette.C_FF6B432B,
        DeadOfWinterArtPalette.C_FF4E2F1F,
    )

    private val hairColors = listOf(
        DeadOfWinterArtPalette.C_FF1F1815, // espresso
        DeadOfWinterArtPalette.C_FF3B2418, // dark brown
        DeadOfWinterArtPalette.C_FF5A3420, // chestnut
        DeadOfWinterArtPalette.C_FF7C4526, // auburn
        DeadOfWinterArtPalette.C_FFA55F2B, // copper
        DeadOfWinterArtPalette.C_FFC99A55, // honey
        DeadOfWinterArtPalette.C_FFE0C58A, // blonde
        DeadOfWinterArtPalette.C_FF8A9298, // salt and pepper
        DeadOfWinterArtPalette.C_FFC4C9CE, // silver
        DeadOfWinterArtPalette.C_FF262B36, // blue black
        DeadOfWinterArtPalette.C_FFECE8DF, // snow white
    )

    private val coatColors = listOf(
        DeadOfWinterArtPalette.C_FF2F5D5B, // deep teal
        DeadOfWinterArtPalette.C_FF8E3D32, // rust
        DeadOfWinterArtPalette.C_FFB47C2C, // ochre
        DeadOfWinterArtPalette.C_FF3D5F39, // forest
        DeadOfWinterArtPalette.C_FF2E4A73, // navy
        DeadOfWinterArtPalette.C_FF5B3A69, // plum
        DeadOfWinterArtPalette.C_FF383D44, // charcoal
        DeadOfWinterArtPalette.C_FF5B6B3E, // olive
        DeadOfWinterArtPalette.C_FF9A7B5A, // camel
        DeadOfWinterArtPalette.C_FF7A2E3E, // burgundy
        DeadOfWinterArtPalette.C_FF4E6B7E, // slate blue
        DeadOfWinterArtPalette.C_FF6B4630, // brown
        DeadOfWinterArtPalette.C_FF8FA1A6, // frost grey
        DeadOfWinterArtPalette.C_FF4A3F5E, // dusk violet
        DeadOfWinterArtPalette.C_FFB55A3C, // terracotta
        DeadOfWinterArtPalette.C_FF2E6B58, // pine
    )

    private val scarfColors = listOf(
        DeadOfWinterArtPalette.C_FFD1A23B, // mustard
        DeadOfWinterArtPalette.C_FFB5483F, // crimson
        DeadOfWinterArtPalette.C_FF3F7E8C, // teal
        DeadOfWinterArtPalette.C_FF8E5BA6, // violet
        DeadOfWinterArtPalette.C_FFE6DCC8, // cream
        DeadOfWinterArtPalette.C_FF5A8F56, // green
        DeadOfWinterArtPalette.C_FFD97B45, // orange
        DeadOfWinterArtPalette.C_FF4A6FB5, // cobalt
        DeadOfWinterArtPalette.C_FFB76A7C, // rose
        DeadOfWinterArtPalette.C_FF2F6E62, // emerald
        DeadOfWinterArtPalette.C_FF8C6A4A, // tan
        DeadOfWinterArtPalette.C_FFA5B8C8, // ice
        DeadOfWinterArtPalette.C_FF6B4A8C, // purple
        DeadOfWinterArtPalette.C_FFC94F6D, // raspberry
        DeadOfWinterArtPalette.C_FFE3B07A, // peach
        DeadOfWinterArtPalette.C_FF7E9B4E, // moss
    )

    private val accentColors = listOf(
        DeadOfWinterArtPalette.C_FFC64038, // red
        DeadOfWinterArtPalette.C_FFE0A23A, // amber
        DeadOfWinterArtPalette.C_FF2E8B6E, // jade
        DeadOfWinterArtPalette.C_FF3B8FB0, // cyan
        DeadOfWinterArtPalette.C_FF7B5AA6, // violet
        DeadOfWinterArtPalette.C_FFC95B7A, // rose
        DeadOfWinterArtPalette.C_FFEDE3D0, // cream
        DeadOfWinterArtPalette.C_FF3E6E48, // forest
        DeadOfWinterArtPalette.C_FFB85C32, // rust
        DeadOfWinterArtPalette.C_FF4E6278, // slate
    )

    private data class BackdropSpec(val top: Color, val bottom: Color, val accent: Color)

    private val backdropSpecs = mapOf(
        DowBackdropCue.SNOW_SUN to BackdropSpec(DeadOfWinterArtPalette.C_FF35506A, DeadOfWinterArtPalette.C_FFA9C3CC, DeadOfWinterArtPalette.C_FFF4D79B),
        DowBackdropCue.MOON_NIGHT to BackdropSpec(DeadOfWinterArtPalette.C_FF141C33, DeadOfWinterArtPalette.C_FF3A4B6E, DeadOfWinterArtPalette.C_FFE8EEFA),
        DowBackdropCue.PINE_RIDGE to BackdropSpec(DeadOfWinterArtPalette.C_FF2C4A42, DeadOfWinterArtPalette.C_FF85A69A, DeadOfWinterArtPalette.C_FF2F6B57),
        DowBackdropCue.CITY_SKYLINE to BackdropSpec(DeadOfWinterArtPalette.C_FF343A52, DeadOfWinterArtPalette.C_FF8B8FA6, DeadOfWinterArtPalette.C_FFF2C879),
        DowBackdropCue.AURORA to BackdropSpec(DeadOfWinterArtPalette.C_FF162A3F, DeadOfWinterArtPalette.C_FF3A6D77, DeadOfWinterArtPalette.C_FF7CE0B4),
        DowBackdropCue.LAMP_GLOW to BackdropSpec(DeadOfWinterArtPalette.C_FF2A3344, DeadOfWinterArtPalette.C_FF6B7488, DeadOfWinterArtPalette.C_FFF5C96B),
        DowBackdropCue.ROOFTOPS to BackdropSpec(DeadOfWinterArtPalette.C_FF3D4A5C, DeadOfWinterArtPalette.C_FFA6B7C5, DeadOfWinterArtPalette.C_FFE9DCC7),
        DowBackdropCue.BLIZZARD to BackdropSpec(DeadOfWinterArtPalette.C_FF566777, DeadOfWinterArtPalette.C_FFC6D6DF, DeadOfWinterArtPalette.C_FFF4F8FB),
        DowBackdropCue.STAGE_LIGHTS to BackdropSpec(DeadOfWinterArtPalette.C_FF3A2447, DeadOfWinterArtPalette.C_FF7A4B7D, DeadOfWinterArtPalette.C_FFFFD479),
        DowBackdropCue.LAB_GLOW to BackdropSpec(DeadOfWinterArtPalette.C_FF1F3B40, DeadOfWinterArtPalette.C_FF4C8A8A, DeadOfWinterArtPalette.C_FF9FF0E0),
    )

    private val headwearRotation = listOf(
        DowHeadwear.BEANIE,
        DowHeadwear.CAP,
        DowHeadwear.HOOD,
        DowHeadwear.WIDE_BRIM,
        DowHeadwear.BANDANA,
        DowHeadwear.HEADBAND,
        DowHeadwear.BERET,
        DowHeadwear.USHANKA,
        DowHeadwear.HELMET,
        DowHeadwear.HARD_HAT,
        DowHeadwear.POLICE_CAP,
        DowHeadwear.BEANIE,
        DowHeadwear.CAP,
        DowHeadwear.NONE,
        DowHeadwear.NONE,
    )

    private val expressions = DowExpression.values().toList()
    private val faceShapes = DowFaceShape.values().toList()
    private val coatStyles = DowCoatStyle.values().toList()
    private val scarfStyles = DowScarfStyle.values().toList()
    private val coatPatterns = DowCoatPattern.values().toList()

    private data class TraitsOverride(
        val prop: DowRoleProp,
        val faceShape: DowFaceShape? = null,
        val hairStyle: DowHairStyle? = null,
        val hairColor: Int? = null,
        val facialHair: DowFacialHair? = null,
        val headwear: DowHeadwear? = null,
        val headwearColor: Color? = null,
        val eyewear: DowEyewear? = null,
        val expression: DowExpression? = null,
        val coatColor: Int? = null,
        val coatStyle: DowCoatStyle? = null,
        val scarfColor: Int? = null,
        val backdrop: DowBackdropCue? = null,
    )

    private val overrides: Map<String, TraitsOverride> = mapOf(
        "alexis_grey" to TraitsOverride(
            prop = DowRoleProp.BOOK, hairStyle = DowHairStyle.BUN, hairColor = 2,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.WARM,
            coatColor = 7, coatStyle = DowCoatStyle.COAT, scarfColor = 0,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "alfonso_ortega" to TraitsOverride(
            prop = DowRoleProp.PISTOL, hairStyle = DowHairStyle.SWEPT_BACK, hairColor = 1,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.NONE,
            expression = DowExpression.DETERMINED, coatColor = 11, coatStyle = DowCoatStyle.VEST,
            scarfColor = 6, backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "andrew_evans" to TraitsOverride(
            prop = DowRoleProp.WHEAT, hairStyle = DowHairStyle.CROP, hairColor = 5,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.WIDE_BRIM,
            expression = DowExpression.WARM, coatColor = 7, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 0, backdrop = DowBackdropCue.PINE_RIDGE,
        ),
        "anita_wallace" to TraitsOverride(
            prop = DowRoleProp.FLASHLIGHT, hairStyle = DowHairStyle.LONG_FLOW, hairColor = 9,
            headwear = DowHeadwear.HOOD, expression = DowExpression.STOIC,
            coatColor = 6, coatStyle = DowCoatStyle.PARKA, scarfColor = 13,
            backdrop = DowBackdropCue.AURORA,
        ),
        "annaleigh_chan" to TraitsOverride(
            prop = DowRoleProp.GAVEL, hairStyle = DowHairStyle.BOB, hairColor = 0,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.DETERMINED,
            coatColor = 9, coatStyle = DowCoatStyle.TRENCH, scarfColor = 4,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "arthur_thurston" to TraitsOverride(
            prop = DowRoleProp.CLIPBOARD, hairStyle = DowHairStyle.SIDE_PART, hairColor = 7,
            facialHair = DowFacialHair.MUSTACHE, eyewear = DowEyewear.GLASSES,
            expression = DowExpression.STOIC, coatColor = 4, coatStyle = DowCoatStyle.UNIFORM,
            scarfColor = 4, backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "ashley_ross" to TraitsOverride(
            prop = DowRoleProp.HAMMER, hairStyle = DowHairStyle.PONYTAIL, hairColor = 3,
            headwear = DowHeadwear.HARD_HAT, expression = DowExpression.DETERMINED,
            coatColor = 14, coatStyle = DowCoatStyle.PARKA, scarfColor = 2,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "atticus_sanders" to TraitsOverride(
            prop = DowRoleProp.STAR, hairStyle = DowHairStyle.CROP, hairColor = 8,
            facialHair = DowFacialHair.MUSTACHE, headwear = DowHeadwear.BERET,
            eyewear = DowEyewear.EYE_PATCH, expression = DowExpression.STOIC,
            coatColor = 6, coatStyle = DowCoatStyle.TRENCH, scarfColor = 1,
            backdrop = DowBackdropCue.PINE_RIDGE,
        ),
        "bernadette_wilson" to TraitsOverride(
            prop = DowRoleProp.BRIEFCASE, hairStyle = DowHairStyle.BUN, hairColor = 8,
            eyewear = DowEyewear.MONOCLE, expression = DowExpression.WRY,
            coatColor = 13, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 3,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "bev_russell" to TraitsOverride(
            prop = DowRoleProp.HEART, hairStyle = DowHairStyle.BUN, hairColor = 2,
            expression = DowExpression.WARM, coatColor = 2, coatStyle = DowCoatStyle.COAT,
            scarfColor = 4, backdrop = DowBackdropCue.LAMP_GLOW,
        ),
        "blue" to TraitsOverride(
            prop = DowRoleProp.PILL, hairStyle = DowHairStyle.BALD_FRINGE, hairColor = 1,
            headwear = DowHeadwear.NONE, expression = DowExpression.WORRIED,
            coatColor = 12, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 11,
            backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "brandon_kane" to TraitsOverride(
            prop = DowRoleProp.MOP, hairStyle = DowHairStyle.CROP, hairColor = 1,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.CAP,
            expression = DowExpression.WRY, coatColor = 7, coatStyle = DowCoatStyle.UNIFORM,
            scarfColor = 10, backdrop = DowBackdropCue.LAMP_GLOW,
        ),
        "brian_lee" to TraitsOverride(
            prop = DowRoleProp.MEGAPHONE, hairStyle = DowHairStyle.SWEPT_BACK, hairColor = 7,
            expression = DowExpression.WARM, coatColor = 4, coatStyle = DowCoatStyle.UNIFORM,
            scarfColor = 1, backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "buddy_davis" to TraitsOverride(
            prop = DowRoleProp.WHISTLE, hairStyle = DowHairStyle.CROP, hairColor = 5,
            headwear = DowHeadwear.HEADBAND, expression = DowExpression.WARM,
            coatColor = 2, coatStyle = DowCoatStyle.HOODIE, scarfColor = 2,
            backdrop = DowBackdropCue.PINE_RIDGE,
        ),
        "carla_thompson" to TraitsOverride(
            prop = DowRoleProp.BADGE, hairStyle = DowHairStyle.PONYTAIL, hairColor = 2,
            expression = DowExpression.DETERMINED, coatColor = 10,
            coatStyle = DowCoatStyle.UNIFORM, scarfColor = 0,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "charlotte_ross" to TraitsOverride(
            prop = DowRoleProp.KNIFE, hairStyle = DowHairStyle.BOB, hairColor = 9,
            eyewear = DowEyewear.SUNGLASSES, expression = DowExpression.WRY,
            coatColor = 6, coatStyle = DowCoatStyle.TRENCH, scarfColor = 13,
            backdrop = DowBackdropCue.MOON_NIGHT,
        ),
        "chloe_larousse" to TraitsOverride(
            prop = DowRoleProp.FLOWER, hairStyle = DowHairStyle.BUN, hairColor = 0,
            expression = DowExpression.WARM, coatColor = 5, coatStyle = DowCoatStyle.COAT,
            scarfColor = 8, backdrop = DowBackdropCue.STAGE_LIGHTS,
        ),
        "cole_winters" to TraitsOverride(
            prop = DowRoleProp.PILL, hairStyle = DowHairStyle.CROP, hairColor = 1,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.DETERMINED,
            coatColor = 15, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 2,
            backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "danica_walker" to TraitsOverride(
            prop = DowRoleProp.BOOK, hairStyle = DowHairStyle.LONG_FLOW, hairColor = 3,
            headwear = DowHeadwear.BEANIE, expression = DowExpression.WARM,
            coatColor = 5, coatStyle = DowCoatStyle.HOODIE, scarfColor = 4,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "daniel_smith" to TraitsOverride(
            prop = DowRoleProp.STAR, hairStyle = DowHairStyle.CROP, hairColor = 7,
            facialHair = DowFacialHair.MUSTACHE, headwear = DowHeadwear.WIDE_BRIM,
            expression = DowExpression.DETERMINED, coatColor = 11,
            coatStyle = DowCoatStyle.PARKA, scarfColor = 0,
            backdrop = DowBackdropCue.SNOW_SUN,
        ),
        "david_garcia" to TraitsOverride(
            prop = DowRoleProp.CALCULATOR, hairStyle = DowHairStyle.SIDE_PART, hairColor = 1,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.NEUTRAL,
            coatColor = 10, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 1,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "derek_yoshida" to TraitsOverride(
            prop = DowRoleProp.APPLE, hairStyle = DowHairStyle.SIDE_PART, hairColor = 0,
            expression = DowExpression.WARM, coatColor = 15, coatStyle = DowCoatStyle.VEST,
            scarfColor = 5, backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "edward_white" to TraitsOverride(
            prop = DowRoleProp.FLASK, hairStyle = DowHairStyle.SWEPT_BACK, hairColor = 7,
            facialHair = DowFacialHair.GOATEE, eyewear = DowEyewear.GOGGLES,
            expression = DowExpression.STOIC, coatColor = 12, coatStyle = DowCoatStyle.UNIFORM,
            scarfColor = 11, backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "elijah_jordan" to TraitsOverride(
            prop = DowRoleProp.MUSIC_NOTE, hairStyle = DowHairStyle.CROP, hairColor = 0,
            headwear = DowHeadwear.CAP, expression = DowExpression.WRY,
            coatColor = 5, coatStyle = DowCoatStyle.HOODIE, scarfColor = 7,
            backdrop = DowBackdropCue.STAGE_LIGHTS,
        ),
        "emma_han" to TraitsOverride(
            prop = DowRoleProp.BOOK, hairStyle = DowHairStyle.PONYTAIL, hairColor = 0,
            expression = DowExpression.WARM, coatColor = 8, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 8, backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "enforcer_the" to TraitsOverride(
            prop = DowRoleProp.MASK, hairStyle = DowHairStyle.CROP, hairColor = 0,
            facialHair = DowFacialHair.FULL_BEARD, headwear = DowHeadwear.HOOD,
            expression = DowExpression.FIERCE, coatColor = 6, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 1, backdrop = DowBackdropCue.MOON_NIGHT,
        ),
        "eric_parker" to TraitsOverride(
            prop = DowRoleProp.WHISTLE, hairStyle = DowHairStyle.CROP, hairColor = 4,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.CAP,
            expression = DowExpression.DETERMINED, coatColor = 1,
            coatStyle = DowCoatStyle.PARKA, scarfColor = 0,
            backdrop = DowBackdropCue.PINE_RIDGE,
        ),
        "father_fitzpatrick" to TraitsOverride(
            prop = DowRoleProp.CROSS, hairStyle = DowHairStyle.BALD_FRINGE, hairColor = 8,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.WARM,
            coatColor = 6, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 4,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "fatima_maktabi_rhodes" to TraitsOverride(
            prop = DowRoleProp.STOPWATCH, hairStyle = DowHairStyle.BRAIDS, hairColor = 0,
            headwear = DowHeadwear.HEADBAND, expression = DowExpression.FIERCE,
            coatColor = 1, coatStyle = DowCoatStyle.HOODIE, scarfColor = 7,
            backdrop = DowBackdropCue.STAGE_LIGHTS,
        ),
        "felicia_day" to TraitsOverride(
            prop = DowRoleProp.STAR, hairStyle = DowHairStyle.LONG_FLOW, hairColor = 3,
            expression = DowExpression.WARM, coatColor = 9, coatStyle = DowCoatStyle.COAT,
            scarfColor = 8, backdrop = DowBackdropCue.STAGE_LIGHTS,
        ),
        "fernanda_suarez" to TraitsOverride(
            prop = DowRoleProp.PAINTBRUSH, hairStyle = DowHairStyle.CURLY, hairColor = 0,
            headwear = DowHeadwear.BERET, expression = DowExpression.WRY,
            coatColor = 5, coatStyle = DowCoatStyle.COAT, scarfColor = 6,
            backdrop = DowBackdropCue.STAGE_LIGHTS,
        ),
        "forest_plum" to TraitsOverride(
            prop = DowRoleProp.BELL, hairStyle = DowHairStyle.SWEPT_BACK, hairColor = 10,
            facialHair = DowFacialHair.LONG_BEARD, headwear = DowHeadwear.SANTA_HAT,
            expression = DowExpression.WARM, coatColor = 1, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 4, backdrop = DowBackdropCue.SNOW_SUN,
        ),
        "gabriel_diaz" to TraitsOverride(
            prop = DowRoleProp.AXE, hairStyle = DowHairStyle.CROP, hairColor = 1,
            facialHair = DowFacialHair.MUSTACHE, headwear = DowHeadwear.HELMET,
            expression = DowExpression.DETERMINED, coatColor = 2,
            coatStyle = DowCoatStyle.UNIFORM, scarfColor = 1,
            backdrop = DowBackdropCue.SNOW_SUN,
        ),
        "george_coleman" to TraitsOverride(
            prop = DowRoleProp.CALCULATOR, hairStyle = DowHairStyle.BALD_FRINGE, hairColor = 8,
            facialHair = DowFacialHair.MUSTACHE, eyewear = DowEyewear.GLASSES,
            expression = DowExpression.STOIC, coatColor = 11, coatStyle = DowCoatStyle.UNIFORM,
            scarfColor = 10, backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "gia_najjar" to TraitsOverride(
            prop = DowRoleProp.STETHOSCOPE, hairStyle = DowHairStyle.PONYTAIL, hairColor = 1,
            expression = DowExpression.WARM, coatColor = 0, coatStyle = DowCoatStyle.UNIFORM,
            scarfColor = 11, backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "giggles" to TraitsOverride(
            prop = DowRoleProp.PARTY, hairStyle = DowHairStyle.CURLY, hairColor = 4,
            headwear = DowHeadwear.PARTY_HAT, expression = DowExpression.WARM,
            coatColor = 2, coatStyle = DowCoatStyle.COAT, scarfColor = 13,
            backdrop = DowBackdropCue.STAGE_LIGHTS,
        ),
        "gray_beard" to TraitsOverride(
            prop = DowRoleProp.KNIFE, hairStyle = DowHairStyle.LONG_FLOW, hairColor = 8,
            facialHair = DowFacialHair.LONG_BEARD, headwear = DowHeadwear.BANDANA,
            eyewear = DowEyewear.EYE_PATCH, expression = DowExpression.FIERCE,
            coatColor = 11, coatStyle = DowCoatStyle.TRENCH, scarfColor = 1,
            backdrop = DowBackdropCue.MOON_NIGHT,
        ),
        "harman_brooks" to TraitsOverride(
            prop = DowRoleProp.COMPASS, hairStyle = DowHairStyle.CROP, hairColor = 2,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.WIDE_BRIM,
            expression = DowExpression.STOIC, coatColor = 7, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 0, backdrop = DowBackdropCue.PINE_RIDGE,
        ),
        "hawk_wheeler" to TraitsOverride(
            prop = DowRoleProp.ROPE, hairStyle = DowHairStyle.BRAIDS, hairColor = 4,
            headwear = DowHeadwear.WIDE_BRIM, expression = DowExpression.DETERMINED,
            coatColor = 14, coatStyle = DowCoatStyle.PARKA, scarfColor = 2,
            backdrop = DowBackdropCue.PINE_RIDGE,
        ),
        "honiahaka" to TraitsOverride(
            prop = DowRoleProp.BRIEFCASE, hairStyle = DowHairStyle.SWEPT_BACK, hairColor = 0,
            expression = DowExpression.DETERMINED, coatColor = 4,
            coatStyle = DowCoatStyle.UNIFORM, scarfColor = 4,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "huang_fen" to TraitsOverride(
            prop = DowRoleProp.CUP, hairStyle = DowHairStyle.BUN, hairColor = 8,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.WARM,
            coatColor = 5, coatStyle = DowCoatStyle.COAT, scarfColor = 4,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "hugo_valentine" to TraitsOverride(
            prop = DowRoleProp.ENVELOPE, hairStyle = DowHairStyle.CROP, hairColor = 2,
            headwear = DowHeadwear.HELMET, expression = DowExpression.WRY,
            coatColor = 2, coatStyle = DowCoatStyle.VEST, scarfColor = 2,
            backdrop = DowBackdropCue.BLIZZARD,
        ),
        "james_meyers" to TraitsOverride(
            prop = DowRoleProp.CLIPBOARD, hairStyle = DowHairStyle.SIDE_PART, hairColor = 7,
            facialHair = DowFacialHair.GOATEE, eyewear = DowEyewear.GLASSES,
            expression = DowExpression.STOIC, coatColor = 8, coatStyle = DowCoatStyle.UNIFORM,
            scarfColor = 10, backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "jamie_gilmour" to TraitsOverride(
            prop = DowRoleProp.MAGNIFIER, hairStyle = DowHairStyle.SHAGGY, hairColor = 2,
            facialHair = DowFacialHair.STUBBLE, eyewear = DowEyewear.SUNGLASSES,
            expression = DowExpression.DETERMINED, coatColor = 8,
            coatStyle = DowCoatStyle.TRENCH, scarfColor = 7,
            backdrop = DowBackdropCue.LAMP_GLOW,
        ),
        "janet_taylor" to TraitsOverride(
            prop = DowRoleProp.SYRINGE, hairStyle = DowHairStyle.BOB, hairColor = 3,
            headwear = DowHeadwear.NURSE_CAP, expression = DowExpression.WARM,
            coatColor = 0, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 4,
            backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "jenny_clark" to TraitsOverride(
            prop = DowRoleProp.CUP, hairStyle = DowHairStyle.PONYTAIL, hairColor = 5,
            expression = DowExpression.WARM, coatColor = 14, coatStyle = DowCoatStyle.COAT,
            scarfColor = 4, backdrop = DowBackdropCue.LAMP_GLOW,
        ),
        "john_price" to TraitsOverride(
            prop = DowRoleProp.BOOK, hairStyle = DowHairStyle.SHAGGY, hairColor = 1,
            headwear = DowHeadwear.BEANIE, expression = DowExpression.WORRIED,
            coatColor = 4, coatStyle = DowCoatStyle.PARKA, scarfColor = 6,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "kd_james" to TraitsOverride(
            prop = DowRoleProp.CLIPBOARD, hairStyle = DowHairStyle.BOB, hairColor = 0,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.DETERMINED,
            coatColor = 10, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 4,
            backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "kevin_jackson" to TraitsOverride(
            prop = DowRoleProp.RIFLE, hairStyle = DowHairStyle.CROP, hairColor = 2,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.CAP,
            expression = DowExpression.STOIC, coatColor = 7, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 0, backdrop = DowBackdropCue.SNOW_SUN,
        ),
        "kodiak_colby" to TraitsOverride(
            prop = DowRoleProp.AXE, hairStyle = DowHairStyle.SHAGGY, hairColor = 2,
            facialHair = DowFacialHair.LONG_BEARD, headwear = DowHeadwear.USHANKA,
            expression = DowExpression.STOIC, coatColor = 11, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 1, backdrop = DowBackdropCue.PINE_RIDGE,
        ),
        "kumar_sen" to TraitsOverride(
            prop = DowRoleProp.MIC, hairStyle = DowHairStyle.SWEPT_BACK, hairColor = 7,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.WARM,
            coatColor = 13, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 0,
            backdrop = DowBackdropCue.STAGE_LIGHTS,
        ),
        "lily_mae" to TraitsOverride(
            prop = DowRoleProp.DYNAMITE, hairStyle = DowHairStyle.PONYTAIL, hairColor = 3,
            headwear = DowHeadwear.HARD_HAT, eyewear = DowEyewear.GOGGLES,
            expression = DowExpression.WRY, coatColor = 2, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 1, backdrop = DowBackdropCue.SNOW_SUN,
        ),
        "loretta_clay" to TraitsOverride(
            prop = DowRoleProp.LADLE, hairStyle = DowHairStyle.BUN, hairColor = 7,
            headwear = DowHeadwear.CHEF_HAT, expression = DowExpression.WARM,
            coatColor = 12, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 4,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "marcus_johnson" to TraitsOverride(
            prop = DowRoleProp.SHIELD, hairStyle = DowHairStyle.CROP, hairColor = 0,
            headwear = DowHeadwear.POLICE_CAP, eyewear = DowEyewear.SUNGLASSES,
            expression = DowExpression.STOIC, coatColor = 6, coatStyle = DowCoatStyle.UNIFORM,
            scarfColor = 0, backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "maria_lopez" to TraitsOverride(
            prop = DowRoleProp.BOOK, hairStyle = DowHairStyle.BUN, hairColor = 2,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.WARM,
            coatColor = 3, coatStyle = DowCoatStyle.COAT, scarfColor = 6,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "melissa_gupta" to TraitsOverride(
            prop = DowRoleProp.WRENCH, hairStyle = DowHairStyle.PONYTAIL, hairColor = 0,
            headwear = DowHeadwear.HARD_HAT, eyewear = DowEyewear.GOGGLES,
            expression = DowExpression.DETERMINED, coatColor = 4,
            coatStyle = DowCoatStyle.VEST, scarfColor = 2,
            backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "meryl_wolfe" to TraitsOverride(
            prop = DowRoleProp.PEN, hairStyle = DowHairStyle.BOB, hairColor = 4,
            eyewear = DowEyewear.GLASSES, expression = DowExpression.DETERMINED,
            coatColor = 8, coatStyle = DowCoatStyle.TRENCH, scarfColor = 2,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "mike_cho" to TraitsOverride(
            prop = DowRoleProp.KNIFE, hairStyle = DowHairStyle.SWEPT_BACK, hairColor = 9,
            headwear = DowHeadwear.HEADBAND, expression = DowExpression.FIERCE,
            coatColor = 6, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 1,
            backdrop = DowBackdropCue.MOON_NIGHT,
        ),
        "nadia_rivers" to TraitsOverride(
            prop = DowRoleProp.MEGAPHONE, hairStyle = DowHairStyle.BUN, hairColor = 7,
            expression = DowExpression.DETERMINED, coatColor = 4,
            coatStyle = DowCoatStyle.UNIFORM, scarfColor = 0,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "olivia_brown" to TraitsOverride(
            prop = DowRoleProp.STETHOSCOPE, hairStyle = DowHairStyle.BOB, hairColor = 2,
            expression = DowExpression.WARM, coatColor = 12,
            coatStyle = DowCoatStyle.UNIFORM, scarfColor = 2,
            backdrop = DowBackdropCue.LAB_GLOW,
        ),
        "oscar_rios" to TraitsOverride(
            prop = DowRoleProp.WRENCH, hairStyle = DowHairStyle.CROP, hairColor = 0,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.CAP,
            expression = DowExpression.WRY, coatColor = 10, coatStyle = DowCoatStyle.VEST,
            scarfColor = 6, backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "rich_sommer" to TraitsOverride(
            prop = DowRoleProp.CUP, hairStyle = DowHairStyle.CROP, hairColor = 2,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.BEANIE,
            expression = DowExpression.NEUTRAL, coatColor = 11,
            coatStyle = DowCoatStyle.HOODIE, scarfColor = 5,
            backdrop = DowBackdropCue.LAMP_GLOW,
        ),
        "roberta_plum" to TraitsOverride(
            prop = DowRoleProp.BELL, hairStyle = DowHairStyle.BUN, hairColor = 8,
            headwear = DowHeadwear.SANTA_HAT, eyewear = DowEyewear.GLASSES,
            expression = DowExpression.WARM, coatColor = 1, coatStyle = DowCoatStyle.COAT,
            scarfColor = 4, backdrop = DowBackdropCue.LAMP_GLOW,
        ),
        "rocco_bellini" to TraitsOverride(
            prop = DowRoleProp.CROSS, hairStyle = DowHairStyle.SIDE_PART, hairColor = 0,
            facialHair = DowFacialHair.MUSTACHE, expression = DowExpression.WARM,
            coatColor = 6, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 4,
            backdrop = DowBackdropCue.ROOFTOPS,
        ),
        "rod_miller" to TraitsOverride(
            prop = DowRoleProp.COMPASS, hairStyle = DowHairStyle.CROP, hairColor = 1,
            facialHair = DowFacialHair.MUSTACHE, headwear = DowHeadwear.CAP,
            expression = DowExpression.STOIC, coatColor = 1, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 0, backdrop = DowBackdropCue.SNOW_SUN,
        ),
        "rodney_smith" to TraitsOverride(
            prop = DowRoleProp.SHIELD, hairStyle = DowHairStyle.CROP, hairColor = 1,
            headwear = DowHeadwear.WIDE_BRIM, expression = DowExpression.DETERMINED,
            coatColor = 1, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 11,
            backdrop = DowBackdropCue.PINE_RIDGE,
        ),
        "rohan_patil" to TraitsOverride(
            prop = DowRoleProp.CLIPBOARD, hairStyle = DowHairStyle.SIDE_PART, hairColor = 0,
            facialHair = DowFacialHair.STUBBLE, expression = DowExpression.WARM,
            coatColor = 14, coatStyle = DowCoatStyle.VEST, scarfColor = 0,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "rosa_rodriguez" to TraitsOverride(
            prop = DowRoleProp.BADGE, hairStyle = DowHairStyle.PIXIE, hairColor = 0,
            headwear = DowHeadwear.POLICE_CAP, expression = DowExpression.FIERCE,
            coatColor = 4, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 1,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "ruckus_burley" to TraitsOverride(
            prop = DowRoleProp.GUITAR, hairStyle = DowHairStyle.SHAGGY, hairColor = 4,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.BEANIE,
            expression = DowExpression.WRY, coatColor = 7, coatStyle = DowCoatStyle.HOODIE,
            scarfColor = 6, backdrop = DowBackdropCue.LAMP_GLOW,
        ),
        "scott_wheeler" to TraitsOverride(
            prop = DowRoleProp.ENVELOPE, hairStyle = DowHairStyle.PIXIE, hairColor = 5,
            expression = DowExpression.WRY, coatColor = 10,
            coatStyle = DowCoatStyle.UNIFORM, scarfColor = 6,
            backdrop = DowBackdropCue.CITY_SKYLINE,
        ),
        "sophie_robinson" to TraitsOverride(
            prop = DowRoleProp.WING, hairStyle = DowHairStyle.PIXIE, hairColor = 5,
            headwear = DowHeadwear.CAP, expression = DowExpression.DETERMINED,
            coatColor = 4, coatStyle = DowCoatStyle.UNIFORM, scarfColor = 0,
            backdrop = DowBackdropCue.SNOW_SUN,
        ),
        "sparky" to TraitsOverride(
            prop = DowRoleProp.BONE, faceShape = DowFaceShape.ROUND,
            hairStyle = DowHairStyle.CROP, hairColor = 2, headwear = DowHeadwear.DOG_EARS,
            expression = DowExpression.WARM, coatColor = 1, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 1, backdrop = DowBackdropCue.SNOW_SUN,
        ),
        "talia_jones" to TraitsOverride(
            prop = DowRoleProp.CRYSTAL_BALL, hairStyle = DowHairStyle.LONG_FLOW,
            hairColor = 4, headwear = DowHeadwear.BANDANA, expression = DowExpression.WRY,
            coatColor = 5, coatStyle = DowCoatStyle.COAT, scarfColor = 3,
            backdrop = DowBackdropCue.MOON_NIGHT,
        ),
        "thomas_heart" to TraitsOverride(
            prop = DowRoleProp.RIFLE, hairStyle = DowHairStyle.CROP, hairColor = 1,
            facialHair = DowFacialHair.STUBBLE, headwear = DowHeadwear.HELMET,
            expression = DowExpression.FIERCE, coatColor = 7, coatStyle = DowCoatStyle.PARKA,
            scarfColor = 4, backdrop = DowBackdropCue.SNOW_SUN,
        ),
    )

    private val catalog: Map<String, DowSurvivorArtTraits> by lazy { buildCatalog() }
    private val catalogKeys: Set<String> by lazy { catalog.values.mapTo(HashSet()) { it.artKey } }

    /** Returns the unique trait set for [cardId]; unknown ids get a deterministic fallback. */
    fun traitsFor(cardId: String): DowSurvivorArtTraits {
        catalog[cardId]?.let { return it }
        if (cardId.isBlank()) return synthesize("unknown", "Unknown", "Unknown", 0)
        val rawHash = stableHash(cardId)
        val baseIndex = (rawHash and 0x7FFFFFFF) % 89
        var salt = 0
        while (true) {
            val candidate = synthesize(cardId, "", "", baseIndex, salt)
            if (candidate.artKey !in catalogKeys) return candidate
            salt++
        }
    }

    /** Stable visual identity signature used by tests to prove roster-wide uniqueness. */
    fun artKeyFor(cardId: String): String = traitsFor(cardId).artKey

    /** Ordered trait list matching [DowSurvivors.all] (plus any fallback ordering). */
    fun allRosterTraits(): List<DowSurvivorArtTraits> = DowSurvivors.all.map { traitsFor(it.id) }

    private fun buildCatalog(): Map<String, DowSurvivorArtTraits> {
        val used = HashSet<String>()
        val result = LinkedHashMap<String, DowSurvivorArtTraits>()
        DowSurvivors.all.forEachIndexed { index, def ->
            var salt = 0
            var traits: DowSurvivorArtTraits
            do {
                traits = createTraits(def.id, def.name, def.role, index, salt)
                salt++
            } while (traits.artKey in used)
            used += traits.artKey
            result[def.id] = traits
        }
        return result
    }

    private fun synthesize(
        cardId: String,
        name: String,
        role: String,
        index: Int,
        salt: Int = 0,
    ): DowSurvivorArtTraits = createTraits(cardId, name, role, index, salt)

    private fun createTraits(
        cardId: String,
        name: String,
        role: String,
        index: Int,
        salt: Int,
    ): DowSurvivorArtTraits {
        val override = overrides[cardId]
        val hash = stableHash(cardId) + salt * 0x9E3779B9.toInt()
        val n = index + salt * 13
        val h = hash.ushr(4)

        val skin = skinTones[Math.floorMod(n * 3, skinTones.size)]
        val skinShade = skin.mix(DeadOfWinterArtPalette.C_FF4E2F1F, 0.34f)
        val skinLight = skin.mix(Color.White, 0.24f)

        val faceShape = override?.faceShape
            ?: faceShapes[Math.floorMod(n * 3 + (h ushr 3), faceShapes.size)]

        val hairColorIndex = override?.hairColor
            ?: Math.floorMod(n * 5 + (h ushr 5), hairColors.size)
        val hair = hairColors[Math.floorMod(hairColorIndex, hairColors.size)]
        val hairLight = hair.mix(Color.White, 0.26f)
        val brow = hair.mix(DeadOfWinterPalette.PortraitEyeInk, if (hair.luminance() > 0.55f) 0.55f else 0.30f)

        val hairStyle = override?.hairStyle
            ?: DowHairStyle.values()[Math.floorMod(n * 5 + salt * 3 + (h ushr 7), DowHairStyle.values().size)]

        val facialHair = override?.facialHair ?: run {
            val pool = listOf(
                DowFacialHair.NONE, DowFacialHair.NONE, DowFacialHair.NONE, DowFacialHair.NONE,
                DowFacialHair.STUBBLE, DowFacialHair.STUBBLE, DowFacialHair.MUSTACHE,
                DowFacialHair.GOATEE, DowFacialHair.FULL_BEARD, DowFacialHair.LONG_BEARD,
                DowFacialHair.MUTTONCHOPS, DowFacialHair.NONE, DowFacialHair.FULL_BEARD,
            )
            pool[Math.floorMod(n * 5 + (h ushr 9), pool.size)]
        }

        val headwear = override?.headwear ?: run {
            if (Math.floorMod(n * 3 + (h ushr 11), 5) == 0) {
                headwearRotation[Math.floorMod(n * 7 + salt * 5 + (h ushr 13), headwearRotation.size)]
            } else {
                DowHeadwear.NONE
            }
        }

        val eyewear = override?.eyewear ?: run {
            when (Math.floorMod(n * 7 + salt * 5 + (h ushr 15), 17)) {
                in 0..9 -> DowEyewear.NONE
                in 10..12 -> DowEyewear.GLASSES
                13 -> DowEyewear.SUNGLASSES
                14 -> DowEyewear.GOGGLES
                15 -> DowEyewear.MONOCLE
                else -> DowEyewear.EYE_PATCH
            }
        }

        val expression = override?.expression
            ?: expressions[Math.floorMod(n * 3 + (h ushr 17), expressions.size)]

        val coat = coatColors[Math.floorMod(override?.coatColor ?: (n * 7 + (h ushr 19)), coatColors.size)]
        val coatShade = coat.mix(DeadOfWinterArtPalette.C_FF12161C, 0.36f)
        val coatLight = coat.mix(Color.White, 0.22f)
        val coatStyle = override?.coatStyle
            ?: coatStyles[Math.floorMod(n * 5 + (h ushr 21), coatStyles.size)]
        val coatPattern = coatPatterns[Math.floorMod(n * 7 + salt * 3 + (h ushr 23), coatPatterns.size)]

        var scarfIndex = override?.scarfColor
            ?: Math.floorMod(n * 5 + ((h ushr 25) % 3), scarfColors.size)
        var scarf = scarfColors[Math.floorMod(scarfIndex, scarfColors.size)]
        var guard = 0
        while (scarf == coat && guard < scarfColors.size) {
            scarfIndex++
            scarf = scarfColors[Math.floorMod(scarfIndex, scarfColors.size)]
            guard++
        }
        val scarfShade = scarf.mix(DeadOfWinterArtPalette.C_FF12161C, 0.34f)
        val scarfStyle = scarfStyles[Math.floorMod(n * 3 + salt + (h ushr 27), scarfStyles.size)]

        val backdrop = override?.backdrop ?: run {
            val cues = DowBackdropCue.values()
            cues[Math.floorMod(n * 3 + salt * 7 + (h ushr 29), cues.size)]
        }
        val backdropSpec = backdropSpecs.getValue(backdrop)
        val accent = accentColors[Math.floorMod(n * 3 + salt * 5 + (h ushr 31), accentColors.size)]

        val (headwearColor, headwearTrim) = resolveHeadwearColors(
            headwear = headwear,
            explicitColor = override?.headwearColor,
            accent = accent,
            coat = coat,
            coatLight = coatLight,
        )

        val prop = override?.prop ?: propForRole(role, name)
        val propAccent = accentColors[Math.floorMod(n * 5 + hash, accentColors.size)]

        val flecks = buildFlecks(stableHash(cardId) xor (salt * 0x45D9F3B))

        return DowSurvivorArtTraits(
            cardId = cardId,
            skin = skin,
            skinShade = skinShade,
            skinLight = skinLight,
            faceShape = faceShape,
            hair = hair,
            hairLight = hairLight,
            brow = brow,
            hairStyle = hairStyle,
            facialHair = facialHair,
            headwear = headwear,
            headwearColor = headwearColor,
            headwearTrim = headwearTrim,
            eyewear = eyewear,
            expression = expression,
            coat = coat,
            coatShade = coatShade,
            coatLight = coatLight,
            coatStyle = coatStyle,
            coatPattern = coatPattern,
            scarf = scarf,
            scarfShade = scarfShade,
            scarfStyle = scarfStyle,
            backdrop = backdrop,
            skyTop = backdropSpec.top,
            skyBottom = backdropSpec.bottom,
            backdropAccent = backdropSpec.accent,
            prop = prop,
            propAccent = propAccent,
            snowflakes = flecks,
        )
    }

    private fun resolveHeadwearColors(
        headwear: DowHeadwear,
        explicitColor: Color?,
        accent: Color,
        coat: Color,
        coatLight: Color,
    ): Pair<Color, Color> {
        explicitColor?.let { return it to it.mix(Color.White, 0.55f) }
        return when (headwear) {
            DowHeadwear.HARD_HAT -> DeadOfWinterArtPalette.C_FFE0B040 to DeadOfWinterArtPalette.C_FFB07E22
            DowHeadwear.POLICE_CAP -> DeadOfWinterArtPalette.C_FF263A5C to DeadOfWinterArtPalette.C_FF16233A
            DowHeadwear.NURSE_CAP -> DeadOfWinterArtPalette.C_FFF2EDE2 to DeadOfWinterArtPalette.C_FFC92A2A
            DowHeadwear.SANTA_HAT -> DeadOfWinterArtPalette.C_FFB52222 to DeadOfWinterArtPalette.C_FFF2EDE2
            DowHeadwear.PARTY_HAT -> DeadOfWinterArtPalette.C_FF7B5AA6 to DeadOfWinterArtPalette.C_FFE0A23A
            DowHeadwear.CHEF_HAT -> DeadOfWinterArtPalette.C_FFF2EDE2 to DeadOfWinterArtPalette.C_FFD7CEBC
            DowHeadwear.DOG_EARS -> DeadOfWinterArtPalette.C_FF6B432B to DeadOfWinterArtPalette.C_FF8C5B3A
            DowHeadwear.WIDE_BRIM -> DeadOfWinterArtPalette.C_FF6B4A2E to DeadOfWinterArtPalette.C_FFC99A55
            DowHeadwear.USHANKA -> DeadOfWinterArtPalette.C_FF4A3B32 to DeadOfWinterArtPalette.C_FFD9CDB8
            DowHeadwear.HELMET -> DeadOfWinterArtPalette.C_FF8C3B32 to DeadOfWinterArtPalette.C_FFE3B24C
            DowHeadwear.BANDANA -> accent to accent.mix(DeadOfWinterArtPalette.C_FF12161C, 0.4f)
            DowHeadwear.BERET -> accent to accent.mix(DeadOfWinterArtPalette.C_FF12161C, 0.4f)
            DowHeadwear.HEADBAND -> accent to accent.mix(DeadOfWinterArtPalette.C_FF12161C, 0.4f)
            DowHeadwear.BEANIE -> accent to accent.mix(Color.White, 0.5f)
            DowHeadwear.CAP -> accent to accent.mix(DeadOfWinterArtPalette.C_FF12161C, 0.35f)
            DowHeadwear.HOOD -> coat to coatLight
            DowHeadwear.NONE -> Color.Transparent to Color.Transparent
        }
    }

    private fun propForRole(role: String, name: String): DowRoleProp {
        val r = role.lowercase()
        val n = name.lowercase()
        return when {
            "librarian" in r || "student" in r || "teacher" in r || "principal" in r -> DowRoleProp.BOOK
            "gunsmith" in r || "sheriff" in r || "sniper" in r || "officer" in r || "guard" in r -> DowRoleProp.PISTOL
            "farmer" in r -> DowRoleProp.WHEAT
            "lawyer" in r -> DowRoleProp.GAVEL
            "doctor" in r || "nurse" in r || "therapist" in r -> DowRoleProp.STETHOSCOPE
            "pharmacist" in r || "chemist" in r || "subject" in r -> DowRoleProp.FLASK
            "artist" in r -> DowRoleProp.PAINTBRUSH
            "cook" in r || "waitress" in r -> DowRoleProp.LADLE
            "mechanic" in r || "engineer" in r || "construction" in r -> DowRoleProp.WRENCH
            "clown" in r -> DowRoleProp.PARTY
            "dog" in n -> DowRoleProp.BONE
            "pilot" in r -> DowRoleProp.WING
            "priest" in r || "father" in r -> DowRoleProp.CROSS
            "santa" in r || "mrs. claus" in r -> DowRoleProp.BELL
            "musician" in r || "dj" in r -> DowRoleProp.MUSIC_NOTE
            "athlete" in r -> DowRoleProp.STOPWATCH
            "fortune" in r -> DowRoleProp.CRYSTAL_BALL
            "chef" in r -> DowRoleProp.LADLE
            "reporter" in r || "journalist" in r -> DowRoleProp.PEN
            "fireman" in r || "woodsman" in r -> DowRoleProp.AXE
            "janitor" in r -> DowRoleProp.MOP
            "nurse" in r -> DowRoleProp.SYRINGE
            "actor" in r || "actress" in r -> DowRoleProp.STAR
            "mayor" in r || "politician" in r || "speaker" in r || "lobbyist" in r -> DowRoleProp.MEGAPHONE
            "ceo" in r || "economist" in r || "accountant" in r || "owner" in r -> DowRoleProp.BRIEFCASE
            "investigator" in r || "ranger" in r || "truck" in r -> DowRoleProp.COMPASS
            "messenger" in r || "marketing" in r -> DowRoleProp.ENVELOPE
            "nurse" in r || "guard" in r -> DowRoleProp.BADGE
            else -> DowRoleProp.STAR
        }
    }

    private fun buildFlecks(seed: Int): List<DowSnowFleck> {
        var state = seed * 1103515245 + 12345
        fun next(): Float {
            state = state * 1664525 + 1013904223
            return ((state ushr 8) and 0xFFFF).toFloat() / 65535f
        }
        return List(9) {
            DowSnowFleck(
                x = next(),
                y = next() * 0.86f + 0.04f,
                radius = 0.008f + next() * 0.014f,
                alpha = 0.16f + next() * 0.24f,
            )
        }
    }

    internal fun stableHash(text: String): Int {
        var hash = 0x811C9DC5u
        for (ch in text) {
            hash = (hash xor ch.code.toUInt()) * 0x01000193u
        }
        return hash.toInt()
    }
}

internal fun Color.mix(other: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = alpha + (other.alpha - alpha) * t,
    )
}

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue
