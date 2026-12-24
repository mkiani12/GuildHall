package com.example.hub

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.missions.DailyMissionManager
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.GuildCoinGlyph
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.registry.GameCategory
import com.example.core.registry.GameDescriptor
import com.example.core.theme.BurnishedGold
import com.example.core.ui.AsyncDrawableImage
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HubPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.ImperialJadeLight
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LacquerRedDark
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.ui.GuildStaggeredReveal
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.PressableTabletopCard
import java.text.NumberFormat
import java.util.Locale

/**
 * Filter presets for player count discovery on the GuildHall Home Hub.
 */
enum class GuildPlayerCountFilter(val id: String) {
    ANY("any"),
    TWO_PLAYER("2p"),
    THREE_TO_FOUR("3_4p"),
    FIVE_PLUS("5_plus"),
    ;

    fun label(isPersian: Boolean): String = when (this) {
        ANY -> if (isPersian) "همه" else "Any"
        TWO_PLAYER -> if (isPersian) "۲ نفره" else "2 Players"
        THREE_TO_FOUR -> if (isPersian) "۳ تا ۴ نفر" else "3–4 Players"
        FIVE_PLUS -> if (isPersian) "۵+ نفر" else "5+ Players"
    }

    fun matches(game: GameDescriptor): Boolean = when (this) {
        ANY -> true
        TWO_PLAYER -> 2 in game.minPlayers..game.maxPlayers
        THREE_TO_FOUR -> (3 in game.minPlayers..game.maxPlayers) || (4 in game.minPlayers..game.maxPlayers)
        FIVE_PLUS -> game.maxPlayers >= 5
    }
}

/**
 * Filter presets for approximate match duration on the GuildHall Home Hub.
 */
enum class GuildDurationFilter(val id: String) {
    ANY("any"),
    QUICK("quick"),
    MEDIUM("medium"),
    EPIC("epic"),
    ;

    fun label(isPersian: Boolean): String = when (this) {
        ANY -> if (isPersian) "هر زمان" else "Any Length"
        QUICK -> if (isPersian) "سریع (≤۲۰د)" else "Quick ≤20m"
        MEDIUM -> if (isPersian) "متوسط (۲۵–۳۵د)" else "25–35m"
        EPIC -> if (isPersian) "حماسی (۴۵د+)" else "Epic 45m+"
    }

    fun matches(game: GameDescriptor): Boolean = when (this) {
        ANY -> true
        QUICK -> game.estimatedMinutes <= 20
        MEDIUM -> game.estimatedMinutes in 21..39
        EPIC -> game.estimatedMinutes >= 40
    }
}

/**
 * Display density modes for the GuildHall game library.
 */
enum class GuildGameViewMode {
    GRID,
    LIST,
}

/**
 * Filters the registered GuildHall catalog by search query (bilingual EN/FA), genre,
 * player count range, and estimated session duration.
 */
fun filterGuildGames(
    games: List<GameDescriptor>,
    query: String,
    categoryId: String?,
    playerFilter: GuildPlayerCountFilter,
    durationFilter: GuildDurationFilter,
): List<GameDescriptor> {
    val trimmed = query.trim().lowercase()
    return games.filter { game ->
        val matchesCategory = categoryId == null || game.category.id == categoryId
        val matchesPlayers = playerFilter.matches(game)
        val matchesDuration = durationFilter.matches(game)
        val matchesQuery = if (trimmed.isEmpty()) {
            true
        } else {
            game.titleEn.lowercase().contains(trimmed) ||
                game.titleFa.lowercase().contains(trimmed) ||
                game.subtitleEn.lowercase().contains(trimmed) ||
                game.subtitleFa.lowercase().contains(trimmed) ||
                game.badgeEn.lowercase().contains(trimmed) ||
                game.badgeFa.lowercase().contains(trimmed) ||
                game.category.titleEn.lowercase().contains(trimmed) ||
                game.category.titleFa.lowercase().contains(trimmed)
        }
        matchesCategory && matchesPlayers && matchesDuration && matchesQuery
    }
}

/**
 * Ultra-slim candlelit GuildHall top bar keeping the header compact (~68dp below status bar)
 * with a stable, fixed-width Commander Identity bar and an on-demand expandable Search drawer.
 */
@Composable
internal fun GuildHallStreamlinedHeader(
    avatarId: Int,
    displayName: String,
    friendCode: String?,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    hasUpdateAvailable: Boolean,
    searchExpanded: Boolean,
    onToggleSearchExpanded: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeAdvancedFilterCount: Int,
    filtersExpanded: Boolean,
    onToggleFilters: () -> Unit,
    onSurpriseMe: () -> Unit,
    totalGameCount: Int,
    onProfileClick: () -> Unit,
    onQuickEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val focusManager = LocalFocusManager.current
    var searchFocused by remember { mutableStateOf(false) }

    val heroShape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
    val searchBorderColor by animateColorAsState(
        targetValue = if (searchFocused || searchQuery.isNotEmpty()) {
            BurnishedGoldBright
        } else {
            BurnishedGold.copy(alpha = 0.50f)
        },
        animationSpec = tween(180),
        label = "search_bar_border",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = heroShape,
                ambientColor = MahoganyInk.copy(alpha = 0.50f),
                spotColor = MahoganyInk.copy(alpha = 0.65f),
            )
            .clip(heroShape)
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        BurnishedGold.copy(alpha = 0.35f),
                        BurnishedGoldBright.copy(alpha = 0.85f),
                    )
                ),
                shape = heroShape,
            ),
    ) {
        // Warm illustrated tavern artwork (decoded off main thread to keep Frame 0 instant)
        AsyncDrawableImage(
            resId = R.drawable.img_guildhall_tavern_hero_1796255051093,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            targetWidthDp = 420.dp,
            targetHeightDp = 160.dp,
            modifier = Modifier.matchParentSize(),
        )
        // Soft atmospheric velvet scrim keeping legibility crisp and calm
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            HubPalette.AlphaC8Mahogany_C8150C0B,
                            HubPalette.AlphaA6Mahogany_A6140B0A,
                            HubPalette.AlphaE8Mahogany_E8160C0B,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Single Ultra-Slim Fixed Row: Stable Player Identity + Fixed Search & Settings Circles
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MahoganyInk.copy(alpha = 0.74f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("guildhall_profile_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onProfileClick)
                            .padding(start = 6.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("guildhall_topbar_profile_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            PixelAvatarMedallion(
                                avatarId = avatarId,
                                ringColor = BurnishedGoldBright,
                                size = 34.dp,
                                isActive = true,
                            )
                            LiveBeaconDot(
                                color = ImperialJadeLight,
                                size = 7.dp,
                                modifier = Modifier.align(Alignment.BottomEnd),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = displayName.ifBlank { strings.guildPlayerFallback },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 17.sp,
                                ),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = strings.guildHallTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = IvoryCardSurface.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (friendCode != null) {
                                    Text(
                                        text = "· #$friendCode",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = BurnishedGoldBright,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onQuickEditProfile,
                            modifier = Modifier.testTag("guildhall_quick_edit_profile_btn"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(BurnishedGold.copy(alpha = 0.16f))
                                    .border(0.8.dp, BurnishedGoldBright.copy(alpha = 0.50f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = strings.profileStudioTitle,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }

                // 1-Tap Bilingual EN/FA Language Toggle (48dp touch target)
                val nextLanguage = if (strings.isPersian || appLanguage == AppLanguage.PERSIAN) {
                    AppLanguage.ENGLISH
                } else {
                    AppLanguage.PERSIAN
                }
                val languageBadgeLabel = if (strings.isPersian) "EN" else "فا"
                val languageContentDesc = if (strings.isPersian) {
                    "تغییر زبان به انگلیسی"
                } else {
                    "Switch language to Persian"
                }
                Surface(
                    onClick = { onSelectLanguage(nextLanguage) },
                    shape = CircleShape,
                    color = MahoganyInk.copy(alpha = 0.76f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.58f)),
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = languageContentDesc }
                        .testTag("home_language_switcher"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = languageBadgeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                        )
                    }
                }

                // Fixed-size Search Toggle Circle (48dp touch target)
                val searchActive = searchExpanded || searchQuery.isNotEmpty()
                Surface(
                    onClick = onToggleSearchExpanded,
                    shape = CircleShape,
                    color = if (searchActive) LacquerRed else MahoganyInk.copy(alpha = 0.76f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (searchActive) BurnishedGoldBright else BurnishedGoldBright.copy(alpha = 0.58f),
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("guildhall_search_toggle_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (searchExpanded && searchQuery.isEmpty()) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (strings.isPersian) "جستجو" else "Search",
                            tint = if (searchActive) IvoryCardSurface else BurnishedGoldBright,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Fixed-size Settings Circle (48dp touch target)
                BadgedBox(
                    badge = {
                        if (hasUpdateAvailable) {
                            Badge(
                                containerColor = LacquerRed,
                                contentColor = IvoryCardSurface,
                                modifier = Modifier.testTag("guildhall_settings_update_badge"),
                            )
                        }
                    },
                ) {
                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = MahoganyInk.copy(alpha = 0.76f),
                        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.58f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("guildhall_settings_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = if (strings.isPersian) "تنظیمات" else "Settings",
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // On-Demand Expandable Frosted Search + Surprise Me Drawer (0dp height when collapsed!)
            AnimatedVisibility(
                visible = searchExpanded || searchQuery.isNotEmpty(),
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(160)),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(tween(120)),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HubPalette.AlphaD8Mahogany_D8150B0A,
                    border = BorderStroke(if (searchFocused) 1.4.dp else 1.dp, searchBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = BurnishedGoldBright.copy(alpha = 0.90f),
                            modifier = Modifier.size(18.dp),
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = if (strings.isPersian) {
                                        "جستجو در ${strings.digits(totalGameCount)} بازی..."
                                    } else {
                                        "Search $totalGameCount tabletop & card games..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryCardSurface.copy(alpha = 0.56f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = IvoryCardSurface,
                                    fontWeight = FontWeight.Medium,
                                ),
                                cursorBrush = SolidColor(BurnishedGoldBright),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { focusManager.clearFocus() },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { searchFocused = it.isFocused }
                                    .testTag("guildhall_search_input"),
                            )
                        }

                        AnimatedVisibility(
                            visible = searchQuery.isNotEmpty(),
                            enter = fadeIn(tween(140)),
                            exit = fadeOut(tween(120)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = if (strings.isPersian) "پاک کردن جستجو" else "Clear search",
                                        onClick = { onSearchQueryChange("") },
                                    )
                                    .testTag("guildhall_search_clear_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = IvoryCardSurface.copy(alpha = 0.14f),
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (strings.isPersian) "پاک کردن جستجو" else "Clear search",
                                            tint = IvoryCardSurface,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(BurnishedGold.copy(alpha = 0.30f))
                        )

                        val filterActive = filtersExpanded || activeAdvancedFilterCount > 0
                        val filterLabel = if (strings.isPersian) "فیلترها" else "Filters"
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    role = androidx.compose.ui.semantics.Role.Button,
                                    onClickLabel = filterLabel,
                                    onClick = onToggleFilters,
                                )
                                .testTag("guildhall_header_filter_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (filterActive) LacquerRed else BurnishedGold.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    width = 0.9.dp,
                                    color = if (filterActive) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.42f),
                                ),
                                modifier = Modifier.height(32.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = filterLabel,
                                        tint = if (filterActive) IvoryCardSurface else BurnishedGoldBright,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    if (activeAdvancedFilterCount > 0) {
                                        Text(
                                            text = strings.digits(activeAdvancedFilterCount),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp,
                                            ),
                                            color = IvoryCardSurface,
                                        )
                                    }
                                }
                            }
                        }

                        val surpriseLabel = if (strings.isPersian) "پیشنهاد تصادفی بازی" else "Pick a random game"
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    role = androidx.compose.ui.semantics.Role.Button,
                                    onClickLabel = surpriseLabel,
                                    onClick = onSurpriseMe,
                                )
                                .testTag("guildhall_surprise_me_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BurnishedGold.copy(alpha = 0.22f),
                                border = BorderStroke(0.9.dp, BurnishedGoldBright.copy(alpha = 0.68f)),
                                modifier = Modifier.size(32.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Casino,
                                        contentDescription = surpriseLabel,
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
    }
}

/**
 * Unified, unconstrained horizontal Status & Quick Strip sitting cleanly below the slim header.
 * Gives Guild Coins and Daily Streak generous horizontal breathing room (zero clipping for large
 * numbers or Persian labels) alongside 1-tap Online, Trophies, History, and Missions shortcuts.
 */
@Composable
internal fun GuildQuickShortcutStrip(
    dailyMissionsState: DailyMissionsState,
    unlockedTrophies: Int,
    totalTrophies: Int,
    matchCount: Int,
    hasLiveRoom: Boolean,
    actionableMissionsBadge: Int,
    onCoinsClick: () -> Unit,
    onStreakClick: () -> Unit,
    onOpenOnlineLounge: () -> Unit,
    onOpenTrophyHall: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMissionsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val missionsLabel = if (strings.isPersian) "ماموریت‌ها" else "Missions"

    val todayKey = remember { DailyMissionManager.todayKey() }
    val streakDays = dailyMissionsState.effectiveStreakDays(todayKey)
    val isStreakActiveToday = dailyMissionsState.isStreakActiveToday(todayKey)
    val isStreakAtRisk = dailyMissionsState.isStreakAtRiskToday(todayKey)
    val animatedCoins by animateIntAsState(
        targetValue = dailyMissionsState.guildCoins,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "strip_coins_anim",
    )
    val formattedCoins = remember(animatedCoins, strings.isPersian) {
        val formatted = NumberFormat.getIntegerInstance(Locale.US).format(animatedCoins)
        strings.digits(formatted)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Spacious Guild Coins Capsule (48dp touch target around crisp 40dp visual capsule)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button, onClick = onCoinsClick)
                .testTag("guildhall_compact_coins_pill"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isDark) HubPalette.Mahogany_FF2D1E1B else MahoganyInk,
                border = BorderStroke(1.1.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
                shadowElevation = 3.dp,
                modifier = Modifier.height(40.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GuildCoinGlyph(size = 18.dp)
                    Text(
                        text = formattedCoins,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = BurnishedGoldBright,
                        maxLines = 1,
                    )
                }
            }
        }

        // Spacious Daily Streak Capsule with full status clarity
        val streakBg = when {
            isStreakActiveToday -> HubPalette.Crimson_FF7B2118
            isStreakAtRisk -> HubPalette.Amber_FF4C2E14
            else -> if (isDark) HubPalette.Mahogany_FF2D1E1B else MahoganyInk
        }
        val streakLabel = String.format(strings.streakBadgeShortFormat, strings.digits(streakDays))
        val streakStatusShort = when {
            isStreakActiveToday -> strings.streakSecuredTodayLabel
            isStreakAtRisk -> strings.streakKeepAliveTodayLabel
            else -> null
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button, onClick = onStreakClick)
                .testTag("hub_daily_streak_badge"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = streakBg,
                border = BorderStroke(
                    width = 1.1.dp,
                    color = if (isStreakActiveToday) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.65f),
                ),
                shadowElevation = 3.dp,
                modifier = Modifier.height(40.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = strings.dailyStreakTitle,
                        tint = if (isStreakActiveToday) HubPalette.Amber_FFFFB830 else BurnishedGoldBright,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = streakLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = if (streakDays > 0) BurnishedGoldBright else IvoryCardSurface,
                        maxLines = 1,
                    )
                    if (!streakStatusShort.isNullOrBlank()) {
                        Text(
                            text = "· $streakStatusShort",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isStreakActiveToday) HubPalette.Emerald_FF9DF8D6 else IvoryCardSurface.copy(alpha = 0.80f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        GuildShortcutCapsule(
            icon = Icons.Default.Public,
            label = strings.quickDockOnline,
            accentColor = LacquerRed,
            badgeText = if (hasLiveRoom) (if (strings.isPersian) "زنده" else "LIVE") else null,
            showPulse = hasLiveRoom,
            onClick = onOpenOnlineLounge,
            modifier = Modifier.testTag("guildhall_online_lounge_btn"),
        )
        GuildShortcutCapsule(
            icon = Icons.Default.EmojiEvents,
            label = "${strings.quickDockTrophies} ${strings.digits(unlockedTrophies)}/${strings.digits(totalTrophies)}",
            accentColor = BurnishedGold,
            badgeText = null,
            onClick = onOpenTrophyHall,
            modifier = Modifier.testTag("guildhall_trophy_hall_btn"),
        )
        GuildShortcutCapsule(
            icon = Icons.Default.History,
            label = if (matchCount > 0) {
                "${strings.quickDockHistory} (${strings.digits(matchCount)})"
            } else {
                strings.quickDockHistory
            },
            accentColor = ImperialJade,
            badgeText = null,
            onClick = onOpenHistory,
            modifier = Modifier.testTag("guildhall_match_history_btn"),
        )
        GuildShortcutCapsule(
            icon = Icons.Default.AutoAwesome,
            label = missionsLabel,
            accentColor = HubPalette.Amber_FFF59E0B,
            badgeText = if (actionableMissionsBadge > 0) strings.digits(actionableMissionsBadge) else null,
            showPulse = actionableMissionsBadge > 0,
            onClick = onOpenMissionsTab,
            modifier = Modifier.testTag("guildhall_missions_shortcut_btn"),
        )
    }
}

@Composable
private fun GuildShortcutCapsule(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    badgeText: String?,
    showPulse: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceBg = if (isDark) HubPalette.Mahogany_FF261A17 else IvoryCardSurface
    val shape = RoundedCornerShape(999.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = shape,
            color = surfaceBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (showPulse) accentColor.copy(alpha = 0.85f) else BurnishedGold.copy(alpha = 0.36f),
            ),
            shadowElevation = 2.dp,
            modifier = Modifier.height(38.dp),
        ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showPulse) {
                LiveBeaconDot(color = accentColor, size = 6.dp)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDark) BurnishedGoldBright else accentColor,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp,
                        ),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
    }
}

/**
 * Dismissible, playful "Tonight's Pick" card surfaced when the user taps the Random Dice button.
 */
@Composable
internal fun GuildRandomPickSpotlightCard(
    game: GameDescriptor,
    onPlayGame: () -> Unit,
    onReroll: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(HubPalette.Mahogany_FF331815, MahoganyInk)
                )
            )
            .border(1.4.dp, BurnishedGoldBright.copy(alpha = 0.85f), shape)
            .clickable(onClick = onPlayGame)
            .testTag("guildhall_random_pick_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncDrawableImage(
                resId = game.iconRes,
                contentDescription = game.title(strings.isPersian),
                contentScale = ContentScale.Crop,
                targetWidthDp = 50.dp,
                targetHeightDp = 50.dp,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(1.5.dp, BurnishedGoldBright, RoundedCornerShape(13.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (strings.isPersian) "پیشنهاد امشب" else "TONIGHT'S PICK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                        ),
                        color = BurnishedGoldBright,
                    )
                }
                Text(
                    text = game.title(strings.isPersian),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.digits(game.minPlayers)}–${strings.digits(game.maxPlayers)}P · ${strings.digits(game.estimatedMinutes)}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryCardSurface.copy(alpha = 0.76f),
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (strings.isPersian) "پیشنهاد دیگر" else "Roll again",
                        onClick = onReroll,
                    )
                    .testTag("guildhall_random_pick_reroll_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = BurnishedGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.55f)),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = if (strings.isPersian) "پیشنهاد دیگر" else "Roll again",
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (strings.isPersian) "بازی" else "Play",
                        onClick = onPlayGame,
                    )
                    .testTag("guildhall_random_pick_play_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.dp, BurnishedGoldBright),
                    modifier = Modifier.height(38.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (strings.isPersian) "بازی" else "Play",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (strings.isPersian) "بستن" else "Dismiss",
                        onClick = onDismiss,
                    )
                    .testTag("guildhall_random_pick_dismiss_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (strings.isPersian) "بستن" else "Dismiss",
                            tint = IvoryCardSurface.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean genre filter pills paired with a compact Grid / List layout density toggle.
 */
@Composable
internal fun GuildDiscoveryControlRow(
    categories: List<GameCategory>,
    selectedCategoryId: String?,
    totalCount: Int,
    categoryCounts: Map<String, Int>,
    viewMode: GuildGameViewMode,
    filtersExpanded: Boolean,
    activeAdvancedFilterCount: Int,
    onSelectCategory: (String?) -> Unit,
    onToggleFilters: () -> Unit,
    onChangeViewMode: (GuildGameViewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val allLabel = if (strings.isPersian) "همه" else "All"
    val filterActive = filtersExpanded || activeAdvancedFilterCount > 0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RefinedGenrePill(
                label = allLabel,
                count = totalCount,
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) },
                modifier = Modifier.testTag("category_filter_all"),
            )
            categories.forEach { category ->
                RefinedGenrePill(
                    label = category.title(strings.isPersian),
                    count = categoryCounts[category.id] ?: 0,
                    selected = selectedCategoryId == category.id,
                    onClick = { onSelectCategory(category.id) },
                    modifier = Modifier.testTag("category_filter_${category.id}"),
                )
            }
        }

        // 1-tap Smart Filter Toggle (Players & Duration)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (strings.isPersian) "فیلترها" else "Filters",
                    onClick = onToggleFilters,
                )
                .testTag("guildhall_filter_toggle_btn"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (filterActive) {
                    LacquerRed
                } else if (isDark) {
                    HubPalette.Mahogany_FF261A17
                } else {
                    IvoryCardSurface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (filterActive) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.42f),
                ),
                modifier = Modifier.height(38.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = if (strings.isPersian) "فیلترها" else "Filters",
                        tint = if (filterActive) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    if (activeAdvancedFilterCount > 0) {
                        Text(
                            text = strings.digits(activeAdvancedFilterCount),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                            ),
                            color = IvoryCardSurface,
                        )
                    }
                }
            }
        }

        // Compact Grid vs Editorial List switcher
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isDark) HubPalette.Mahogany_FF261A17 else IvoryCardSurface,
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.42f)),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("guildhall_view_mode_toggle"),
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ViewModeSegmentButton(
                    icon = Icons.Default.GridView,
                    contentDescription = if (strings.isPersian) "نمای شبکه‌ای" else "Grid view",
                    selected = viewMode == GuildGameViewMode.GRID,
                    onClick = { onChangeViewMode(GuildGameViewMode.GRID) },
                    modifier = Modifier.testTag("guildhall_view_grid_btn"),
                )
                ViewModeSegmentButton(
                    icon = Icons.Default.ViewAgenda,
                    contentDescription = if (strings.isPersian) "نمای فهرستی" else "List view",
                    selected = viewMode == GuildGameViewMode.LIST,
                    onClick = { onChangeViewMode(GuildGameViewMode.LIST) },
                    modifier = Modifier.testTag("guildhall_view_list_btn"),
                )
            }
        }
    }
}

@Composable
private fun RefinedGenrePill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val chipShape = RoundedCornerShape(999.dp)
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(LacquerRed, LacquerRedDark))
    } else {
        val neutral = if (isDark) HubPalette.Mahogany_FF281B18 else IvoryCardSurface
        Brush.horizontalGradient(listOf(neutral, neutral))
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(chipShape)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .shadow(if (selected) 4.dp else 1.dp, chipShape)
                .clip(chipShape)
                .background(bgBrush)
                .border(
                    width = if (selected) 1.2.dp else 0.9.dp,
                    color = if (selected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.38f),
                    shape = chipShape,
                )
                .padding(horizontal = 13.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                    ),
                    color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = strings.digits(count),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (selected) {
                        BurnishedGoldBright
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f)
                    },
                )
            }
        }
    }
}

@Composable
private fun ViewModeSegmentButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) LacquerRed else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "view_mode_seg_bg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "view_mode_seg_tint",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                role = androidx.compose.ui.semantics.Role.Tab,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

/**
 * Expandable smart filter panel for Player Count & Session Length, revealed cleanly on demand
 * so the main hub stays serene until the player wants to narrow down options.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GuildAdvancedFilterPanel(
    expanded: Boolean,
    playerFilter: GuildPlayerCountFilter,
    durationFilter: GuildDurationFilter,
    onSelectPlayerFilter: (GuildPlayerCountFilter) -> Unit,
    onSelectDurationFilter: (GuildDurationFilter) -> Unit,
    onResetAll: () -> Unit,
    hasAnyFilter: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current

    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(tween(140)),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) HubPalette.Mahogany_FF251A17 else IvoryCardSurface,
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("guildhall_advanced_filter_panel"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (strings.isPersian) "فیلتر هوشمند بازی‌ها" else "Refine Game Library",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (hasAnyFilter) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onResetAll)
                                .testTag("guildhall_filter_reset_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (strings.isPersian) "بازنشانی" else "Reset",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = LacquerRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Player Count Row
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (strings.isPersian) "تعداد بازیکن" else "Players",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        GuildPlayerCountFilter.entries.forEach { preset ->
                            SmallFilterToggleChip(
                                label = preset.label(strings.isPersian),
                                selected = playerFilter == preset,
                                onClick = { onSelectPlayerFilter(preset) },
                                modifier = Modifier.testTag("guildhall_player_filter_${preset.id}"),
                            )
                        }
                    }
                }

                // Duration Row
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (strings.isPersian) "زمان تقریبی" else "Session Length",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        GuildDurationFilter.entries.forEach { preset ->
                            SmallFilterToggleChip(
                                label = preset.label(strings.isPersian),
                                selected = durationFilter == preset,
                                onClick = { onSelectDurationFilter(preset) },
                                modifier = Modifier.testTag("guildhall_duration_filter_${preset.id}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallFilterToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val bgColor = when {
        selected -> BurnishedGold
        isDark -> HubPalette.Mahogany_FF34221E
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bgColor,
            border = BorderStroke(
                width = 1.dp,
                color = if (selected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.28f),
            ),
            modifier = Modifier.heightIn(min = 34.dp),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                    ),
                    color = if (selected) MahoganyInk else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Uncluttered, adaptive game showcase supporting both the lush 2-column (or 3-column on tablet)
 * Collector's Grid and a streamlined Editorial List mode.
 */
@Composable
internal fun GuildGameLibraryContent(
    filteredGames: List<GameDescriptor>,
    allCategories: List<GameCategory>,
    selectedCategoryId: String?,
    hasActiveSearchOrFilters: Boolean,
    totalCatalogSize: Int,
    viewMode: GuildGameViewMode,
    onOpenGame: (String) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Subtle result summary pill when searching or filtering
        if (hasActiveSearchOrFilters && filteredGames.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (strings.isPersian) {
                        "نمایش ${strings.digits(filteredGames.size)} از ${strings.digits(totalCatalogSize)} بازی"
                    } else {
                        "Showing ${filteredGames.size} of $totalCatalogSize games"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onResetFilters)
                        .testTag("guildhall_active_filter_clear_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (strings.isPersian) "پاک کردن فیلترها" else "Clear all",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LacquerRed,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        AnimatedContent(
            targetState = Triple(viewMode, selectedCategoryId, filteredGames.map { it.gameId }),
            transitionSpec = {
                (fadeIn(tween(210)) togetherWith fadeOut(tween(140)))
                    .using(SizeTransform(clip = false))
            },
            label = "guild_game_library_transition",
        ) { (mode, activeCat, _) ->
            if (filteredGames.isEmpty()) {
                GuildEmptySearchState(
                    onResetFilters = onResetFilters,
                )
            } else if (!hasActiveSearchOrFilters && activeCat == null) {
                // Grouped cleanly by genre with sleek minimalist section headers
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    allCategories.forEachIndexed { sectionIndex, category ->
                        val catGames = filteredGames.filter { it.category == category }
                        if (catGames.isNotEmpty()) {
                            GuildStaggeredReveal(index = sectionIndex, stepDelayMs = 45) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("category_section_${category.id}"),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    MinimalCategoryHeader(
                                        category = category,
                                        gameCount = catGames.size,
                                    )
                                    AdaptiveGameGridOrList(
                                        games = catGames,
                                        viewMode = mode,
                                        onOpenGame = onOpenGame,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Flat filtered collection with crisp spacing
                AdaptiveGameGridOrList(
                    games = filteredGames,
                    viewMode = mode,
                    onOpenGame = onOpenGame,
                )
            }
        }
    }
}

@Composable
private fun MinimalCategoryHeader(
    category: GameCategory,
    gameCount: Int,
) {
    val strings = LocalAppStrings.current
    val accent = Color(category.accentHex)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(accent)
        )
        Text(
            text = category.title(strings.isPersian),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (strings.isPersian) 0.sp else 0.2.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            BurnishedGold.copy(alpha = 0.42f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Text(
            text = strings.digits(gameCount),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AdaptiveGameGridOrList(
    games: List<GameDescriptor>,
    viewMode: GuildGameViewMode,
    onOpenGame: (String) -> Unit,
) {
    if (viewMode == GuildGameViewMode.LIST) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            games.forEach { game ->
                RefinedEditorialGameCard(
                    game = game,
                    onClick = { onOpenGame(game.gameId) },
                )
            }
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 560.dp) 3 else 2
            val rows = remember(games, columns) { games.chunked(columns) }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rows.forEach { rowGames ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowGames.forEach { game ->
                            CollectorGridGameCard(
                                game = game,
                                onClick = { onOpenGame(game.gameId) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowGames.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean, art-forward Collector's Box card for the 2-column / 3-column Gallery grid.
 * Lets the rich tabletop illustration breathe without repetitive mode chips or giant overlays.
 */
@Composable
private fun CollectorGridGameCard(
    game: GameDescriptor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val categoryAccent = Color(game.category.accentHex)
    val playerRange = if (game.minPlayers == game.maxPlayers) {
        "${strings.digits(game.minPlayers)}P"
    } else {
        "${strings.digits(game.minPlayers)}–${strings.digits(game.maxPlayers)}P"
    }
    val titleText = game.title(strings.isPersian)
    val titleFontSize = when {
        titleText.length > 13 -> 12.5.sp
        titleText.length > 10 -> 13.5.sp
        titleText.length > 8 -> 14.sp
        titleText.length > 6 -> 15.sp
        else -> 16.sp
    }

    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        containerColor = MahoganyInk,
        borderBrush = Brush.verticalGradient(
            colors = listOf(
                BurnishedGoldBright.copy(alpha = 0.72f),
                BurnishedGold.copy(alpha = 0.36f),
                categoryAccent.copy(alpha = 0.75f),
            )
        ),
        borderWidth = 1.2.dp,
        elevation = 7.dp,
        modifier = modifier
            .height(206.dp)
            .testTag("game_card_${game.gameId}"),
    ) {
        // Full-bleed illustrated artwork (decoded subsampled off main thread)
        AsyncDrawableImage(
            resId = game.bannerRes,
            contentDescription = game.title(strings.isPersian),
            contentScale = ContentScale.Crop,
            targetWidthDp = 220.dp,
            targetHeightDp = 210.dp,
            modifier = Modifier.matchParentSize(),
        )

        // Subtle atmospheric gradient leaving top artwork luminous & bottom typography crisp
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to HubPalette.Alpha45Mahogany_45140B0A,
                        0.34f to Color.Transparent,
                        0.60f to HubPalette.AlphaBAMahogany_BA140B0A,
                        1.0f to HubPalette.AlphaFAMahogany_FA140A09,
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Minimal frosted top metadata pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = HubPalette.AlphaD8Mahogany_D8150B0A,
                    border = BorderStroke(0.7.dp, BurnishedGoldBright.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = playerRange,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = IvoryCardSurface,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = HubPalette.AlphaD8Mahogany_D8150B0A,
                    border = BorderStroke(0.7.dp, BurnishedGold.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = "${strings.digits(game.estimatedMinutes)}m",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = IvoryCardSurface.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            // Bottom Title + Category Hairline + Subtle Play Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(categoryAccent)
                    )
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = titleFontSize,
                            lineHeight = (titleFontSize.value * 1.16f).sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = IvoryCardSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = game.badge(strings.isPersian),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = IvoryCardSurface.copy(alpha = 0.76f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = LacquerRed.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
                    modifier = Modifier.size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = strings.openGameButton,
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Refined, uncluttered Editorial List card (136dp tall) for users who prefer reading full game
 * descriptions while browsing.
 */
@Composable
private fun RefinedEditorialGameCard(
    game: GameDescriptor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val categoryAccent = Color(game.category.accentHex)
    val playerRange = if (game.minPlayers == game.maxPlayers) {
        "${strings.digits(game.minPlayers)}P"
    } else {
        "${strings.digits(game.minPlayers)}–${strings.digits(game.maxPlayers)}P"
    }

    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        containerColor = MahoganyInk,
        borderBrush = Brush.horizontalGradient(
            colors = listOf(
                BurnishedGoldBright.copy(alpha = 0.78f),
                categoryAccent.copy(alpha = 0.70f),
                BurnishedGold.copy(alpha = 0.45f),
            )
        ),
        borderWidth = 1.2.dp,
        elevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
            .testTag("game_card_${game.gameId}"),
    ) {
        AsyncDrawableImage(
            resId = game.bannerRes,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            targetWidthDp = 380.dp,
            targetHeightDp = 140.dp,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to HubPalette.AlphaFAMahogany_FA140A09,
                        0.58f to HubPalette.AlphaD8Mahogany_D8150B0A,
                        1.0f to HubPalette.Alpha9AMahogany_9A21110F,
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncDrawableImage(
                resId = game.iconRes,
                contentDescription = game.title(strings.isPersian),
                contentScale = ContentScale.Crop,
                targetWidthDp = 62.dp,
                targetHeightDp = 62.dp,
                modifier = Modifier
                    .size(62.dp)
                    .shadow(6.dp, RoundedCornerShape(15.dp))
                    .clip(RoundedCornerShape(15.dp))
                    .border(1.6.dp, BurnishedGoldBright, RoundedCornerShape(15.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = game.title(strings.isPersian),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = game.subtitle(strings.isPersian),
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryCardSurface.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = playerRange,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BurnishedGoldBright,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${strings.digits(game.estimatedMinutes)}m",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = LacquerRed,
                border = BorderStroke(1.2.dp, BurnishedGoldBright),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = strings.openGameButton,
                        tint = IvoryCardSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GuildEmptySearchState(
    onResetFilters: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) HubPalette.Mahogany_FF251A17 else IvoryCardSurface,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guildhall_empty_search_state"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(BurnishedGold.copy(alpha = 0.16f))
                    .border(1.2.dp, BurnishedGoldBright.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(26.dp),
                )
            }

            Text(
                text = if (strings.isPersian) "هیچ بازی مطابق جستجو یافت نشد" else "No matching games found",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (strings.isPersian) {
                    "عبارت جستجو یا فیلترهای تعداد بازیکن و زمان را تغییر دهید."
                } else {
                    "Try a different search keyword or relax the player count and time filters."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onResetFilters,
                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("guildhall_empty_reset_btn"),
            ) {
                Text(
                    text = if (strings.isPersian) "نمایش همه بازی‌ها" else "Show All Games",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                )
            }
        }
    }
}
