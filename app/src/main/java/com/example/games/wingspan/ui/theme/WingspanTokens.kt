package com.example.games.wingspan.ui.theme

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

/**
 * Wingspan "Dawn Field Guide" design tokens: misty dawn greenery, aged parchment,
 * burnished gold and speckled egg-blue. Adapts cleanly to GuildHall's light & dark themes.
 */
object WingspanTokens {
    // Core palette
    val DawnCream = Color(0xFFF7F0DF)
    val Parchment = Color(0xFFEFE3C8)
    val ParchmentDeep = Color(0xFFE2D2B2)
    val ParchmentCard = Color(0xFFFBF6EA)
    val Ink = Color(0xFF2A2119)
    val InkSoft = Color(0xFF5C4B3A)
    val InkFaint = Color(0xFF8D7B64)

    val ForestDeep = Color(0xFF12332B)
    val Forest = Color(0xFF245B47)
    val ForestLight = Color(0xFF3F8267)
    val Moss = Color(0xFF6E8B55)
    val TealDeep = Color(0xFF13474E)
    val Teal = Color(0xFF28787E)
    val TealLight = Color(0xFF69B6B2)
    val Gold = Color(0xFFC3953B)
    val GoldBright = Color(0xFFEAC56A)
    val GoldPale = Color(0xFFF6E6BA)
    val Berry = Color(0xFF9C4A63)
    val Rust = Color(0xFFB4562E)
    val BlueEgg = Color(0xFF86BEC3)

    val Night = Color(0xFF0E1B18)
    val NightSurface = Color(0xFF172A25)
    val NightElevated = Color(0xFF213A33)
    val NightBorder = Color(0xFF49645A)
    val NightText = Color(0xFFF3EADB)
    val NightMuted = Color(0xFFC2B7A4)

    val LightBackdropTop = Color(0xFFF4ECD9)
    val LightBackdropBottom = Color(0xFFE4D8BE)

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
        @Composable get() = if (LocalIsDarkTheme.current) Color(0xCC08110F) else Color(0x88261C12)

    fun displayFont() = PlayfairDisplayFontFamily
    fun bodyFont() = PlusJakartaSansFontFamily

    fun habitatColor(habitat: Habitat): Color = when (habitat) {
        Habitat.FOREST -> Forest
        Habitat.GRASSLAND -> Color(0xFFA97C2B)
        Habitat.WETLAND -> Teal
    }

    fun habitatLight(habitat: Habitat): Color = when (habitat) {
        Habitat.FOREST -> ForestLight
        Habitat.GRASSLAND -> GoldBright
        Habitat.WETLAND -> TealLight
    }

    fun foodColor(type: FoodType): Color = when (type) {
        FoodType.INVERTEBRATE -> Color(0xFFC77F52)
        FoodType.SEED -> Color(0xFFC2A24A)
        FoodType.FISH -> Color(0xFF4C89A8)
        FoodType.FRUIT -> Color(0xFFA44A5E)
        FoodType.RODENT -> Color(0xFF8A6A50)
        FoodType.NECTAR -> Color(0xFFD9A441)
    }

    fun foodLight(type: FoodType): Color = when (type) {
        FoodType.INVERTEBRATE -> Color(0xFFEBC09D)
        FoodType.SEED -> Color(0xFFEEDBA0)
        FoodType.FISH -> Color(0xFFA8D3E6)
        FoodType.FRUIT -> Color(0xFFE5B1BE)
        FoodType.RODENT -> Color(0xFFD8BCA3)
        FoodType.NECTAR -> Color(0xFFF6DF9C)
    }

    fun birdColor(color: BirdColor): Color = when (color) {
        BirdColor.BROWN -> Color(0xFF8A5A36)
        BirdColor.BLUE -> Color(0xFF3D6F9E)
        BirdColor.GREEN -> Color(0xFF3F7D56)
        BirdColor.RED -> Color(0xFFA84A3E)
        BirdColor.YELLOW -> Color(0xFFC99A2E)
        BirdColor.PURPLE -> Color(0xFF7A5A94)
        BirdColor.WHITE -> Color(0xFFDDD3BF)
        BirdColor.BLACK -> Color(0xFF36322E)
    }

    fun nestColor(nest: NestType): Color = when (nest) {
        NestType.BOWL -> Color(0xFF8A6A50)
        NestType.CAVITY -> Color(0xFF5F5648)
        NestType.GROUND -> Color(0xFF96774D)
        NestType.PLATFORM -> Color(0xFF6D7C5A)
        NestType.STAR -> Color(0xFFC3953B)
    }

    @Composable
    fun cardBackground(): Color = if (LocalIsDarkTheme.current) Color(0xFF20332D) else ParchmentCard
    @Composable
    fun cardInk(): Color = if (LocalIsDarkTheme.current) NightText else Ink
    @Composable
    fun cardInkMuted(): Color = if (LocalIsDarkTheme.current) NightMuted else InkSoft
    @Composable
    fun panelBackground(): Color = if (LocalIsDarkTheme.current) NightSurface.copy(alpha = 0.94f) else ParchmentCard.copy(alpha = 0.96f)
    @Composable
    fun panelBorder(): Color = if (LocalIsDarkTheme.current) GoldBright.copy(alpha = 0.45f) else Gold.copy(alpha = 0.55f)
    @Composable
    fun accentGold(): Color = if (LocalIsDarkTheme.current) GoldBright else Gold
    @Composable
    fun surfaceInk(): Color = MaterialTheme.colorScheme.onSurface
}
