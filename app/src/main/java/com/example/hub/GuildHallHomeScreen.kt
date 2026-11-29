package com.example.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.example.R
import com.example.core.achievements.AchievementCatalog
import com.example.core.achievements.AchievementTrophyCaseDialog
import com.example.core.achievements.LocalAchievementState
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.missions.DailyMissionsDashboardSection
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.GuildCoinWalletPill
import com.example.core.profile.PixelAvatarCatalog
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.registry.GameCatalog
import com.example.core.registry.GameCategory
import com.example.core.registry.GameDescriptor
import com.example.core.registry.GuildPlayMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.RicePaperBackground
import com.example.games.chinatown.ui.components.LanguageTogglePill

/**
 * Primary GuildHall Home Hub presenting:
 * 1. Gilded GuildHall brand hero with sound toggle & main-menu-only EN/FA switcher.
 * 2. Global Guild Profile & 30-Avatar selector shared across every game.
 * 3. Global quick-access strip for Trophy Hall & Online Lounge.
 * 4. Scrollable category shelves (empty categories are automatically hidden).
 */
@Composable
fun GuildHallHomeScreen(
    displayName: String,
    avatarId: Int,
    appLanguage: AppLanguage,
    soundEnabled: Boolean,
    achievementState: LocalAchievementState,
    dailyMissionsState: DailyMissionsState,
    onToggleSound: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveProfile: (name: String, avatarId: Int) -> Unit,
    onClaimMission: (String) -> Unit,
    onClaimDailyChest: () -> Unit,
    onShuffleMissions: () -> Unit,
    onRefreshMissions: () -> Unit,
    onOpenGame: (String) -> Unit,
    onOpenOnlineLounge: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTrophyHall by remember { mutableStateOf(false) }
    val avatarSpec = remember(avatarId) { PixelAvatarCatalog.specFor(avatarId) }
    val visibleCategories = remember { GameCatalog.nonEmptyCategories() }

    LaunchedEffect(Unit) {
        onRefreshMissions()
    }

    Scaffold(
        containerColor = RicePaperBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("guildhall_home_screen"),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Gilded GuildHall Hero Header (status-bar safe!)
                GuildHallHeroBanner(
                    guildCoins = dailyMissionsState.guildCoins,
                    appLanguage = appLanguage,
                    soundEnabled = soundEnabled,
                    onToggleSound = {
                        haptics.cardTap()
                        onToggleSound()
                    },
                    onSelectLanguage = { lang ->
                        haptics.cardTap()
                        onSelectLanguage(lang)
                    },
                )

                // 2. Global Guild Profile & 30-Avatar Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
                    border = BorderStroke(1.5.dp, BurnishedGold),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable {
                            haptics.cardTap()
                            showProfileDialog = true
                        }
                        .testTag("guildhall_profile_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = avatarId,
                            ringColor = LacquerRed,
                            size = 56.dp,
                            isActive = true,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.globalProfileLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = LacquerRed,
                            )
                            Text(
                                text = displayName.ifBlank { "Guild Player" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MahoganyInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${if (strings.isPersian) avatarSpec.titleFa else avatarSpec.titleEn} · ${strings.tapAvatarToCustomize}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = BurnishedGoldContainer,
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = strings.profileStudioTitle,
                                    tint = MahoganyInk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // 3. Global Quick-Access Row: Trophy Hall + Online Lounge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GuildQuickActionTile(
                        title = strings.globalTrophyHallButton,
                        subtitle = "${strings.digits(achievementState.unlockedCount)}/${strings.digits(AchievementCatalog.all.size)} ${strings.achievementUnlockedLabel}",
                        icon = Icons.Default.EmojiEvents,
                        accent = BurnishedGold,
                        onClick = {
                            haptics.cardTap()
                            showTrophyHall = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guildhall_trophy_hall_btn"),
                    )
                    GuildQuickActionTile(
                        title = strings.globalOnlineLoungeButton,
                        subtitle = strings.modeOnlineBadge,
                        icon = Icons.Default.Public,
                        accent = LacquerRed,
                        onClick = {
                            haptics.cardTap()
                            onOpenOnlineLounge()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guildhall_online_lounge_btn"),
                    )
                }

                // 4. Dedicated Daily Missions Dashboard Section
                DailyMissionsDashboardSection(
                    state = dailyMissionsState,
                    onClaimMission = onClaimMission,
                    onClaimDailyChest = onClaimDailyChest,
                    onShuffleMissions = onShuffleMissions,
                    onOpenGame = { gameId ->
                        haptics.cardTap()
                        onOpenGame(gameId)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                // 5. Scrollable Non-Empty Category Shelves
                visibleCategories.forEach { category ->
                    val games = GameCatalog.gamesInCategory(category)
                    if (games.isNotEmpty()) {
                        CategoryShelfSection(
                            category = category,
                            games = games,
                            onOpenGame = { gameId ->
                                haptics.cardTap()
                                onOpenGame(gameId)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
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

    if (showTrophyHall) {
        AchievementTrophyCaseDialog(
            state = achievementState,
            onDismiss = { showTrophyHall = false },
        )
    }
}

@Composable
private fun GuildHallHeroBanner(
    guildCoins: Int,
    appLanguage: AppLanguage,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1D1412),
                        Color(0xFF331815),
                        Color(0xFF471C17),
                    )
                )
            )
            .statusBarsPadding(),
    ) {
        // Decorative brass filigree lines
        Canvas(modifier = Modifier.matchParentSize()) {
            val goldLine = BurnishedGoldBright.copy(alpha = 0.22f)
            drawLine(
                color = goldLine,
                start = Offset(0f, size.height - 2.dp.toPx()),
                end = Offset(size.width, size.height - 2.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
            )
            drawCircle(
                color = BurnishedGoldBright.copy(alpha = 0.08f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.88f, size.height * 0.25f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Utility Row (Guild Coin Wallet + Sound + Main-Menu-Only Language Toggle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GuildCoinWalletPill(coins = guildCoins)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MahoganyInk.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.75f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("guildhall_sound_toggle"),
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (soundEnabled) strings.soundOnLabel else strings.soundOffLabel,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    LanguageTogglePill(
                        currentLanguage = appLanguage,
                        isCurrentlyPersian = strings.isPersian,
                        onSelectLanguage = onSelectLanguage,
                    )
                }
            }

            // GuildHall Emblem + Editorial Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, BurnishedGoldBright, RoundedCornerShape(18.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_guildhall_icon_1795945317116),
                        contentDescription = strings.guildHallTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.guildHallTitle,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp, lineHeight = 34.sp),
                        color = IvoryCardSurface,
                    )
                    Text(
                        text = strings.guildHallHeroSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryCardSurface.copy(alpha = 0.84f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuildQuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (accent == BurnishedGold) LacquerRed else accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MahoganyInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CategoryShelfSection(
    category: GameCategory,
    games: List<GameDescriptor>,
    onOpenGame: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val accent = Color(category.accentHex)
    val countLabel = if (games.size == 1) {
        String.format(strings.gameCountSingularFormat, strings.digits(games.size))
    } else {
        String.format(strings.gameCountPluralFormat, strings.digits(games.size))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_section_${category.id}"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Category Header with Epic Emblem Icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.8.dp, BurnishedGold, RoundedCornerShape(14.dp)),
            ) {
                Image(
                    painter = painterResource(category.iconRes),
                    contentDescription = category.title(strings.isPersian),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title(strings.isPersian),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MahoganyInk,
                )
                Text(
                    text = category.subtitle(strings.isPersian),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        // Game Cards in Category
        games.forEach { game ->
            GuildGameCard(
                game = game,
                categoryAccent = accent,
                onClick = { onOpenGame(game.gameId) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuildGameCard(
    game: GameDescriptor,
    categoryAccent: Color,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
        border = BorderStroke(1.5.dp, BurnishedGold),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.gameId}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle Poster Header Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            ) {
                Image(
                    painter = painterResource(game.bannerRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x661D1412),
                                    Color(0xDD1D1412),
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Game Square Icon
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(2.dp, BurnishedGoldBright, RoundedCornerShape(14.dp)),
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
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = categoryAccent.copy(alpha = 0.90f),
                            border = BorderStroke(0.8.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                        ) {
                            Text(
                                text = game.badge(strings.isPersian),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = IvoryCardSurface,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = game.title(strings.isPersian),
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Card Body: Description, Specs & 3 Universal Mode Chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = game.subtitle(strings.isPersian),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MahoganyInk,
                )

                // Player count & duration row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetaSpecBadge(
                        icon = Icons.Default.Groups,
                        text = String.format(
                            strings.playersRangeFormat,
                            strings.digits(game.minPlayers),
                            strings.digits(game.maxPlayers),
                        ),
                    )
                    MetaSpecBadge(
                        icon = Icons.Default.Schedule,
                        text = String.format(
                            strings.durationMinutesFormat,
                            strings.digits(game.estimatedMinutes),
                        ),
                    )
                }

                // Standardized 3-Mode Pills + Play CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        game.supportedModes.forEach { mode ->
                            val (label, icon, tint) = when (mode) {
                                GuildPlayMode.NEARBY_LOCAL -> Triple(strings.modeChipNearby, Icons.Default.BluetoothConnected, ImperialJade)
                                GuildPlayMode.PASS_AND_PLAY -> Triple(strings.modeChipPass, Icons.Default.Smartphone, BurnishedGold)
                                GuildPlayMode.ONLINE -> Triple(strings.modeChipOnline, Icons.Default.Public, LacquerRed)
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ParchmentSurface,
                                border = BorderStroke(1.dp, HairlineSepia),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MahoganyInk,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LacquerRed,
                        border = BorderStroke(1.dp, BurnishedGold),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.openGameButton,
                                style = MaterialTheme.typography.labelLarge,
                                color = IvoryCardSurface,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaSpecBadge(
    icon: ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LacquerRed,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
