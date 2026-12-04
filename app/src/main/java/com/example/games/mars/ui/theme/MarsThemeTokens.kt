package com.example.games.mars.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag

/**
 * Orbital Obsidian & Martian Copper Atlas visual design system.
 *
 * Uses cool deep-space obsidian surfaces for aerospace command consoles so the
 * warm terracotta Mars globe, cerulean oceans, emerald biosphere, and luminous
 * gold MegaCredits achieve high contrast and instant visual clarity.
 */
object MarsTokens {

    // Deep-Space Orbital Console Surfaces (High Contrast vs Warm Mars Planet)
    val VoidBasalt = Color(0xFF0A0F17)
    val DeepRegolith = Color(0xFF101723)
    val PlateSurface = Color(0xFF172131)
    val PlateElevated = Color(0xFF202D42)
    val GlassBorder = Color(0xFF2E3F59)
    val ParchmentIvory = Color(0xFFF3F6FB)
    val DustMuted = Color(0xFF9EB0C8)
    val SubtleText = Color(0xFF7286A3)

    // Brushed Martian Copper & Warm Regolith Highlights
    val CopperBright = Color(0xFFF6BE6A)
    val CopperPrimary = Color(0xFFE08B43)
    val CopperDeep = Color(0xFF6B3E22)
    val RegolithGlow = Color(0xFFC7522B)
    val RegolithLight = Color(0xFFA84220)
    val RegolithDark = Color(0xFF4F1F12)

    // Global Parameter Telemetry Accents
    val TempCoral = Color(0xFFFF6647)
    val TempFrost = Color(0xFF5BC8F5)
    val OxygenEmerald = Color(0xFF39D98A)
    val OceanCerulean = Color(0xFF33AEF0)
    val OceanDeep = Color(0xFF124A78)
    val TrAmber = Color(0xFFF7C948)

    // Card Category Strips (Authentic Terraforming Mars Color Coding)
    val CardActiveBlue = Color(0xFF2B82C9)
    val CardAutomatedGreen = Color(0xFF2C9C5E)
    val CardEventRed = Color(0xFFD9533F)
    val CardCorpGold = Color(0xFFE3A83B)

    // Six Resource Semantic Badges
    val ResMc = Color(0xFFF7C948)
    val ResSteel = Color(0xFFC58250)
    val ResTitanium = Color(0xFF8AA2C4)
    val ResPlants = Color(0xFF3FD076)
    val ResEnergy = Color(0xFFB370F7)
    val ResHeat = Color(0xFFFF6B3D)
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
    }

    fun categoryLabel(category: MarsCardCategory, isPersian: Boolean): String = when (category) {
        MarsCardCategory.ACTIVE_BLUE -> if (isPersian) "فعال · دائم" else "ACTIVE"
        MarsCardCategory.AUTOMATED_GREEN -> if (isPersian) "خودکار" else "ENGINE"
        MarsCardCategory.EVENT_RED -> if (isPersian) "رویداد" else "EVENT"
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
    }
}
