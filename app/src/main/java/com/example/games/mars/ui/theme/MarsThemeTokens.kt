package com.example.games.mars.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerBg
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.DarkOutlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpSpec
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsExpansionOrigin
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag

/**
 * Terraforming Mars tokens unified with the global GuildHall Vintage Lacquer,
 * Imperial Jade & Burnished Gold design system (supporting both Light and Dark themes),
 * while retaining authentic physical Terraforming Mars board-game semantic pigments
 * for cards, resources, tags, and global terraforming tracks.
 */
object MarsTokens {

    // GuildHall-Aligned Warm Tabletop Dark Fallback Surfaces (replaces detached blue-slate)
    val VoidBasalt = DarkLacquerBg
    val DeepRegolith = DarkLacquerSurface
    val PlateSurface = DarkLacquerSurfaceVariant
    val PlateElevated = Color(0xFF3A2A24)
    val GlassBorder = DarkOutlineSepia
    val ParchmentIvory = WarmIvoryText
    val DustMuted = WarmSepiaSubtext
    val SubtleText = Color(0xFF9B8878)

    // GuildHall Burnished Gold & Warm Martian Regolith Accents
    val CopperBright = BurnishedGoldBright
    val CopperPrimary = BurnishedGold
    val CopperDeep = Color(0xFF6B4C18)
    val RegolithGlow = LacquerRed
    val RegolithLight = Color(0xFFA84220)
    val RegolithDark = Color(0xFF4F1F12)

    // Physical Board-Game Copper Turn & Phase Tracker Pigments
    val TrackCopperSheen = Color(0xFFFFCA96)
    val TrackCopperLight = Color(0xFFE89254)
    val TrackCopperMid = Color(0xFFC86A30)
    val TrackCopperDark = Color(0xFF7A3512)
    val TrackCopperRecessedDark = Color(0xFF21130D)
    val TrackCopperRecessedLight = Color(0xFFE6D4BC)
    val TrackCopperCompletedDark = Color(0xFF4B2815)
    val TrackCopperCompletedLight = Color(0xFFDAB68E)
    val SolarCoronaAmber = Color(0xFFFFB830)

    // Physical Parchment Card-Stock & Project Card-Back Tokens
    val ParchmentFaceTop = Color(0xFFF6EFE0)
    val ParchmentFaceMid = Color(0xFFECE2CE)
    val ParchmentFaceBottom = Color(0xFFDCD0B8)
    val ParchmentEdgeHighlight = Color(0xFFFFFAF0)
    val ParchmentEdgeShadow = Color(0xFFB5A48A)
    val ParchmentFiberInk = Color(0xFF8C775C)
    val CardInkDark = Color(0xFF181A1E)
    val CardInkSepiaMuted = Color(0xFF474B54)
    val CardOuterBezel = Color(0xFF1D2028)
    val RequirementMetGold = Color(0xFFF6C84C)
    val RequirementUnmetAmber = Color(0xFFE57A35)
    val CardBackDeepSpace = Color(0xFF141118)
    val CardBackRegolith = Color(0xFF2A1610)
    val CardBackEmblemGold = Color(0xFFE6A254)

    // Dynamic GuildHall Light / Dark Theme Accessors (use these across all UI chrome & dialogs)
    val uiBackground: Color
        @Composable get() = MaterialTheme.colorScheme.background

    val uiSurface: Color
        @Composable get() = MaterialTheme.colorScheme.surface

    val uiSurfaceVariant: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant

    val uiElevatedSurface: Color
        @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF332420) else MaterialTheme.colorScheme.surfaceVariant

    val uiBorder: Color
        @Composable get() = MaterialTheme.colorScheme.outline

    val uiGoldBorder: Color
        @Composable get() = if (LocalIsDarkTheme.current) BurnishedGoldBright.copy(alpha = 0.65f) else BurnishedGold.copy(alpha = 0.72f)

    val uiTextPrimary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface

    val uiTextMuted: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    val uiAccentGold: Color
        @Composable get() = if (LocalIsDarkTheme.current) BurnishedGoldBright else Color(0xFF9C6D0A)

    val uiPrimaryAction: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    val uiJadeAccent: Color
        @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF34A681) else ImperialJade

    val uiCopperTrackBg: Color
        @Composable get() = if (LocalIsDarkTheme.current) TrackCopperRecessedDark else TrackCopperRecessedLight

    val uiCopperCompletedBg: Color
        @Composable get() = if (LocalIsDarkTheme.current) TrackCopperCompletedDark else TrackCopperCompletedLight

    val uiCopperAccentText: Color
        @Composable get() = if (LocalIsDarkTheme.current) TrackCopperSheen else TrackCopperDark

    // Global Parameter Telemetry Accents (Authentic Terraforming Mars Board-Game Colors)
    val TempCoral = Color(0xFFD94A2F)
    val TempFrost = Color(0xFF46AEE0)
    val OxygenEmerald = Color(0xFF28A866)
    val OceanCerulean = Color(0xFF258FD6)
    val OceanDeep = Color(0xFF124A78)
    val TrAmber = BurnishedGoldBright

    // Card Category Strips (Authentic Terraforming Mars Color Coding)
    val CardActiveBlue = Color(0xFF2B82C9)
    val CardAutomatedGreen = Color(0xFF2C9C5E)
    val CardEventRed = Color(0xFFC43D2C)
    val CardPreludePink = Color(0xFFC23685)
    val CardCorpGold = BurnishedGold

    // Six Resource Semantic Badges (Authentic Terraforming Mars Cubes)
    val ResMc = Color(0xFFE5AE22)
    val ResSteel = Color(0xFFB56E3E)
    val ResTitanium = Color(0xFF7B90B0)
    val ResPlants = Color(0xFF35B865)
    val ResEnergy = Color(0xFF9852DC)
    val ResHeat = Color(0xFFE85A2C)
    val ProductionBrown = Color(0xFF5D3A24)
    val ProductionBorder = Color(0xFF9E6640)

    // Typography Families (bundled local .ttf assets via font-util)
    val DisplayFontEn = FontFamily(Font(R.font.space_grotesk, FontWeight.Bold))
    val DisplayFontFa = FontFamily(Font(R.font.changa, FontWeight.Bold))
    val TelemetryMono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Bold))
    val BodyFontEn = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
    val BodyFontFa = FontFamily(Font(R.font.baloo_bhaijaan_2, FontWeight.Normal))

    fun displayFont(isPersian: Boolean): FontFamily = if (isPersian) DisplayFontFa else DisplayFontEn
    fun bodyFont(isPersian: Boolean): FontFamily = if (isPersian) BodyFontFa else BodyFontEn

    fun categoryColor(category: MarsCardCategory): Color = when (category) {
        MarsCardCategory.ACTIVE_BLUE -> CardActiveBlue
        MarsCardCategory.AUTOMATED_GREEN -> CardAutomatedGreen
        MarsCardCategory.EVENT_RED -> CardEventRed
        MarsCardCategory.PRELUDE_PINK -> CardPreludePink
    }

    fun categoryLabel(category: MarsCardCategory, isPersian: Boolean): String = when (category) {
        MarsCardCategory.ACTIVE_BLUE -> if (isPersian) "فعال · دائم" else "ACTIVE"
        MarsCardCategory.AUTOMATED_GREEN -> if (isPersian) "خودکار" else "ENGINE"
        MarsCardCategory.EVENT_RED -> if (isPersian) "رویداد" else "EVENT"
        MarsCardCategory.PRELUDE_PINK -> if (isPersian) "پیش‌درآمد" else "PRELUDE"
    }

    fun cardNumberTag(card: MarsCardSpec): String = when {
        card.cardCode.isNotBlank() -> card.cardCode
        card.isPreludeExpansion -> "#P${(card.number - 300).coerceAtLeast(1).toString().padStart(2, '0')}"
        else -> "#${card.number.toString().padStart(3, '0')}"
    }

    fun expansionOriginLabel(origin: MarsExpansionOrigin, isPersian: Boolean): String = when (origin) {
        MarsExpansionOrigin.PROMO -> if (isPersian) "تبلیغاتی" else "PROMO"
        MarsExpansionOrigin.COLONIES -> if (isPersian) "مستعمرات" else "COLONIES"
        MarsExpansionOrigin.VENUS_NEXT -> if (isPersian) "ونوس" else "VENUS NEXT"
        MarsExpansionOrigin.TURMOIL -> if (isPersian) "آشوب" else "TURMOIL"
        MarsExpansionOrigin.PRELUDE_2 -> if (isPersian) "پیش‌درآمد ۲" else "PRELUDE 2"
        MarsExpansionOrigin.PRELUDE -> if (isPersian) "پیش‌درآمد" else "PRELUDE"
        MarsExpansionOrigin.CORPORATE_ERA -> if (isPersian) "عصر شرکت‌ها" else "CORPORATE ERA"
        MarsExpansionOrigin.BASE -> if (isPersian) "مجموعه پایه" else "BASE GAME"
    }

    fun expansionBadgeLabel(card: MarsCardSpec, isPersian: Boolean): String = when {
        card.expansionOrigin != MarsExpansionOrigin.BASE -> expansionOriginLabel(card.expansionOrigin, isPersian)
        card.isPreludeExpansion -> if (isPersian) "پیش‌درآمد" else "PRELUDE"
        card.corporateEra -> if (isPersian) "عصر شرکت‌ها" else "CORPORATE ERA"
        else -> if (isPersian) "مجموعه پایه" else "BASE GAME"
    }

    fun corpExpansionBadge(corp: MarsCorpSpec, isPersian: Boolean): String? = when {
        corp.isBonusExpansion -> expansionOriginLabel(corp.expansionOrigin, isPersian)
        corp.isPreludeExpansion -> if (isPersian) "پیش‌درآمد" else "PRELUDE"
        else -> null
    }

    fun corpExpansionColor(corp: MarsCorpSpec): Color = when {
        corp.isBonusExpansion -> when (corp.expansionOrigin) {
            MarsExpansionOrigin.COLONIES -> OceanCerulean
            MarsExpansionOrigin.VENUS_NEXT -> Color(0xFF4FB0C6)
            MarsExpansionOrigin.TURMOIL -> Color(0xFFD98332)
            MarsExpansionOrigin.PRELUDE_2 -> CardPreludePink
            else -> BurnishedGoldBright
        }
        corp.isPreludeExpansion -> CardPreludePink
        else -> BurnishedGoldBright
    }

    fun resourceColor(type: MarsResourceType): Color = when (type) {
        MarsResourceType.MC -> ResMc
        MarsResourceType.STEEL -> ResSteel
        MarsResourceType.TITANIUM -> ResTitanium
        MarsResourceType.PLANTS -> ResPlants
        MarsResourceType.ENERGY -> ResEnergy
        MarsResourceType.HEAT -> ResHeat
    }

    fun resourceIcon(type: MarsResourceType): ImageVector = when (type) {
        MarsResourceType.MC -> Icons.Default.MonetizationOn
        MarsResourceType.STEEL -> Icons.Default.Construction
        MarsResourceType.TITANIUM -> Icons.Default.Diamond
        MarsResourceType.PLANTS -> Icons.Default.Eco
        MarsResourceType.ENERGY -> Icons.Default.Bolt
        MarsResourceType.HEAT -> Icons.Default.LocalFireDepartment
    }

    fun resourceShortLabel(type: MarsResourceType, isPersian: Boolean): String = when (type) {
        MarsResourceType.MC -> "M€"
        MarsResourceType.STEEL -> if (isPersian) "فولاد" else "Steel"
        MarsResourceType.TITANIUM -> if (isPersian) "تیتان" else "Ti"
        MarsResourceType.PLANTS -> if (isPersian) "گیاه" else "Plants"
        MarsResourceType.ENERGY -> if (isPersian) "انرژی" else "Power"
        MarsResourceType.HEAT -> if (isPersian) "گرما" else "Heat"
    }

    fun tagColor(tag: MarsTag): Color = when (tag) {
        MarsTag.BUILDING -> Color(0xFFB36D3E)
        MarsTag.SPACE -> Color(0xFF334966)
        MarsTag.SCIENCE -> Color(0xFFE5EDF7)
        MarsTag.POWER -> Color(0xFF9148C4)
        MarsTag.EARTH -> Color(0xFF287EC4)
        MarsTag.JOVIAN -> Color(0xFFDB9B3E)
        MarsTag.PLANT -> Color(0xFF2EA355)
        MarsTag.MICROBE -> Color(0xFF81B842)
        MarsTag.ANIMAL -> Color(0xFF1F8756)
        MarsTag.CITY -> Color(0xFF678099)
        MarsTag.EVENT -> Color(0xFFE0623B)
        MarsTag.WILD -> Color(0xFF3FA89A)
    }

    fun tagIcon(tag: MarsTag): ImageVector = when (tag) {
        MarsTag.BUILDING -> Icons.Default.AccountBalance
        MarsTag.SPACE -> Icons.Default.RocketLaunch
        MarsTag.SCIENCE -> Icons.Default.Science
        MarsTag.POWER -> Icons.Default.Bolt
        MarsTag.EARTH -> Icons.Default.Public
        MarsTag.JOVIAN -> Icons.Default.WbSunny
        MarsTag.PLANT -> Icons.Default.Eco
        MarsTag.MICROBE -> Icons.Default.Biotech
        MarsTag.ANIMAL -> Icons.Default.Pets
        MarsTag.CITY -> Icons.Default.LocationCity
        MarsTag.EVENT -> Icons.Default.FlashOn
        MarsTag.WILD -> Icons.Default.Diamond
    }

    fun tagGlyph(tag: MarsTag): String = when (tag) {
        MarsTag.BUILDING -> "B"
        MarsTag.SPACE -> "★"
        MarsTag.SCIENCE -> "⚛"
        MarsTag.POWER -> "⚡"
        MarsTag.EARTH -> "⊕"
        MarsTag.JOVIAN -> "♃"
        MarsTag.PLANT -> "♣"
        MarsTag.MICROBE -> "◌"
        MarsTag.ANIMAL -> "▲"
        MarsTag.CITY -> "⌂"
        MarsTag.EVENT -> "↓"
        MarsTag.WILD -> "?"
    }
}
