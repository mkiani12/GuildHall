package com.example.hub

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.firebase.GoogleAuthHelper
import com.example.core.multiplayer.firebase.LeaderboardEntry
import com.example.core.multiplayer.firebase.LeaderboardGameFilter
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LacquerRedDark
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GlowingBrassProgressBar
import com.example.core.ui.PressableTabletopCard
import com.example.core.multiplayer.model.OnlineUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Global Online Leaderboard Tab in GuildHall.
 * Fetches top player rankings from Firestore `/leaderboard/{uid}`, ranked by Online Wins & Rating Points,
 * with All Games / Risk / Chinatown filters, Top-3 Podium, sticky "Your Rank" bar, and tap-to-open-profile.
 */
@Composable
fun GlobalLeaderboardTabContent(
    isSignedIn: Boolean,
    currentUid: String?,
    selectedFilter: LeaderboardGameFilter,
    leaderboardState: OnlineUiState<List<LeaderboardEntry>>,
    myLeaderboardEntry: LeaderboardEntry?,
    onSelectFilter: (LeaderboardGameFilter) -> Unit,
    onRefresh: () -> Unit,
    onSignedIn: (String) -> Unit,
    onOpenPlayerProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("global_leaderboard_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
        ) {
            // 1. Mahogany & Brass Leaderboard Header
            LeaderboardHeroHeader(
                isSignedIn = isSignedIn,
                onRefresh = {
                    haptics.cardTap()
                    onRefresh()
                },
            )

            if (!isSignedIn) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, BurnishedGold),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = BurnishedGold,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = if (strings.isPersian) "جدول رده‌بندی جهانی آنلاین" else "Global Online Leaderboard",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (strings.isPersian) {
                                    "برای مشاهده رده‌بندی جهانی، امتیازها و پروفایل بازیکنان با حساب گوگل وارد شوید."
                                } else {
                                    "Sign in with Google to view global online rankings, inspect rivals, and compete for the Top 3 podium."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            if (!authError.isNullOrBlank()) {
                                Text(
                                    text = authError ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    isAuthLoading = true
                                    authError = null
                                    GoogleAuthHelper.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isAuthLoading = false
                                            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                                            if (uid != null) onSignedIn(uid)
                                        },
                                        onAuthError = { msg ->
                                            isAuthLoading = false
                                            authError = msg
                                        },
                                        onAuthCancelled = { isAuthLoading = false },
                                    )
                                },
                                enabled = !isAuthLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("leaderboard_google_signin_btn"),
                            ) {
                                if (isAuthLoading) {
                                    CircularProgressIndicator(
                                        color = IvoryCardSurface,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp),
                                    )
                                } else {
                                    Text(strings.signInWithGoogle, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            } else {
                // 2. Game Filter Segmented Chips (All Games / Risk / Chinatown)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LeaderboardGameFilter.entries.forEach { filter ->
                        val selected = filter == selectedFilter
                        val label = when (filter) {
                            LeaderboardGameFilter.ALL -> if (strings.isPersian) "همه" else "All"
                            LeaderboardGameFilter.RISK -> if (strings.isPersian) "ریسک" else "Risk"
                            LeaderboardGameFilter.CHINATOWN -> if (strings.isPersian) "چایناتاون" else "Chinatown"
                            LeaderboardGameFilter.MARS -> if (strings.isPersian) "مریخ" else "Mars"
                        }
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onSelectFilter(filter)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) LacquerRed else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("leaderboard_filter_${filter.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // 3. Rankings List + Top-3 Podium
                when (leaderboardState) {
                    is OnlineUiState.Loading, OnlineUiState.Idle -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = LacquerRed)
                        }
                    }

                    is OnlineUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = leaderboardState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    is OnlineUiState.Success -> {
                        val entries = leaderboardState.data
                        val myRankIdx = entries.indexOfFirst { it.uid == currentUid }

                        if (entries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Public,
                                        contentDescription = null,
                                        tint = BurnishedGold,
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Text(
                                        text = if (strings.isPersian) "هنوز مسابقه‌ای ثبت نشده" else "No Online Rankings Yet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = if (strings.isPersian) {
                                            "اولین مسابقه آنلاین خود را در هر یک از بازی‌ها تمام کنید تا در صدر جدول ثبت شوید!"
                                        } else {
                                            "Complete an online match in any GuildHall game to claim the #1 spot!"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                item(key = "podium_header") {
                                    LeaderboardPodium(
                                        topThree = entries.take(3),
                                        filter = selectedFilter,
                                        onPlayerClick = { uid ->
                                            haptics.cardTap()
                                            onOpenPlayerProfile(uid)
                                        },
                                    )
                                }

                                val rest = entries.drop(3)
                                itemsIndexed(rest, key = { _, item -> item.uid }) { idx, entry ->
                                    val rank = idx + 4
                                    LeaderboardRowCard(
                                        rank = rank,
                                        entry = entry,
                                        filter = selectedFilter,
                                        isCurrentUser = entry.uid == currentUid,
                                        onClick = {
                                            haptics.cardTap()
                                            onOpenPlayerProfile(entry.uid)
                                        },
                                    )
                                }

                                item(key = "bottom_spacer") {
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }

                        // 4. Sticky "Your Rank" Summary Bar
                        YourRankStickyBar(
                            rank = if (myRankIdx >= 0) myRankIdx + 1 else null,
                            entry = myLeaderboardEntry,
                            filter = selectedFilter,
                            onOpenMyProfile = {
                                if (!currentUid.isNullOrBlank()) {
                                    haptics.cardTap()
                                    onOpenPlayerProfile(currentUid)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardHeroHeader(
    isSignedIn: Boolean,
    onRefresh: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HubPalette.Mahogany_FF1D1412, HubPalette.Mahogany_FF331815, HubPalette.Mahogany_FF471C17)
                )
            )
            .statusBarsPadding(),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawLine(
                color = BurnishedGoldBright.copy(alpha = 0.25f),
                start = Offset(0f, size.height - 2.dp.toPx()),
                end = Offset(size.width, size.height - 2.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LacquerRed,
                border = BorderStroke(1.5.dp, BurnishedGoldBright),
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Leaderboard,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (strings.isPersian) "جدول رده‌بندی جهانی" else "Global Leaderboard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryCardSurface,
                )
                Text(
                    text = if (strings.isPersian) "برترین بازیکنان آنلاین بر اساس برد و امتیاز" else "Top Online Champions by Wins & Points",
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryCardSurface.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isSignedIn) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("leaderboard_refresh_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = if (strings.isPersian) "بروزرسانی" else "Refresh",
                        tint = BurnishedGoldBright,
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaderboardPodium(
    topThree: List<LeaderboardEntry>,
    filter: LeaderboardGameFilter,
    onPlayerClick: (String) -> Unit,
) {
    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (second != null) {
            PodiumSlotCard(
                rank = 2,
                entry = second,
                filter = filter,
                medalColor = HubPalette.Stone_FFC8D0D8,
                elevated = false,
                onClick = { onPlayerClick(second.uid) },
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }

        if (first != null) {
            PodiumSlotCard(
                rank = 1,
                entry = first,
                filter = filter,
                medalColor = BurnishedGoldBright,
                elevated = true,
                onClick = { onPlayerClick(first.uid) },
                modifier = Modifier.weight(1.15f),
            )
        }

        if (third != null) {
            PodiumSlotCard(
                rank = 3,
                entry = third,
                filter = filter,
                medalColor = HubPalette.Amber_FFCD8B52,
                elevated = false,
                onClick = { onPlayerClick(third.uid) },
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodiumSlotCard(
    rank: Int,
    entry: LeaderboardEntry,
    filter: LeaderboardGameFilter,
    medalColor: Color,
    elevated: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val wins = entry.winsFor(filter)
    val pts = entry.pointsFor(filter)
    val pedestalHeight = when (rank) {
        1 -> 44.dp
        2 -> 28.dp
        else -> 18.dp
    }
    val pedestalGradient = when (rank) {
        1 -> listOf(HubPalette.Crimson_FF7A1715, HubPalette.Mahogany_FF2E110E)
        2 -> listOf(HubPalette.Navy_FF47505A, HubPalette.Navy_FF23282E)
        else -> listOf(HubPalette.Amber_FF5D3A21, HubPalette.Amber_FF29180D)
    }

    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 14.dp, bottomEnd = 14.dp),
        containerColor = if (elevated) HubPalette.Mahogany_FF2B1613 else HubPalette.Mahogany_FF211715,
        borderBrush = Brush.verticalGradient(
            colors = listOf(medalColor, medalColor.copy(alpha = 0.45f))
        ),
        borderWidth = if (elevated) 2.dp else 1.3.dp,
        elevation = if (elevated) 10.dp else 5.dp,
        modifier = modifier.testTag("leaderboard_podium_$rank"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (elevated) {
                GildedCornerOrnamentCanvas(
                    modifier = Modifier.matchParentSize(),
                    color = BurnishedGoldBright.copy(alpha = 0.55f),
                    inset = 6.dp,
                    armLength = 9.dp,
                    strokeWidth = 1.2.dp,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (elevated) 12.dp else 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (elevated) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box(contentAlignment = Alignment.Center) {
                        if (elevated) {
                            Canvas(modifier = Modifier.size(66.dp)) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            BurnishedGoldBright.copy(alpha = 0.34f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                            }
                        }
                        PixelAvatarMedallion(
                            avatarId = entry.avatarId,
                            ringColor = medalColor,
                            size = if (elevated) 54.dp else 44.dp,
                            isActive = elevated,
                        )
                    }
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${strings.digits(wins)}W · ${strings.digits(pts)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = medalColor,
                        maxLines = 1,
                    )
                }

                // Sculpted 3-tier Championship Pedestal Base
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pedestalHeight)
                        .background(Brush.verticalGradient(pedestalGradient))
                        .border(
                            width = 0.8.dp,
                            color = medalColor.copy(alpha = 0.55f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "#${strings.digits(rank)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontFeatureSettings = "tnum",
                        ),
                        color = medalColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    filter: LeaderboardGameFilter,
    isCurrentUser: Boolean,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val wins = entry.winsFor(filter)
    val matches = entry.matchesFor(filter)
    val winRate = if (matches > 0) (wins * 100) / matches else 0
    val pts = entry.pointsFor(filter)

    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        containerColor = if (isCurrentUser) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else if (isDark) {
            HubPalette.Mahogany_FF251A17
        } else {
            IvoryCardSurface
        },
        borderBrush = Brush.horizontalGradient(
            colors = if (isCurrentUser) {
                listOf(BurnishedGoldBright, BurnishedGold)
            } else {
                listOf(BurnishedGold.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
        ),
        borderWidth = if (isCurrentUser) 1.5.dp else 1.dp,
        elevation = if (isCurrentUser) 5.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_row_${entry.uid}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.width(36.dp),
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "#${strings.digits(rank)}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            PixelAvatarMedallion(
                avatarId = entry.avatarId,
                ringColor = if (isCurrentUser) BurnishedGold else MaterialTheme.colorScheme.outline,
                size = 42.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${strings.digits(wins)}W / ${strings.digits(matches)}G · ${strings.digits(winRate)}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    GlowingBrassProgressBar(
                        progress = winRate / 100f,
                        height = 5.dp,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        fillStart = ImperialJade,
                        fillEnd = BurnishedGoldBright,
                        modifier = Modifier.width(52.dp),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = MahoganyInk,
                border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
            ) {
                Text(
                    text = "${strings.digits(pts)} ${strings.ptsUnit}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = BurnishedGoldBright,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun YourRankStickyBar(
    rank: Int?,
    entry: LeaderboardEntry?,
    filter: LeaderboardGameFilter,
    onOpenMyProfile: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        color = MahoganyInk,
        border = BorderStroke(1.2.dp, BurnishedGoldBright),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenMyProfile)
            .testTag("leaderboard_your_rank_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BurnishedGoldBright,
            ) {
                Text(
                    text = if (rank != null) "#${strings.digits(rank)}" else "—",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = MahoganyInk,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isPersian) "رتبه شما" else "Your Standing",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface,
                )
                Text(
                    text = if (entry != null) {
                        "${strings.digits(entry.winsFor(filter))}W · ${strings.digits(entry.pointsFor(filter))} pts"
                    } else if (strings.isPersian) {
                        "برای ثبت رتبه یک بازی آنلاین انجام دهید"
                    } else {
                        "Play an online match to get ranked"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnishedGoldBright,
                )
            }
            Text(
                text = if (strings.isPersian) "پروفایل" else "Profile",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = HubPalette.Emerald_FF7AF0C5,
            )
        }
    }
}
