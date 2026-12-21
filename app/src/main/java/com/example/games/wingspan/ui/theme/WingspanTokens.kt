package com.example.games.wingspan.ui.theme

import com.example.core.theme.WingspanArtPalette

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.PlayfairDisplayFontFamily
import com.example.core.theme.PlusJakartaSansFontFamily
import com.example.games.wingspan.model.BirdColor
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.NestType
import com.example.games.wingspan.model.PowerTrigger

/**
 * Wingspan "Dawn Field Guide" design tokens: misty dawn greenery, aged parchment,
 * burnished gold and speckled egg-blue. Adapts cleanly to GuildHall's light & dark themes.
 */
object WingspanTokens {
    val isDark: Boolean
        @Composable get() = LocalIsDarkTheme.current

    // Core palette
    val DawnCream = WingspanArtPalette.C_FFF7F0DF
    val Parchment = WingspanArtPalette.C_FFEFE3C8
    val ParchmentDeep = WingspanArtPalette.C_FFE2D2B2
    val ParchmentCard = WingspanArtPalette.C_FFFBF6EA
    val Ink = WingspanArtPalette.C_FF2A2119
    val InkSoft = WingspanArtPalette.C_FF5C4B3A
    val InkFaint = WingspanArtPalette.C_FF8D7B64

    val ForestDeep = WingspanArtPalette.C_FF12332B
    val Forest = WingspanArtPalette.C_FF245B47
    val ForestLight = WingspanArtPalette.C_FF3F8267
    val Moss = WingspanArtPalette.C_FF6E8B55
    val TealDeep = WingspanArtPalette.C_FF13474E
    val Teal = WingspanArtPalette.C_FF28787E
    val TealLight = WingspanArtPalette.C_FF69B6B2
    val Gold = WingspanArtPalette.C_FFC3953B
    val GoldBright = WingspanArtPalette.C_FFEAC56A
    val GoldPale = WingspanArtPalette.C_FFF6E6BA
    val Berry = WingspanArtPalette.C_FF9C4A63
    val Rust = WingspanArtPalette.C_FFB4562E
    val BlueEgg = WingspanArtPalette.C_FF86BEC3

    val Night = WingspanArtPalette.C_FF0E1B18
    val NightSurface = WingspanArtPalette.C_FF172A25
    val NightElevated = WingspanArtPalette.C_FF213A33
    val NightBorder = WingspanArtPalette.C_FF49645A
    val NightText = WingspanArtPalette.C_FFF3EADB
    val NightMuted = WingspanArtPalette.C_FFC2B7A4

    val LightBackdropTop = WingspanArtPalette.C_FFF4ECD9
    val LightBackdropBottom = WingspanArtPalette.C_FFE4D8BE

    // Dynamic light / dark accessors
    val uiBackground: Color
        @Composable get() = if (LocalIsDarkTheme.current) Night else DawnCream
    val uiSurface: Color
        @Composable get() = if (LocalIsDarkTheme.current) NightSurface else ParchmentCard
    val uiSurfaceAlt: Color
        @Composable get() = if (LocalIsDarkTheme.current) NightElevated else Parchment
    val uiTextPrimary: Color
        @Composable get() = if (LocalIsDarkTheme.current) NightText else Ink
    val uiTextMuted: Color
        @Composable get() = if (LocalIsDarkTheme.current) NightMuted else InkSoft
    val uiBorder: Color
        @Composable get() = if (LocalIsDarkTheme.current) NightBorder else Gold.copy(alpha = 0.55f)
    val uiGoldBorder: Color
        @Composable get() = if (LocalIsDarkTheme.current) GoldBright.copy(alpha = 0.72f) else Gold.copy(alpha = 0.78f)
    val uiScrim: Color
        @Composable get() = if (LocalIsDarkTheme.current) WingspanArtPalette.C_CC08110F else WingspanArtPalette.C_88261C12

    fun displayFont() = PlayfairDisplayFontFamily
    fun bodyFont() = PlusJakartaSansFontFamily

    fun habitatColor(habitat: Habitat): Color = when (habitat) {
        Habitat.FOREST -> Forest
        Habitat.GRASSLAND -> WingspanArtPalette.C_FFA97C2B
        Habitat.WETLAND -> Teal
    }

    fun habitatLight(habitat: Habitat): Color = when (habitat) {
        Habitat.FOREST -> ForestLight
        Habitat.GRASSLAND -> GoldBright
        Habitat.WETLAND -> TealLight
    }

    /** Gradient endpoints for the three primary habitat action buttons (high-contrast cream labels). */
    fun habitatActionStart(habitat: Habitat): Color = when (habitat) {
        Habitat.FOREST -> Forest
        Habitat.GRASSLAND -> WingspanArtPalette.C_FF8C631C
        Habitat.WETLAND -> Teal
    }

    fun habitatActionEnd(habitat: Habitat): Color = when (habitat) {
        Habitat.FOREST -> ForestDeep
        Habitat.GRASSLAND -> WingspanArtPalette.C_FF5E3F0C
        Habitat.WETLAND -> TealDeep
    }

    fun foodColor(type: FoodType): Color = when (type) {
        FoodType.INVERTEBRATE -> WingspanArtPalette.C_FFC77F52
        FoodType.SEED -> WingspanArtPalette.C_FFC2A24A
        FoodType.FISH -> WingspanArtPalette.C_FF4C89A8
        FoodType.FRUIT -> WingspanArtPalette.C_FFA44A5E
        FoodType.RODENT -> WingspanArtPalette.C_FF8A6A50
        FoodType.NECTAR -> WingspanArtPalette.C_FFD9A441
    }

    fun foodLight(type: FoodType): Color = when (type) {
        FoodType.INVERTEBRATE -> WingspanArtPalette.C_FFEBC09D
        FoodType.SEED -> WingspanArtPalette.C_FFEEDBA0
        FoodType.FISH -> WingspanArtPalette.C_FFA8D3E6
        FoodType.FRUIT -> WingspanArtPalette.C_FFE5B1BE
        FoodType.RODENT -> WingspanArtPalette.C_FFD8BCA3
        FoodType.NECTAR -> WingspanArtPalette.C_FFF6DF9C
    }

    /** High-contrast positive status text for pills, banners and toast bars. */
    @Composable
    fun positiveText(): Color = if (LocalIsDarkTheme.current) WingspanArtPalette.C_FF8FE3B7 else Forest

    /** High-contrast error / warning text on dark and light surfaces. */
    @Composable
    fun dangerText(): Color = if (LocalIsDarkTheme.current) WingspanArtPalette.C_FFFF8A75 else WingspanArtPalette.C_FFB04A3E

    /** Teal accent readable on both themes (bot thinking, auto-play badges). */
    @Composable
    fun tealText(): Color = if (LocalIsDarkTheme.current) TealLight else Teal

    /** Habitat row label/strength accent that stays legible on the player mat in both themes. */
    @Composable
    fun habitatTextColor(habitat: Habitat): Color =
        if (LocalIsDarkTheme.current) habitatLight(habitat) else habitatColor(habitat)

    /** Power text accent tuned for bird cards in light & dark themes. */
    @Composable
    fun powerAccent(trigger: PowerTrigger): Color = if (LocalIsDarkTheme.current) {
        when (trigger) {
            PowerTrigger.WHEN_PLAYED -> WingspanArtPalette.C_FFE4D8C2
            PowerTrigger.ACTIVATED -> WingspanArtPalette.C_FFF0B37A
            PowerTrigger.ROUND_END -> TealLight
            PowerTrigger.GAME_END -> GoldBright
        }
    } else {
        when (trigger) {
            PowerTrigger.WHEN_PLAYED -> WingspanArtPalette.C_FF7C6A52
            PowerTrigger.ACTIVATED -> WingspanArtPalette.C_FFA85A32
            PowerTrigger.ROUND_END -> WingspanArtPalette.C_FF1F7379
            PowerTrigger.GAME_END -> WingspanArtPalette.C_FFB08A2E
        }
    }

    fun birdColor(color: BirdColor): Color = when (color) {
        BirdColor.BROWN -> WingspanArtPalette.C_FF8A5A36
        BirdColor.BLUE -> WingspanArtPalette.C_FF3D6F9E
        BirdColor.GREEN -> WingspanArtPalette.C_FF3F7D56
        BirdColor.RED -> WingspanArtPalette.C_FFA84A3E
        BirdColor.YELLOW -> WingspanArtPalette.C_FFC99A2E
        BirdColor.PURPLE -> WingspanArtPalette.C_FF7A5A94
        BirdColor.WHITE -> WingspanArtPalette.C_FFDDD3BF
        BirdColor.BLACK -> WingspanArtPalette.C_FF36322E
    }

    fun nestColor(nest: NestType): Color = when (nest) {
        NestType.BOWL -> WingspanArtPalette.C_FF8A6A50
        NestType.CAVITY -> WingspanArtPalette.C_FF5F5648
        NestType.GROUND -> WingspanArtPalette.C_FF96774D
        NestType.PLATFORM -> WingspanArtPalette.C_FF6D7C5A
        NestType.STAR -> WingspanArtPalette.C_FFC3953B
    }

    @Composable
    fun cardBackground(): Color = if (LocalIsDarkTheme.current) WingspanArtPalette.C_FF20332D else ParchmentCard
    @Composable
    fun cardInk(): Color = if (LocalIsDarkTheme.current) NightText else Ink
    @Composable
    fun cardInkMuted(): Color = if (LocalIsDarkTheme.current) NightMuted else InkSoft
    @Composable
    fun panelBackground(): Color = if (LocalIsDarkTheme.current) NightSurface.copy(alpha = 0.94f) else ParchmentCard.copy(alpha = 0.96f)
    @Composable
    fun panelBorder(): Color = if (LocalIsDarkTheme.current) GoldBright.copy(alpha = 0.45f) else Gold.copy(alpha = 0.55f)
    @Composable
    fun accentGold(): Color = if (LocalIsDarkTheme.current) GoldBright else WingspanArtPalette.C_FF8A5A1B
    @Composable
    fun surfaceInk(): Color = MaterialTheme.colorScheme.onSurface
}
