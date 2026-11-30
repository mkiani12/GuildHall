package com.example.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.achievements.AchievementCatalog
import com.example.core.achievements.AchievementTrophyCaseDialog
import com.example.core.achievements.LocalAchievementState
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.registry.GameCatalog
import com.example.core.registry.GameDescriptor
import com.example.core.registry.GuildPlayMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.MahoganyInk
import com.example.games.chinatown.ui.components.RulesReferenceBottomSheet
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskRulesAndContinentsDialog

/**
 * Standardized per-game launcher screen in GuildHall.
 * Every game in [GameCatalog] renders its banner, game icon, category emblem, global profile badge,
 * optional Rules/Tutorial aids, and the 3 universal play modes (Nearby Local, Pass-and-Play, Live Online).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameLauncherScreen(
    game: GameDescriptor,
    displayName: String,
    avatarId: Int,
    achievementState: LocalAchievementState,
    onSaveProfile: (name: String, avatarId: Int) -> Unit,
    onSelectPlayMode: (GuildPlayMode) -> Unit,
    onOpenTutorial: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var showRulesSheet by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTrophyDialog by remember { mutableStateOf(false) }

    val gameBadges = remember(game.gameId) { AchievementCatalog.byGame(game.gameId) }
    val unlockedForGame = gameBadges.count { achievementState.isUnlocked(it.id) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_launcher_${game.gameId}"),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Poster Banner — vertical Column over matchParentSize art guarantees zero overlap
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 236.dp),
                ) {
                    Image(
                        painter = painterResource(game.bannerRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xA61D1412),
                                        Color(0x661D1412),
                                        Color(0xF21D1412),
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Top Navigation Row (status-bar safe!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MahoganyInk.copy(alpha = 0.84f),
                                border = BorderStroke(1.dp, BurnishedGold),
                                modifier = Modifier.size(48.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onBack()
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("game_launcher_back_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = strings.backLabel,
                                        tint = IvoryCardSurface,
                                    )
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            // Category Pill with Category Icon
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MahoganyInk.copy(alpha = 0.86f),
                                border = BorderStroke(1.dp, BurnishedGold),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Image(
                                        painter = painterResource(game.category.iconRes),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                    Text(
                                        text = game.category.title(strings.isPersian),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = BurnishedGoldBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(26.dp))

                        // Bottom Poster Title + Square Game Icon
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(2.dp, BurnishedGoldBright, RoundedCornerShape(16.dp)),
                            ) {
                                Image(
                                    painter = painterResource(game.iconRes),
                                    contentDescription = game.title(strings.isPersian),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = game.badge(strings.isPersian),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = game.title(strings.isPersian),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = IvoryCardSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = game.subtitle(strings.isPersian),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryCardSurface.copy(alpha = 0.88f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Player Profile, Game Specs & Quick Tools Strip (stacked cleanly so zero text ever clips)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Full-width Global Profile & Match Specs Card
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            showProfileDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = avatarId,
                                ringColor = MaterialTheme.colorScheme.primary,
                                size = 38.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = displayName.ifBlank { "Guild Player" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = String.format(
                                                strings.playersRangeFormat,
                                                strings.digits(game.minPlayers),
                                                strings.digits(game.maxPlayers),
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = BurnishedGold,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = String.format(
                                                strings.durationMinutesFormat,
                                                strings.digits(game.estimatedMinutes),
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Equal-width Rules & Trophies Action Row (minimum 48.dp touch target)
                    if (game.hasRulesAid || gameBadges.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (game.hasRulesAid) {
                                SmallToolChip(
                                    icon = Icons.AutoMirrored.Filled.MenuBook,
                                    label = strings.rulesButton,
                                    onClick = {
                                        haptics.cardTap()
                                        showRulesSheet = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("launcher_rules_btn"),
                                )
                            }

                            if (gameBadges.isNotEmpty()) {
                                SmallToolChip(
                                    icon = Icons.Default.EmojiEvents,
                                    label = "${strings.achievementsButtonLabel} · ${strings.digits(unlockedForGame)}/${strings.digits(gameBadges.size)}",
                                    onClick = {
                                        haptics.cardTap()
                                        showTrophyDialog = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("launcher_trophies_btn"),
                                )
                            }
                        }
                    }
                }

                // Standardized 3 Play Modes Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.choosePlayModeHeader,
                        style = MaterialTheme.typography.labelLarge.copy(
                            letterSpacing = if (strings.isPersian) 0.sp else 1.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )

                    game.supportedModes.forEach { mode ->
                        when (mode) {
                            GuildPlayMode.NEARBY_LOCAL -> PlayModeCard(
                                badge = strings.modeNearbyBadge,
                                title = strings.modeNearbyTitle,
                                subtitle = strings.modeNearbySubtitle,
                                icon = Icons.Default.BluetoothConnected,
                                accent = MaterialTheme.colorScheme.secondary,
                                isPersian = strings.isPersian,
                                onClick = {
                                    haptics.cardTap()
                                    onSelectPlayMode(GuildPlayMode.NEARBY_LOCAL)
                                },
                                modifier = Modifier.testTag("mode_nearby_card"),
                            )
                            GuildPlayMode.PASS_AND_PLAY -> PlayModeCard(
                                badge = strings.modePassBadge,
                                title = strings.modePassTitle,
                                subtitle = strings.modePassSubtitle,
                                icon = Icons.Default.Smartphone,
                                accent = MaterialTheme.colorScheme.tertiary,
                                isPersian = strings.isPersian,
                                onClick = {
                                    haptics.cardTap()
                                    onSelectPlayMode(GuildPlayMode.PASS_AND_PLAY)
                                },
                                modifier = Modifier.testTag("mode_pass_and_play_card"),
                            )
                            GuildPlayMode.ONLINE -> PlayModeCard(
                                badge = strings.modeOnlineBadge,
                                title = strings.modeOnlineTitle,
                                subtitle = strings.modeOnlineSubtitle,
                                icon = Icons.Default.Public,
                                accent = MaterialTheme.colorScheme.primary,
                                isPersian = strings.isPersian,
                                onClick = {
                                    haptics.cardTap()
                                    onSelectPlayMode(GuildPlayMode.ONLINE)
                                },
                                modifier = Modifier.testTag("mode_online_card"),
                            )
                        }
                    }
                }

                // Interactive Tutorial Card (when provided by the game)
                if (game.hasInteractiveTutorial) {
                    Card(
                        onClick = {
                            haptics.cardTap()
                            onOpenTutorial()
                        },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.3.dp, BurnishedGold),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("launcher_tutorial_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.size(46.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = strings.tutorialCardBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = strings.tutorialCardTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = strings.tutorialCardSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showRulesSheet) {
        when (game.gameId) {
            GameCatalog.CHINATOWN_ID -> RulesReferenceBottomSheet(onDismiss = { showRulesSheet = false })
            GameCatalog.RISK_ID -> RiskRulesAndContinentsDialog(
                strings = remember(strings.isPersian) { RiskStringBundle(strings.isPersian) },
                onDismiss = { showRulesSheet = false },
            )
        }
    }

    if (showProfileDialog) {
        ProfileAvatarPickerDialog(
            currentName = displayName,
            currentAvatarId = avatarId,
            onSave = { newName, newAvatar ->
                onSaveProfile(newName, newAvatar)
                showProfileDialog = false
            },
            onDismiss = { showProfileDialog = false },
        )
    }

    if (showTrophyDialog) {
        AchievementTrophyCaseDialog(
            state = achievementState,
            initialGameId = game.gameId,
            onDismiss = { showTrophyDialog = false },
        )
    }
}

@Composable
private fun SmallToolChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlayModeCard(
    badge: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isPersian: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (isPersian) 0.sp else 0.7.sp,
                    ),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
            )
        }
    }
}
