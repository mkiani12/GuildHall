package com.example.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.PersianStrings

/**
 * Global appearance mode persisted across GuildHall.
 * Supports Auto-detect (matching device system theme), Light, and Dark modes.
 */
enum class AppThemeMode(val storageKey: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
    }

    fun next(): AppThemeMode = when (this) {
        SYSTEM -> DARK
        DARK -> LIGHT
        LIGHT -> SYSTEM
    }

    companion object {
        fun fromKey(raw: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val GuildHallLightColorScheme = lightColorScheme(
    primary = LacquerRed,
    onPrimary = OnLacquerRed,
    primaryContainer = LacquerRedContainer,
    onPrimaryContainer = LacquerRedDark,
    secondary = ImperialJade,
    onSecondary = OnImperialJade,
    secondaryContainer = ImperialJadeContainer,
    onSecondaryContainer = MahoganyInk,
    tertiary = BurnishedGold,
    onTertiary = OnBurnishedGold,
    tertiaryContainer = BurnishedGoldContainer,
    onTertiaryContainer = OnBurnishedGold,
    background = RicePaperBackground,
    onBackground = EspressoText,
    surface = IvoryCardSurface,
    onSurface = EspressoText,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = MutedSepiaText,
    outline = HairlineSepia,
    outlineVariant = ArchivalStone,
)

private val GuildHallDarkColorScheme = darkColorScheme(
    primary = ColorHexRef.LacquerRedBright,
    onPrimary = OnLacquerRed,
    primaryContainer = ColorHexRef.LacquerRedDarkContainer,
    onPrimaryContainer = LacquerRedContainer,
    secondary = ColorHexRef.ImperialJadeBright,
    onSecondary = Color(0xFF062118),
    secondaryContainer = ColorHexRef.ImperialJadeDarkContainer,
    onSecondaryContainer = ImperialJadeContainer,
    tertiary = BurnishedGoldBright,
    onTertiary = OnBurnishedGold,
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = BurnishedGoldContainer,
    background = DarkLacquerBg,
    onBackground = WarmIvoryText,
    surface = DarkLacquerSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = DarkLacquerSurfaceVariant,
    onSurfaceVariant = WarmSepiaSubtext,
    outline = DarkOutlineSepia,
    outlineVariant = Color(0xFF3E302A),
)

private object ColorHexRef {
    val LacquerRedBright = Color(0xFFE04B46)
    val LacquerRedDarkContainer = Color(0xFF5D1717)
    val ImperialJadeBright = Color(0xFF34A681)
    val ImperialJadeDarkContainer = Color(0xFF154737)
}

val GuildHallShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GuildHallTheme(
    isPersian: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GuildHallDarkColorScheme else GuildHallLightColorScheme
    val typography = remember(isPersian) { guildHallTypography(isPersian) }
    val strings = if (isPersian) PersianStrings else EnglishStrings
    val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
        LocalIsDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = GuildHallShapes,
            content = content,
        )
    }
}

@Composable
fun ChinatownTheme(
    isPersian: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) = GuildHallTheme(isPersian = isPersian, darkTheme = darkTheme, content = content)
