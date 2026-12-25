package com.example.games.powergrid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.core.theme.BalooBhaijaan2FontFamily
import com.example.core.theme.ChangaFontFamily
import com.example.core.theme.JetBrainsMonoFontFamily
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.PlayfairDisplayFontFamily
import com.example.core.theme.PlusJakartaSansFontFamily
import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.model.PowerGridPlantType
import com.example.games.powergrid.model.PowerGridResource

/**
 * Power Grid "Blueprint & Copper" design tokens. Industrial navy blueprint, warm drafting
 * paper, copper current, brass trim, and live-wire red. Adapts to GuildHall light/dark themes.
 */
object PowerGridTokens {
    val isDark: Boolean
        @Composable get() = LocalIsDarkTheme.current

    // Palette aliases
    val Obsidian = PowerGridPalette.Obsidian
    val MidnightSlate = PowerGridPalette.MidnightSlate
    val BlueprintNavy = PowerGridPalette.BlueprintNavy
    val BlueprintTeal = PowerGridPalette.BlueprintTeal
    val BlueprintTealLight = PowerGridPalette.BlueprintTealLight
    val GridLine = PowerGridPalette.GridLine
    val DraftingCream = PowerGridPalette.DraftingCream
    val DraftingParchment = PowerGridPalette.DraftingParchment
    val DraftingSand = PowerGridPalette.DraftingSand
    val DraftingInk = PowerGridPalette.DraftingInk
    val DraftingInkSoft = PowerGridPalette.DraftingInkSoft
    val DraftingInkMuted = PowerGridPalette.DraftingInkMuted
    val Copper = PowerGridPalette.Copper
    val CopperBright = PowerGridPalette.CopperBright
    val CopperGlow = PowerGridPalette.CopperGlow
    val Brass = PowerGridPalette.Brass
    val BrassBright = PowerGridPalette.BrassBright
    val BrassPale = PowerGridPalette.BrassPale
    val LiveWireRed = PowerGridPalette.LiveWireRed
    val LiveWireBright = PowerGridPalette.LiveWireBright
    val GridGreen = PowerGridPalette.GridGreen
    val GridGreenBright = PowerGridPalette.GridGreenBright
    val SkyBlue = PowerGridPalette.SkyBlue
    val SkyBlueBright = PowerGridPalette.SkyBlueBright
    val WarmIvory = PowerGridPalette.WarmIvory
    val WarmIvoryMuted = PowerGridPalette.WarmIvoryMuted
    val NightMuted = PowerGridPalette.NightMuted

    val uiBackground: Color
        @Composable get() = if (isDark) Obsidian else DraftingCream
    val uiSurface: Color
        @Composable get() = if (isDark) BlueprintNavy.copy(alpha = 0.96f) else PowerGridPalette.CardLight
    val uiSurfaceAlt: Color
        @Composable get() = if (isDark) PowerGridPalette.CardDarkElevated else PowerGridPalette.CardLightElevated
    val uiSurfaceRaised: Color
        @Composable get() = if (isDark) PowerGridPalette.CardDark else PowerGridPalette.CardLight
    val uiTextPrimary: Color
        @Composable get() = if (isDark) WarmIvory else DraftingInk
    val uiTextMuted: Color
        @Composable get() = if (isDark) NightMuted else DraftingInkSoft
    val uiTextFaint: Color
        @Composable get() = if (isDark) WarmIvoryMuted.copy(alpha = 0.72f) else DraftingInkMuted
    val uiBorder: Color
        @Composable get() = if (isDark) PowerGridPalette.BorderDark else PowerGridPalette.BorderLight
    val uiHairline: Color
        @Composable get() = if (isDark) PowerGridPalette.HairlineDark else PowerGridPalette.HairlineLight
    val uiScrim: Color
        @Composable get() = if (isDark) PowerGridPalette.ScrimDark else PowerGridPalette.ScrimLight
    val boardPaper: Color get() = PowerGridPalette.MapPaper
    val boardPaperShade: Color get() = PowerGridPalette.MapPaperShade
    val boardGrid: Color get() = PowerGridPalette.BlueprintTeal.copy(alpha = 0.12f)
    val boardRegion: Color get() = PowerGridPalette.DraftingSand.copy(alpha = 0.42f)
    val boardEdge: Color get() = PowerGridPalette.MapInkMuted.copy(alpha = 0.34f)
    val boardEdgeActive: Color get() = PowerGridPalette.BusbarCopper
    val boardCityFill: Color get() = PowerGridPalette.Porcelain
    val boardCityStroke: Color get() = PowerGridPalette.BezelBrass
    val boardInk: Color get() = PowerGridPalette.MapInk
    val boardInkMuted: Color get() = PowerGridPalette.MapInkMuted
    val boardCopper: Color get() = PowerGridPalette.BusbarCopper
    val boardCopperDeep: Color get() = PowerGridPalette.BusbarCopperDeep
    val boardCopperGlow: Color get() = PowerGridPalette.BusbarCopperGlow
    val boardJade: Color get() = PowerGridPalette.SignalJade
    val boardRed: Color get() = PowerGridPalette.SignalRedDeep
    val boardAmberInk: Color get() = PowerGridPalette.SignalAmberInk

    fun regionWash(index: Int): Color = when (index.mod(6)) {
        0 -> PowerGridPalette.RegionBlueWash
        1 -> PowerGridPalette.RegionRustWash
        2 -> PowerGridPalette.RegionJadeWash
        3 -> PowerGridPalette.RegionAmberWash
        4 -> PowerGridPalette.RegionPlumWash
        else -> PowerGridPalette.RegionSlateWash
    }

    fun plantTypeInk(type: PowerGridPlantType): Color = when (type) {
        PowerGridPlantType.COAL -> PowerGridPalette.FuelCoal
        PowerGridPlantType.OIL -> PowerGridPalette.BusbarCopperDeep
        PowerGridPlantType.GARBAGE -> PowerGridPalette.FuelGarbage
        PowerGridPlantType.URANIUM -> PowerGridPalette.FuelUranium
        PowerGridPlantType.HYBRID -> PowerGridPalette.FuelFlex
        PowerGridPlantType.WIND -> PowerGridPalette.SignalCyan
        PowerGridPlantType.SOLAR -> PowerGridPalette.SignalAmberInk
    }
    val accentGold: Color
        @Composable get() = if (isDark) BrassBright else PowerGridPalette.BusbarCopperDeep
    val positiveText: Color
        @Composable get() = if (isDark) GridGreenBright else PowerGridPalette.SignalJade
    val dangerText: Color
        @Composable get() = if (isDark) PowerGridPalette.DangerRedBright else PowerGridPalette.SignalRedDeep
    val warningText: Color
        @Composable get() = if (isDark) CopperGlow else PowerGridPalette.SignalAmberInk

    fun displayFont() = PlayfairDisplayFontFamily
    fun bodyFont() = PlusJakartaSansFontFamily
    fun monoFont() = JetBrainsMonoFontFamily
    fun localizedDisplayFont(isPersian: Boolean) = if (isPersian) ChangaFontFamily else PlayfairDisplayFontFamily
    fun localizedBodyFont(isPersian: Boolean) = if (isPersian) BalooBhaijaan2FontFamily else PlusJakartaSansFontFamily

    fun resourceColor(resource: PowerGridResource): Color = when (resource) {
        PowerGridResource.COAL -> PowerGridPalette.FuelCoal
        PowerGridResource.OIL -> PowerGridPalette.FuelOil
        PowerGridResource.GARBAGE -> PowerGridPalette.FuelGarbage
        PowerGridResource.URANIUM -> PowerGridPalette.FuelUranium
    }

    fun resourceLight(resource: PowerGridResource): Color = when (resource) {
        PowerGridResource.COAL -> PowerGridPalette.FuelCoalLight
        PowerGridResource.OIL -> PowerGridPalette.FuelOilLight
        PowerGridResource.GARBAGE -> PowerGridPalette.FuelGarbageLight
        PowerGridResource.URANIUM -> PowerGridPalette.FuelUraniumGlow
    }

    @Composable
    fun resourceAccent(resource: PowerGridResource): Color = if (isDark) {
        when (resource) {
            PowerGridResource.COAL -> PowerGridPalette.FuelCoalLight
            PowerGridResource.OIL -> PowerGridPalette.FuelOilLight
            PowerGridResource.GARBAGE -> PowerGridPalette.FuelGarbageLight
            PowerGridResource.URANIUM -> PowerGridPalette.FuelUraniumGlow
        }
    } else {
        when (resource) {
            PowerGridResource.COAL -> PowerGridPalette.FuelCoal
            PowerGridResource.OIL -> PowerGridPalette.BusbarCopperDeep
            PowerGridResource.GARBAGE -> PowerGridPalette.FuelGarbage
            PowerGridResource.URANIUM -> PowerGridPalette.FuelUranium
        }
    }

    @Composable
    fun plantTypeColor(type: PowerGridPlantType): Color = if (isDark) {
        when (type) {
            PowerGridPlantType.COAL -> PowerGridPalette.FuelCoalLight
            PowerGridPlantType.OIL -> PowerGridPalette.CopperBright
            PowerGridPlantType.GARBAGE -> PowerGridPalette.FuelGarbageLight
            PowerGridPlantType.URANIUM -> PowerGridPalette.FuelUraniumGlow
            PowerGridPlantType.HYBRID -> PowerGridPalette.CopperGlow
            PowerGridPlantType.WIND -> PowerGridPalette.SignalCyanBright
            PowerGridPlantType.SOLAR -> PowerGridPalette.SolarGold
        }
    } else {
        plantTypeInk(type)
    }

    fun playerColor(colorHex: Long): Color = Color(colorHex)

    @Composable
    fun surfaceInk(): Color = MaterialTheme.colorScheme.onSurface
}
