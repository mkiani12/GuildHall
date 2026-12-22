package com.example.hub

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Smartphone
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
import androidx.compose.ui.draw.shadow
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
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.BurnishedGold
import com.example.core.profile.GuildTitlePill
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.ImperialJadeLight
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LacquerRedDark
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildStaggeredReveal
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.PressableTabletopCard
import com.example.core.ui.ResumeOrRestartMatchDialog
import com.example.core.ui.SavedLocalMatchBannerCard
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.core.ui.TranslucentObsidianChip
import com.example.games.chinatown.ui.components.RulesReferenceBottomSheet
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.screens.MarsRulesCodexDialog
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskRulesAndContinentsDialog
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemRulesCodexDialog
import com.example.games.wingspan.ui.components.WingspanRulesDialog
import com.example.games.powergrid.ui.components.PowerGridRulesDialog

/**
 * Collector's Edition Game Launcher for every title in [GameCatalog]:
 * - Full-bleed 280dp gilded hero poster with floating translucent Rules & Trophies controls
 * - Overlapping sculpted Commander & Specs plaque
 * - 2.5D Asymmetric Bento Play Mode Grid (Hero Live Online card + side-by-side Nearby & Pass-and-Play tiles)
 * - Game-aware Interactive Training Guide plaque (Risk vs Chinatown bilingual copy)
 */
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
    savedLocalMatch: SavedLocalMatchSummary? = null,
    onResumeSavedMatch: () -> Unit = {},
    onRestartSavedMatch: () -> Unit = {},
    profileFrameId: String? = null,
    profileTitleId: String? = null,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    var showRulesSheet by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTrophyDialog by remember { mutableStateOf(false) }
    var showResumeOrRestartDialog by remember { mutableStateOf(false) }

    val gameBadges = remember(game.gameId) { AchievementCatalog.byGame(game.gameId) }
    val unlockedForGame = gameBadges.count { achievementState.isUnlocked(it.id) }
    val hasOnline = GuildPlayMode.ONLINE in game.supportedModes
    val hasNearby = GuildPlayMode.NEARBY_LOCAL in game.supportedModes
    val hasPass = GuildPlayMode.PASS_AND_PLAY in game.supportedModes

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        TabletopAtmosphereBackground {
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
                    // 1. Dramatic Full-Bleed Collector's Hero Poster
                    val heroShape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 278.dp)
                            .shadow(14.dp, heroShape)
                            .clip(heroShape)
                            .border(
                                width = 1.6.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        BurnishedGold.copy(alpha = 0.55f),
                                        BurnishedGoldBright,
                                    )
                                ),
                                shape = heroShape,
                            ),
                    ) {
                        AsyncDrawableImage(
                            resId = game.bannerRes,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            targetWidthDp = 420.dp,
                            targetHeightDp = 280.dp,
                            modifier = Modifier.matchParentSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to HubPalette.AlphaBAMahogany_BA140B0A,
                                        0.38f to HubPalette.Alpha45Mahogany_45140B0A,
                                        0.72f to HubPalette.AlphaD8Mahogany_D8150B0A,
                                        1.0f to HubPalette.AlphaFAMahogany_FA140A09,
                                    )
                                )
                        )

                        GildedCornerOrnamentCanvas(
                            modifier = Modifier
                                .matchParentSize()
                                .statusBarsPadding(),
                            color = BurnishedGoldBright.copy(alpha = 0.68f),
                            inset = 10.dp,
                            armLength = 15.dp,
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(bottom = 26.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Floating Translucent Top Bar: Back | Rules + Trophies Glass Pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MahoganyInk.copy(alpha = 0.82f),
                                    border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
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

                                if (game.hasRulesAid) {
                                    TranslucentObsidianChip(
                                        onClick = {
                                            haptics.cardTap()
                                            showRulesSheet = true
                                        },
                                        borderColor = BurnishedGoldBright.copy(alpha = 0.75f),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("launcher_rules_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = strings.rulesButton,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Text(
                                            text = strings.rulesButton,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = IvoryCardSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                if (gameBadges.isNotEmpty()) {
                                    TranslucentObsidianChip(
                                        onClick = {
                                            haptics.cardTap()
                                            showTrophyDialog = true
                                        },
                                        borderColor = BurnishedGoldBright.copy(alpha = 0.75f),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("launcher_trophies_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = strings.achievementsButtonLabel,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Text(
                                            text = "${strings.digits(unlockedForGame)}/${strings.digits(gameBadges.size)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = BurnishedGoldBright,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(34.dp))

                            // Hero Collector's Title Block
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .shadow(10.dp, RoundedCornerShape(18.dp))
                                        .clip(RoundedCornerShape(18.dp))
                                        .border(2.2.dp, BurnishedGoldBright, RoundedCornerShape(18.dp)),
                                ) {
                                    AsyncDrawableImage(
                                        resId = game.iconRes,
                                        contentDescription = game.title(strings.isPersian),
                                        contentScale = ContentScale.Crop,
                                        targetWidthDp = 80.dp,
                                        targetHeightDp = 80.dp,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color(game.category.accentHex).copy(alpha = 0.88f),
                                        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
                                    ) {
                                        Text(
                                            text = game.badge(strings.isPersian),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = if (strings.isPersian) 0.sp else 0.9.sp,
                                            ),
                                            color = IvoryCardSurface,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = game.title(strings.isPersian),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontSize = 26.sp,
                                            lineHeight = 30.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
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

                    // 2. Elevated Commander & Match Spec Plaque (overlapping hero edge slightly)
                    GuildStaggeredReveal(index = 0, stepDelayMs = 40) {
                    PressableTabletopCard(
                        onClick = {
                            haptics.cardTap()
                            showProfileDialog = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = if (isDark) HubPalette.Mahogany_FF261A17 else IvoryCardSurface,
                        elevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-14).dp)
                            .padding(horizontal = 16.dp),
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
                                ringColor = BurnishedGold,
                                size = 42.dp,
                                isActive = true,
                                frameId = profileFrameId,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = displayName.ifBlank { LocalAppStrings.current.guildPlayerFallback },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (!profileTitleId.isNullOrBlank()) {
                                        GuildTitlePill(
                                            titleId = profileTitleId,
                                            isPersian = strings.isPersian,
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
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
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = strings.profileStudioTitle,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }
                    }

                    // 3. Asymmetric 2.5D Bento Play Mode Selector
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-8).dp)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.choosePlayModeHeader,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    letterSpacing = if (strings.isPersian) 0.sp else 1.2.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            BrassOrnamentDivider(modifier = Modifier.weight(1f))
                        }

                        if (savedLocalMatch != null) {
                            SavedLocalMatchBannerCard(
                                summary = savedLocalMatch,
                                gameTitle = game.title(strings.isPersian),
                                isPersian = strings.isPersian,
                                onResume = onResumeSavedMatch,
                                onRestart = onRestartSavedMatch,
                            )
                        }

                        // Hero Full-Width Card: Live Online Arena
                        if (hasOnline) {
                            GuildStaggeredReveal(index = 1, stepDelayMs = 50) {
                                HeroOnlinePlayModeCard(
                                    badge = strings.modeOnlineBadge,
                                    title = strings.modeOnlineTitle,
                                    subtitle = strings.modeOnlineSubtitle,
                                    isPersian = strings.isPersian,
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectPlayMode(GuildPlayMode.ONLINE)
                                    },
                                    modifier = Modifier.testTag("mode_online_card"),
                                )
                            }
                        }

                        // 2-Column Side-by-Side Bento Row: Nearby Local + Pass & Play
                        if (hasNearby || hasPass) {
                            GuildStaggeredReveal(index = 2, stepDelayMs = 50) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (hasNearby) {
                                    BentoSecondaryPlayModeCard(
                                        badge = strings.modeNearbyBadge,
                                        title = strings.modeNearbyTitle,
                                        subtitle = strings.modeNearbySubtitle,
                                        icon = Icons.Default.BluetoothConnected,
                                        gradientStart = HubPalette.Teal_FF175542,
                                        gradientEnd = HubPalette.Teal_FF0E2B22,
                                        accentGlow = HubPalette.Teal_FF6CE5BE,
                                        isPersian = strings.isPersian,
                                        onClick = {
                                            haptics.cardTap()
                                            onSelectPlayMode(GuildPlayMode.NEARBY_LOCAL)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("mode_nearby_card"),
                                    )
                                }
                                if (hasPass) {
                                    BentoSecondaryPlayModeCard(
                                        badge = strings.modePassBadge,
                                        title = strings.modePassTitle,
                                        subtitle = strings.modePassSubtitle,
                                        icon = Icons.Default.Smartphone,
                                        gradientStart = HubPalette.Amber_FF4A3114,
                                        gradientEnd = HubPalette.Amber_FF23160B,
                                        accentGlow = BurnishedGoldBright,
                                        isPersian = strings.isPersian,
                                        onClick = {
                                            haptics.cardTap()
                                            if (savedLocalMatch != null) {
                                                showResumeOrRestartDialog = true
                                            } else {
                                                onSelectPlayMode(GuildPlayMode.PASS_AND_PLAY)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("mode_pass_and_play_card"),
                                    )
                                }
                            }
                            }
                        }

                        // 4. Interactive Field Training / Guide Tome Plaque (game-aware copy!)
                        if (game.hasInteractiveTutorial) {
                            val (guideBadge, guideTitle, guideSubtitle) = remember(game.gameId, strings) {
                                strings.tutorialCardCopyFor(game.gameId)
                            }
                            PressableTabletopCard(
                                onClick = {
                                    haptics.cardTap()
                                    onOpenTutorial()
                                },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MahoganyInk,
                                borderBrush = Brush.linearGradient(
                                    colors = listOf(
                                        BurnishedGoldBright,
                                        BurnishedGold.copy(alpha = 0.55f),
                                        BurnishedGoldBright,
                                    )
                                ),
                                borderWidth = 1.4.dp,
                                elevation = 7.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("launcher_tutorial_card"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    HubPalette.Mahogany_FF2B1A16,
                                                    HubPalette.Mahogany_FF1C1210,
                                                )
                                            )
                                        ),
                                ) {
                                    GildedCornerOrnamentCanvas(
                                        modifier = Modifier.matchParentSize(),
                                        color = BurnishedGoldBright.copy(alpha = 0.42f),
                                        inset = 8.dp,
                                        armLength = 10.dp,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    Brush.radialGradient(
                                                        colors = listOf(
                                                            BurnishedGoldBright.copy(alpha = 0.28f),
                                                            BurnishedGold.copy(alpha = 0.12f),
                                                        )
                                                    )
                                                )
                                                .border(1.2.dp, BurnishedGoldBright, RoundedCornerShape(14.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.School,
                                                contentDescription = null,
                                                tint = BurnishedGoldBright,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = guideBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                                ),
                                                color = BurnishedGoldBright,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = guideTitle,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = IvoryCardSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("launcher_tutorial_title"),
                                            )
                                            Text(
                                                text = guideSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IvoryCardSurface.copy(alpha = 0.78f),
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = BurnishedGoldBright,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                }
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
            GameCatalog.MARS_ID -> MarsRulesCodexDialog(
                strings = remember(strings.isPersian) { MarsStringBundle(strings.isPersian) },
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.DEAD_OF_WINTER_ID -> DowArchiveDialog(
                strings = remember(strings.isPersian) { DowStrings(strings.isPersian) },
                initialTab = DowArchiveTab.RULES,
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.SHELEM_ID -> ShelemRulesCodexDialog(
                strings = remember(strings.isPersian) { ShelemStringBundle(strings.isPersian) },
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.HOKM_ID -> com.example.games.hokm.ui.components.HokmRulesCodexDialog(
                strings = remember(strings.isPersian) { com.example.games.hokm.ui.HokmStringBundle(strings.isPersian) },
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.HEARTS_ID -> com.example.games.hearts.ui.components.HeartsRulesCodexDialog(
                strings = remember(strings.isPersian) { com.example.games.hearts.ui.HeartsStringBundle(strings.isPersian) },
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.HAFT_KHABIS_ID -> com.example.games.haftkhabis.ui.components.HaftKhabisRulesCodexDialog(
                strings = remember(strings.isPersian) { com.example.games.haftkhabis.ui.HaftKhabisStringBundle(strings.isPersian) },
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.MONOPOLY_ID -> com.example.games.monopoly.ui.components.MonopolyRulesDialog(
                isPersian = strings.isPersian,
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.CATAN_ID -> com.example.games.catan.ui.components.CatanRulesDialog(
                isPersian = strings.isPersian,
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.WINGSPAN_ID -> WingspanRulesDialog(
                isPersian = strings.isPersian,
                onDismiss = { showRulesSheet = false },
            )
            GameCatalog.POWERGRID_ID -> PowerGridRulesDialog(
                isPersian = strings.isPersian,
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

    if (showResumeOrRestartDialog && savedLocalMatch != null) {
        ResumeOrRestartMatchDialog(
            gameTitle = game.title(strings.isPersian),
            summary = savedLocalMatch,
            isPersian = strings.isPersian,
            onResume = {
                showResumeOrRestartDialog = false
                onResumeSavedMatch()
            },
            onRestart = {
                showResumeOrRestartDialog = false
                onRestartSavedMatch()
            },
            onDismiss = { showResumeOrRestartDialog = false },
        )
    }
}

@Composable
private fun HeroOnlinePlayModeCard(
    badge: String,
    title: String,
    subtitle: String,
    isPersian: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        containerColor = LacquerRedDark,
        borderBrush = Brush.linearGradient(
            colors = listOf(BurnishedGoldBright, LacquerRed, BurnishedGoldBright)
        ),
        borderWidth = 1.8.dp,
        elevation = 10.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            HubPalette.Crimson_FFA81D1A,
                            HubPalette.Mahogany_FF6B1111,
                            HubPalette.Mahogany_FF280D0C,
                        )
                    )
                ),
        ) {
            GildedCornerOrnamentCanvas(
                modifier = Modifier.matchParentSize(),
                color = BurnishedGoldBright.copy(alpha = 0.65f),
                inset = 9.dp,
                armLength = 12.dp,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MahoganyInk.copy(alpha = 0.55f))
                        .border(1.5.dp, BurnishedGoldBright, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LiveBeaconDot(color = BurnishedGoldBright, size = 7.dp)
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (isPersian) 0.sp else 0.9.sp,
                            ),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryCardSurface.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = BurnishedGoldBright,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MahoganyInk,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoSecondaryPlayModeCard(
    badge: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientStart: Color,
    gradientEnd: Color,
    accentGlow: Color,
    isPersian: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        containerColor = gradientEnd,
        borderBrush = Brush.verticalGradient(
            colors = listOf(accentGlow.copy(alpha = 0.82f), BurnishedGold.copy(alpha = 0.45f))
        ),
        borderWidth = 1.4.dp,
        elevation = 7.dp,
        modifier = modifier.heightIn(min = 188.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(gradientStart, gradientEnd))),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MahoganyInk.copy(alpha = 0.48f))
                            .border(1.2.dp, accentGlow.copy(alpha = 0.78f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentGlow,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentGlow.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (isPersian) 0.sp else 0.7.sp,
                        ),
                        color = accentGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.5.sp),
                        color = IvoryCardSurface.copy(alpha = 0.80f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
