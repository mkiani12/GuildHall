package com.example.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Centralized color literals for Power Grid's industrial-electrical tabletop art direction.
 * All game-module UI references these tokens (or PowerGridTokens), never raw hex values.
 */
object PowerGridPalette {
    // Shared player seat accents (copper, turbine teal, live-wire red, uranium violet, grid green, brass)
    val SEAT_COLOR_HEX: List<Long> = listOf(
        0xFFE08A3CL,
        0xFF3C9AA3L,
        0xFFD94F45L,
        0xFF8E6CC7L,
        0xFF6DA34DL,
        0xFFD9B44AL,
    )
    const val DEFAULT_SEAT_COLOR_HEX: Long = 0xFFE08A3CL

    // Core surfaces
    val Obsidian = Color(0xFF0B1014)
    val MidnightSlate = Color(0xFF11181D)
    val BlueprintNavy = Color(0xFF14232B)
    val BlueprintTeal = Color(0xFF0E3B43)
    val BlueprintTealLight = Color(0xFF145A63)
    val GridLine = Color(0xFF1E4B52)

    // Light-table paper / drafting board
    val DraftingCream = Color(0xFFF4EDDC)
    val DraftingParchment = Color(0xFFE8DFC9)
    val DraftingSand = Color(0xFFD7C9A9)
    val DraftingInk = Color(0xFF1B2224)
    val DraftingInkSoft = Color(0xFF3B474A)
    val DraftingInkMuted = Color(0xFF4A5659)

    // Metal, light, and current
    val Copper = Color(0xFFC66A2B)
    val CopperBright = Color(0xFFE08A3C)
    val CopperGlow = Color(0xFFF2B45C)
    val Brass = Color(0xFFD9A441)
    val BrassBright = Color(0xFFF1D27A)
    val BrassPale = Color(0xFFF8E7B0)
    val LiveWireRed = Color(0xFFB83A2E)
    val LiveWireBright = Color(0xFFE25B4A)
    val GridGreen = Color(0xFF5E9A55)
    val GridGreenBright = Color(0xFF8FD181)
    val SkyBlue = Color(0xFF4E9BB8)
    val SkyBlueBright = Color(0xFF8CC7DC)

    // Resources
    val CoalDark = Color(0xFF454B4E)
    val CoalLight = Color(0xFF7B8589)
    val OilDark = Color(0xFF5E3A1E)
    val OilLight = Color(0xFFC9893F)
    val GarbageDark = Color(0xFF4B6B34)
    val GarbageLight = Color(0xFF8DB86A)
    val UraniumDark = Color(0xFF4B3D86)
    val UraniumLight = Color(0xFF9A86E0)
    val WindTeal = Color(0xFF4EA7A5)
    val SolarGold = Color(0xFFD9A441)

    // Text / overlays
    val WarmIvory = Color(0xFFF7F0DF)
    val WarmIvoryMuted = Color(0xFFC8BEA8)
    val NightMuted = Color(0xFF9BA9AA)
    val ScrimDark = Color(0xCC070B0E)
    val ScrimLight = Color(0x88262A28)
    val CardDark = Color(0xEE14232B)
    val CardDarkElevated = Color(0xFF1B3038)
    val CardLight = Color(0xFFFBF7EC)
    val CardLightElevated = Color(0xFFF1E8D2)
    val BorderDark = Color(0x66F1D27A)
    val BorderLight = Color(0x88B88A3E)
    val HairlineDark = Color(0x336E8C8F)
    val HairlineLight = Color(0x446F7B78)
    val SuccessGreen = Color(0xFF3F8F62)
    val SuccessGreenBright = Color(0xFF8FD181)
    val DangerRed = Color(0xFFB83A2E)
    val DangerRedBright = Color(0xFFFF8A75)

    // "The Load Dispatcher's Table" tokens from the Power Grid design bible.
    val DispatchTable = Color(0xFF101517)
    val PanelSteel = Color(0xFF1D282D)
    val PanelSteelRaised = Color(0xFF29373E)
    val PanelSteelInset = Color(0xFF141D21)
    val BezelBrass = Color(0xFFB58A47)
    val BezelBrassBright = Color(0xFFD9B36C)
    val Porcelain = Color(0xFFEEF1E8)
    val PorcelainShadow = Color(0xFFCBD4CC)
    val MapPaper = Color(0xFFF2E8D5)
    val MapPaperShade = Color(0xFFE4D7BF)
    val MapPaperEdge = Color(0xFFC9B899)
    val MapInk = Color(0xFF17262D)
    val MapInkMuted = Color(0xFF4B5B61)
    val MapGrid = Color(0xFFB9AC94)
    val BusbarCopper = Color(0xFFB46A3A)
    val BusbarCopperDeep = Color(0xFF7A4527)
    val BusbarCopperGlow = Color(0xFFE9A066)
    val SignalRed = Color(0xFFB63426)
    val SignalRedDeep = Color(0xFF7C1F18)
    val SignalAmber = Color(0xFFDE9B2E)
    val SignalAmberInk = Color(0xFF6E470D)
    val SignalJade = Color(0xFF146348)
    val SignalJadeBright = Color(0xFF57C79D)
    val SignalCyan = Color(0xFF176073)
    val SignalCyanBright = Color(0xFF6FC3D6)
    val SignalOff = Color(0xFF506066)
    val FuelCoal = Color(0xFF393530)
    val FuelCoalLight = Color(0xFF6A6258)
    val FuelOil = Color(0xFF223D49)
    val FuelOilLight = Color(0xFF4E8090)
    val FuelGarbage = Color(0xFF475724)
    val FuelGarbageLight = Color(0xFF9BAA58)
    val FuelUranium = Color(0xFF8A2E24)
    val FuelUraniumGlow = Color(0xFFF39B7C)
    val FuelFlex = Color(0xFF6E431D)
    val RegionBlueWash = Color(0xFFD8E5EC)
    val RegionRustWash = Color(0xFFF0DFD3)
    val RegionJadeWash = Color(0xFFD9E8DE)
    val RegionAmberWash = Color(0xFFF2E6C8)
    val RegionPlumWash = Color(0xFFE7DFEE)
    val RegionSlateWash = Color(0xFFE0E5E6)
}
