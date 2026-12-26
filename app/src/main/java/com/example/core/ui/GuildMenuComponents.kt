package com.example.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.HubPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk

/**
 * Shared GuildHall Menu UI/UX Kit — enforced across all games (Chinatown, Risk, Terraforming Mars,
 * and Dead of Winter) per CONTRIBUTING.md's Menu & HUD UI/UX Standard.
 *
 * Guarantees identical gilded header chrome, uncluttered lobby layout with Match Settings sheet,
 * standardized sticky launch bar, and unified in-game Match Menu sheet with zero option loss.
 */

@Composable
fun GuildLobbyHeader(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector,
    backTestTag: String,
    onBack: () -> Unit,
    badgeText: String? = null,
    onOpenSettings: (() -> Unit)? = null,
    settingsTestTag: String = "guild_lobby_settings_btn",
    onOpenRules: (() -> Unit)? = null,
    rulesTestTag: String = "guild_lobby_rules_btn",
    modifier: Modifier = Modifier,
) {
    val appStrings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val headerShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, headerShape)
            .clip(headerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MahoganyInk,
                        HubPalette.Crimson_FF7A1715,
                        MahoganyInk,
                    ),
                ),
            )
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        BurnishedGold.copy(alpha = 0.45f),
                        BurnishedGoldBright.copy(alpha = 0.85f),
                    ),
                ),
                shape = headerShape,
            ),
    ) {
        GildedCornerOrnamentCanvas(
            modifier = Modifier
                .matchParentSize()
                .statusBarsPadding(),
            color = BurnishedGoldBright.copy(alpha = 0.55f),
            inset = 10.dp,
            armLength = 12.dp,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MahoganyInk.copy(alpha = 0.88f),
                border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                modifier = Modifier.size(48.dp),
            ) {
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(backTestTag),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = appStrings.backLabel,
                        tint = IvoryCardSurface,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BurnishedGoldBright.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = BurnishedGoldBright,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BurnishedGoldBright.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onOpenSettings != null) {
                Surface(
                    shape = CircleShape,
                    color = MahoganyInk.copy(alpha = 0.88f),
                    border = BorderStroke(1.1.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onOpenSettings()
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(settingsTestTag),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = if (appStrings.isPersian) "تنظیمات مسابقه" else "Match Settings",
                            tint = BurnishedGoldBright,
                        )
                    }
                }
            }

            if (onOpenRules != null) {
                Surface(
                    shape = CircleShape,
                    color = MahoganyInk.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onOpenRules()
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(rulesTestTag),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = appStrings.rulesButton,
                            tint = IvoryCardSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GuildLobbyBottomBar(
    leftSummary: String,
    rightSummary: String,
    ctaLabel: String,
    ctaIcon: ImageVector,
    ctaEnabled: Boolean = true,
    ctaTestTag: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (isDark) MahoganyInk.copy(alpha = 0.96f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        shadowElevation = 14.dp,
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = leftSummary,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = rightSummary,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            BeveledLacquerCtaButton(
                onClick = {
                    haptics.cardTap()
                    onCtaClick()
                },
                enabled = ctaEnabled,
                cornerRadius = 16.dp,
                contentPaddingVertical = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .heightIn(min = 54.dp)
                    .testTag(ctaTestTag),
            ) {
                Icon(
                    imageVector = ctaIcon,
                    contentDescription = null,
                    tint = IvoryCardSurface,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = localizedLetterSpacing(0.4.sp),
                    ),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Canonical GuildHall Lobby Scaffold used across all 4 games' Pass-and-Play & Nearby lobbies.
 * Keeps header chrome, tabletop background, centered max-width (620dp), and sticky bottom CTA identical.
 */
@Composable
fun GuildLobbyScaffold(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector,
    backTestTag: String,
    onBack: () -> Unit,
    badgeText: String? = null,
    onOpenSettings: (() -> Unit)? = null,
    settingsTestTag: String = "guild_lobby_settings_btn",
    onOpenRules: (() -> Unit)? = null,
    rulesTestTag: String = "guild_lobby_rules_btn",
    rootTestTag: String = "guild_lobby_screen",
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = bottomBar,
    ) { innerPadding ->
        TabletopAtmosphereBackground(
            modifier = Modifier
                .fillMaxSize()
                .testTag(rootTestTag),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GuildLobbyHeader(
                    title = title,
                    subtitle = subtitle,
                    leadingIcon = leadingIcon,
                    backTestTag = backTestTag,
                    onBack = onBack,
                    badgeText = badgeText,
                    onOpenSettings = onOpenSettings,
                    settingsTestTag = settingsTestTag,
                    onOpenRules = onOpenRules,
                    rulesTestTag = rulesTestTag,
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    content = content,
                )
            }
        }
    }
}

/**
 * Uncluttered Match Configuration Summary Card rendered on the main lobby screen.
 * Summarizes the active rules as compact gilded pills and opens [GuildMatchSettingsSheet] on tap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuildLobbySettingsSummaryCard(
    title: String,
    summaryPills: List<String>,
    customizeLabel: String,
    onClick: () -> Unit,
    summaryTestTag: String = "guild_lobby_settings_summary",
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    PressableTabletopCard(
        onClick = {
            haptics.cardTap()
            onClick()
        },
        shape = RoundedCornerShape(18.dp),
        borderWidth = 1.2.dp,
        elevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(summaryTestTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(BurnishedGold.copy(alpha = 0.16f))
                        .border(1.dp, BurnishedGold.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = title,
                        tint = BurnishedGold,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BurnishedGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, BurnishedGold),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = customizeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            if (summaryPills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    summaryPills.filter { it.isNotBlank() }.forEach { pill ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                            border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.42f)),
                        ) {
                            Text(
                                text = pill,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared GuildHall Match Settings Modal Bottom Sheet.
 * Holds all game-specific setup rules, expansions, variants, AI difficulty, voice policy,
 * and preparation toggles without crowding the main lobby screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuildMatchSettingsSheet(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    sheetTestTag: String = "guild_match_settings_sheet",
    content: @Composable ColumnScope.() -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        modifier = Modifier.testTag(sheetTestTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .guildNavBarSafePadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(BurnishedGold.copy(alpha = 0.16f))
                        .border(1.2.dp, BurnishedGold, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("guild_match_settings_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (appStrings.isPersian) "بستن" else "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            BrassOrnamentDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )

            BeveledLacquerCtaButton(
                onClick = {
                    haptics.milestoneConfirm()
                    onDismiss()
                },
                cornerRadius = 14.dp,
                contentPaddingVertical = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("guild_match_settings_done_btn"),
            ) {
                Text(
                    text = if (appStrings.isPersian) "تأیید و بازگشت به لابی" else "Done",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
fun GuildMenuSectionHeader(
    title: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BurnishedGold,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = localizedLetterSpacing(0.6.sp),
            ),
            color = BurnishedGold,
        )
    }
}

/**
 * Standardized Chinatown-style vertical brass hairline separating telemetry pills from utility tools.
 */
@Composable
fun GuildTopHudDivider(
    modifier: Modifier = Modifier,
    color: Color = BurnishedGold.copy(alpha = 0.35f),
    height: Dp = 22.dp,
) {
    Box(
        modifier = modifier
            .width(1.dp)
            .height(height)
            .background(color),
    )
}

/**
 * Standardized Chinatown-style framed rounded-square Top HUD utility icon button.
 * Provides consistent 34dp tactile framing, haptic feedback, and an optional non-clipping
 * inset counter pill badge across all board and card games.
 */
@Composable
fun GuildTopHudIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    iconSize: Dp = 16.dp,
    iconTint: Color = BurnishedGoldBright,
    containerColor: Color = ChinatownPalette.Mahogany_FF2A1D19,
    borderColor: Color = BurnishedGold.copy(alpha = 0.55f),
    badgeText: String? = null,
    badgeColor: Color = LacquerRed,
    badgeTextColor: Color = IvoryCardSurface,
    badgeBorderColor: Color = MahoganyInk,
    badgeTestTag: String? = null,
    testTag: String? = null,
) {
    val haptics = rememberBoardHaptics()
    val hasBadge = !badgeText.isNullOrBlank()
    val interactiveModifier = modifier
        .minimumInteractiveComponentSize()
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .let { m -> if (testTag != null) m.testTag(testTag) else m }
        .clip(RoundedCornerShape(12.dp))
        .clickable(
            role = Role.Button,
            onClickLabel = contentDescription,
        ) {
            haptics.cardTap()
            onClick()
        }

    Box(
        modifier = interactiveModifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(if (hasBadge) size + 2.dp else size),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = containerColor,
                border = BorderStroke(0.9.dp, borderColor),
                modifier = Modifier.size(size),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = iconTint,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
            if (hasBadge) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor,
                    border = BorderStroke(1.dp, badgeBorderColor),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .height(15.dp)
                        .widthIn(min = 15.dp)
                        .let { m -> if (badgeTestTag != null) m.testTag(badgeTestTag) else m },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 3.5.dp),
                    ) {
                        Text(
                            text = badgeText.orEmpty(),
                            style = TextStyle(
                                fontSize = 8.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Black,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = badgeTextColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Standardized In-Game Top Bar Match Menu button across all GuildHall games, matching
 * Chinatown's framed 34dp rounded-square lacquer style with a non-clipping pill badge.
 */
@Composable
fun GuildTopHudMenuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    badgeCount: Int = 0,
    tint: Color = BurnishedGoldBright,
    containerColor: Color = ChinatownPalette.Mahogany_FF2A1D19,
    borderColor: Color = BurnishedGold.copy(alpha = 0.55f),
    badgeBorderColor: Color = MahoganyInk,
    testTag: String = "guild_match_menu_btn",
) {
    val appStrings = LocalAppStrings.current
    GuildTopHudIconButton(
        icon = Icons.Default.Menu,
        contentDescription = if (appStrings.isPersian) "منوی بازی" else "Match Menu",
        onClick = onClick,
        modifier = modifier,
        size = size,
        iconSize = 17.dp,
        iconTint = tint,
        containerColor = containerColor,
        borderColor = borderColor,
        badgeText = if (badgeCount > 0) appStrings.digits(badgeCount.coerceAtMost(99)) else null,
        badgeColor = LacquerRed,
        badgeTextColor = IvoryCardSurface,
        badgeBorderColor = badgeBorderColor,
        testTag = testTag,
    )
}

/**
 * Action descriptor rendered as a clean gilded row inside [GuildInGameMenuSheet].
 */
data class GuildMenuActionItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val badgeText: String? = null,
    val accent: Color = BurnishedGold,
    val isToggle: Boolean = false,
    val checked: Boolean = false,
    val testTag: String = "guild_menu_action_$id",
    val onClick: () -> Unit,
)

/**
 * Unified GuildHall In-Game Match Menu Sheet used by Chinatown, Risk, Terraforming Mars, and Dead of Winter.
 * Houses Sound & Haptics, Rules/Archive, optional Room Chat, all game-specific tools, and Leave Table
 * in one consistent, uncluttered layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuildInGameMenuSheet(
    gameTitle: String,
    statusLabel: String,
    modeLabel: String,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onOpenRules: () -> Unit,
    onLeaveTable: () -> Unit,
    onDismiss: () -> Unit,
    showRoomChat: Boolean = false,
    unreadChatCount: Int = 0,
    onOpenRoomChat: (() -> Unit)? = null,
    gameActions: List<GuildMenuActionItem> = emptyList(),
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val appStrings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        modifier = Modifier.testTag("guild_in_game_menu_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .guildNavBarSafePadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Unified Match Status Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = gameTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BurnishedGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ImperialJade.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ImperialJade.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ImperialJade,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("guild_menu_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (appStrings.isPersian) "بستن" else "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            BrassOrnamentDivider()

            // 2. Standard Table Controls (Identical across all 4 games)
            GuildMenuSectionHeader(
                title = if (appStrings.isPersian) "کنترل‌های میز" else "TABLE CONTROLS",
            )

            GuildMenuRowCard(
                title = if (soundEnabled) appStrings.soundOnLabel else appStrings.soundOffLabel,
                subtitle = if (appStrings.isPersian) "صدا و لرزش لمسی صفحه" else "Tabletop audio & tactile haptics",
                icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                accent = if (soundEnabled) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                isToggle = true,
                checked = soundEnabled,
                testTag = "guild_menu_sound_btn",
                onClick = {
                    haptics.cardTap()
                    onToggleSound()
                },
            )

            GuildMenuRowCard(
                title = appStrings.rulesButton,
                subtitle = if (appStrings.isPersian) "راهنمای قوانین و مرجع سریع بازی" else "Official rules reference & quick guide",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                accent = BurnishedGold,
                testTag = "guild_menu_rules_btn",
                onClick = {
                    haptics.cardTap()
                    onDismiss()
                    onOpenRules()
                },
            )

            if (showRoomChat && onOpenRoomChat != null) {
                GuildMenuRowCard(
                    title = appStrings.roomChatButtonLabel,
                    subtitle = if (unreadChatCount > 0) {
                        if (appStrings.isPersian) "${appStrings.digits(unreadChatCount)} پیام خوانده‌نشده" else "$unreadChatCount unread messages"
                    } else {
                        if (appStrings.isPersian) "گفتگو با بازیکنان اتاق آنلاین" else "Chat with players in this online room"
                    },
                    icon = Icons.AutoMirrored.Filled.Chat,
                    accent = if (unreadChatCount > 0) LacquerRed else BurnishedGold,
                    badgeText = if (unreadChatCount > 0) appStrings.digits(unreadChatCount) else null,
                    testTag = "guild_menu_chat_btn",
                    onClick = {
                        haptics.cardTap()
                        onDismiss()
                        onOpenRoomChat()
                    },
                )
            }

            // 3. Game-Specific Tools (Zero options removed)
            if (gameActions.isNotEmpty() || extraContent != null) {
                BrassOrnamentDivider()
                GuildMenuSectionHeader(
                    title = if (appStrings.isPersian) "ابزارهای بازی" else "GAME TOOLS",
                )
                gameActions.forEach { action ->
                    GuildMenuRowCard(
                        title = action.title,
                        subtitle = action.subtitle,
                        icon = action.icon,
                        accent = action.accent,
                        badgeText = action.badgeText,
                        isToggle = action.isToggle,
                        checked = action.checked,
                        testTag = action.testTag,
                        onClick = {
                            haptics.cardTap()
                            if (!action.isToggle) {
                                onDismiss()
                            }
                            action.onClick()
                        },
                    )
                }
                extraContent?.invoke(this)
            }

            BrassOrnamentDivider()

            // 4. Canonical Leave / Exit Table Action
            OutlinedButton(
                onClick = {
                    haptics.cardTap()
                    onDismiss()
                    onLeaveTable()
                },
                border = BorderStroke(1.3.dp, LacquerRed.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("guild_menu_leave_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = LacquerRed,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = appStrings.leaveButton,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = LacquerRed,
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun GuildMenuRowCard(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    accent: Color,
    badgeText: String? = null,
    isToggle: Boolean = false,
    checked: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            if (isToggle) {
                Switch(
                    checked = checked,
                    onCheckedChange = { onClick() },
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
