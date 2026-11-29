package com.example.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.PersianStrings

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
    primaryContainer = LacquerRedDark,
    onPrimaryContainer = LacquerRedContainer,
    secondary = ImperialJadeLight,
    onSecondary = OnImperialJade,
    secondaryContainer = ImperialJade,
    onSecondaryContainer = ImperialJadeContainer,
    tertiary = BurnishedGoldBright,
    onTertiary = OnBurnishedGold,
    tertiaryContainer = BurnishedGold,
    onTertiaryContainer = BurnishedGoldContainer,
    background = DarkLacquerBg,
    onBackground = WarmIvoryText,
    surface = DarkLacquerSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = DarkLacquerSurfaceVariant,
    onSurfaceVariant = WarmSepiaSubtext,
    outline = HairlineSepia,
    outlineVariant = DarkLacquerSurfaceVariant,
)

private object ColorHexRef {
    val LacquerRedBright = androidx.compose.ui.graphics.Color(0xFFD63B3B)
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
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GuildHallDarkColorScheme else GuildHallLightColorScheme
    val typography = remember(isPersian) { guildHallTypography(isPersian) }
    val strings = if (isPersian) PersianStrings else EnglishStrings
    val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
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
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) = GuildHallTheme(isPersian = isPersian, darkTheme = darkTheme, content = content)
