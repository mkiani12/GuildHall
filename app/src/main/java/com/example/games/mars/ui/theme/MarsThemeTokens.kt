package com.example.games.mars.ui.theme

import com.example.core.theme.MarsPalette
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
import androidx.compose.ui.text.font.FontFamily
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BalooBhaijaan2FontFamily
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChangaFontFamily
import com.example.core.theme.DarkLacquerBg
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.DarkOutlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.JetBrainsMonoFontFamily
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.PlayfairDisplayFontFamily
import com.example.core.theme.PlusJakartaSansFontFamily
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
    val PlateElevated = MarsPalette.Mahogany_FF3A2A24
    val GlassBorder = DarkOutlineSepia
    val ParchmentIvory = WarmIvoryText
    val DustMuted = WarmSepiaSubtext
    val SubtleText = MarsPalette.Sepia_FF9B8878

    // GuildHall Burnished Gold & Warm Martian Regolith Accents
    val CopperBright = BurnishedGoldBright
    val CopperPrimary = BurnishedGold
    val CopperDeep = MarsPalette.Amber_FF6B4C18
    val RegolithGlow = LacquerRed
    val RegolithLight = MarsPalette.Crimson_FFA84220
    val RegolithDark = MarsPalette.Mahogany_FF4F1F12

    // Physical Board-Game Copper Turn & Phase Tracker Pigments
    val TrackCopperSheen = MarsPalette.Sepia_FFFFCA96
    val TrackCopperLight = MarsPalette.Amber_FFE89254
    val TrackCopperMid = MarsPalette.Amber_FFC86A30
    val TrackCopperDark = MarsPalette.Amber_FF7A3512
    val TrackCopperRecessedDark = MarsPalette.Mahogany_FF21130D
    val TrackCopperRecessedLight = MarsPalette.Sepia_FFE6D4BC
    val TrackCopperCompletedDark = MarsPalette.Amber_FF4B2815
    val TrackCopperCompletedLight = MarsPalette.Sepia_FFDAB68E
    val SolarCoronaAmber = MarsPalette.Amber_FFFFB830

    // Physical Parchment Card-Stock & Project Card-Back Tokens
    val ParchmentFaceTop = MarsPalette.Ivory_FFF6EFE0
    val ParchmentFaceMid = MarsPalette.Sepia_FFECE2CE
    val ParchmentFaceBottom = MarsPalette.Sepia_FFDCD0B8
    val ParchmentEdgeHighlight = MarsPalette.Ivory_FFFFFAF0
    val ParchmentEdgeShadow = MarsPalette.Sepia_FFB5A48A
    val ParchmentFiberInk = MarsPalette.Sepia_FF8C775C
    val CardInkDark = MarsPalette.Navy_FF181A1E
    val CardInkSepiaMuted = MarsPalette.Navy_FF474B54
    val CardOuterBezel = MarsPalette.Navy_FF1D2028
    val RequirementMetGold = MarsPalette.Gold_FFF6C84C
    val RequirementUnmetAmber = MarsPalette.Amber_FFE57A35
    val CardBackDeepSpace = MarsPalette.Plum_FF141118
    val CardBackRegolith = MarsPalette.Mahogany_FF2A1610
    val CardBackEmblemGold = MarsPalette.Amber_FFE6A254

    // Dynamic GuildHall Light / Dark Theme Accessors (use these across all UI chrome & dialogs)
    val uiBackground: Color
        @Composable get() = MaterialTheme.colorScheme.background

    val uiSurface: Color
        @Composable get() = MaterialTheme.colorScheme.surface

    val uiSurfaceVariant: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant

    val uiElevatedSurface: Color
        @Composable get() = if (LocalIsDarkTheme.current) MarsPalette.Mahogany_FF332420 else MaterialTheme.colorScheme.surfaceVariant

    val uiBorder: Color
        @Composable get() = MaterialTheme.colorScheme.outline

    val uiGoldBorder: Color
        @Composable get() = if (LocalIsDarkTheme.current) BurnishedGoldBright.copy(alpha = 0.65f) else BurnishedGold.copy(alpha = 0.72f)

    val uiTextPrimary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface

    val uiTextMuted: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    val uiAccentGold: Color
        @Composable get() = if (LocalIsDarkTheme.current) BurnishedGoldBright else MarsPalette.Amber_FF9C6D0A

    val uiPrimaryAction: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    val uiJadeAccent: Color
        @Composable get() = if (LocalIsDarkTheme.current) MarsPalette.Teal_FF34A681 else ImperialJade

    val uiCopperTrackBg: Color
        @Composable get() = if (LocalIsDarkTheme.current) TrackCopperRecessedDark else TrackCopperRecessedLight

    val uiCopperCompletedBg: Color
        @Composable get() = if (LocalIsDarkTheme.current) TrackCopperCompletedDark else TrackCopperCompletedLight

    val uiCopperAccentText: Color
        @Composable get() = if (LocalIsDarkTheme.current) TrackCopperSheen else TrackCopperDark

    // Global Parameter Telemetry Accents (Authentic Terraforming Mars Board-Game Colors)
    val TempCoral = MarsPalette.Crimson_FFD94A2F
    val TempFrost = MarsPalette.Teal_FF46AEE0
    val OxygenEmerald = MarsPalette.Emerald_FF28A866
    val OceanCerulean = MarsPalette.Cobalt_FF258FD6
    val OceanDeep = MarsPalette.Cobalt_FF124A78
    val TrAmber = BurnishedGoldBright

    // Card Category Strips (Authentic Terraforming Mars Color Coding)
    val CardActiveBlue = MarsPalette.Cobalt_FF2B82C9
    val CardAutomatedGreen = MarsPalette.Emerald_FF2C9C5E
    val CardEventRed = MarsPalette.Crimson_FFC43D2C
    val CardPreludePink = MarsPalette.Rose_FFC23685
    val CardCorpGold = BurnishedGold

    // Six Resource Semantic Badges (Authentic Terraforming Mars Cubes)
    val ResMc = MarsPalette.Gold_FFE5AE22
    val ResSteel = MarsPalette.Amber_FFB56E3E
    val ResTitanium = MarsPalette.Cobalt_FF7B90B0
    val ResPlants = MarsPalette.Emerald_FF35B865
    val ResEnergy = MarsPalette.Plum_FF9852DC
    val ResHeat = MarsPalette.Crimson_FFE85A2C
    val ProductionBrown = MarsPalette.Amber_FF5D3A24
    val ProductionBorder = MarsPalette.Amber_FF9E6640

    // Typography Families (unified with global core.theme.Type)
    val DisplayFontEn = PlayfairDisplayFontFamily
    val DisplayFontFa = ChangaFontFamily
    val TelemetryMono = JetBrainsMonoFontFamily
    val BodyFontEn = PlusJakartaSansFontFamily
    val BodyFontFa = BalooBhaijaan2FontFamily

    fun displayFont(isPersian: Boolean): FontFamily = if (isPersian) DisplayFontFa else DisplayFontEn
    fun bodyFont(isPersian: Boolean): FontFamily = if (isPersian) BodyFontFa else BodyFontEn
    fun monoFont(isPersian: Boolean): FontFamily = if (isPersian) BodyFontFa else TelemetryMono

    @Composable
    fun telemetryMonoFont(): FontFamily = monoFont(LocalAppStrings.current.isPersian)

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
            MarsExpansionOrigin.VENUS_NEXT -> MarsPalette.Teal_FF4FB0C6
            MarsExpansionOrigin.TURMOIL -> MarsPalette.Amber_FFD98332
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
        MarsTag.BUILDING -> MarsPalette.Amber_FFB36D3E
        MarsTag.SPACE -> MarsPalette.Navy_FF334966
        MarsTag.SCIENCE -> MarsPalette.Ivory_FFE5EDF7
        MarsTag.POWER -> MarsPalette.Plum_FF9148C4
        MarsTag.EARTH -> MarsPalette.Cobalt_FF287EC4
        MarsTag.JOVIAN -> MarsPalette.Amber_FFDB9B3E
        MarsTag.PLANT -> MarsPalette.Emerald_FF2EA355
        MarsTag.MICROBE -> MarsPalette.Emerald_FF81B842
        MarsTag.ANIMAL -> MarsPalette.Emerald_FF1F8756
        MarsTag.CITY -> MarsPalette.Cobalt_FF678099
        MarsTag.EVENT -> MarsPalette.Crimson_FFE0623B
        MarsTag.WILD -> MarsPalette.Teal_FF3FA89A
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
