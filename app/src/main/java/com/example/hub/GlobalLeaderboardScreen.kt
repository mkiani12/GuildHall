package com.example.hub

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
import com.example.core.theme.MahoganyInk
import com.example.games.chinatown.viewmodel.OnlineUiState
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
                            LeaderboardGameFilter.ALL -> if (strings.isPersian) "همه بازی‌ها" else "All Games"
                            LeaderboardGameFilter.RISK -> if (strings.isPersian) "ریسک" else "Risk"
                            LeaderboardGameFilter.CHINATOWN -> if (strings.isPersian) "چایناتاون" else "Chinatown"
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
                                            "اولین بازی آنلاین خود را تمام کنید تا نامتان در صدر جدول ثبت شود!"
                                        } else {
                                            "Complete an online match in Risk or Chinatown to claim the #1 spot!"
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
                    colors = listOf(Color(0xFF1D1412), Color(0xFF331815), Color(0xFF471C17))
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
                medalColor = Color(0xFFC8D0D8),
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
                medalColor = Color(0xFFCD8B52),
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

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (elevated) Color(0xFF2D1915) else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(if (elevated) 2.dp else 1.2.dp, medalColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (elevated) 6.dp else 2.dp),
        modifier = modifier.testTag("leaderboard_podium_$rank"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (elevated) 14.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = medalColor,
                modifier = Modifier.size(24.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#${strings.digits(rank)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = MahoganyInk,
                    )
                }
            }
            PixelAvatarMedallion(
                avatarId = entry.avatarId,
                ringColor = medalColor,
                size = if (elevated) 54.dp else 44.dp,
                isActive = elevated,
            )
            Text(
                text = entry.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (elevated) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "${strings.digits(wins)}W · ${strings.digits(pts)} pts",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (elevated) BurnishedGoldBright else MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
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
    val wins = entry.winsFor(filter)
    val matches = entry.matchesFor(filter)
    val winRate = if (matches > 0) (wins * 100) / matches else 0
    val pts = entry.pointsFor(filter)

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentUser) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            width = if (isCurrentUser) 1.5.dp else 1.dp,
            color = if (isCurrentUser) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        ),
        shape = RoundedCornerShape(14.dp),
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
            Box(
                modifier = Modifier.width(30.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "#${strings.digits(rank)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            PixelAvatarMedallion(
                avatarId = entry.avatarId,
                ringColor = if (isCurrentUser) BurnishedGold else MaterialTheme.colorScheme.outline,
                size = 40.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.digits(wins)}W / ${strings.digits(matches)}G · ${strings.digits(winRate)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = "${strings.digits(pts)} pts",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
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
                color = Color(0xFF7AF0C5),
            )
        }
    }
}
