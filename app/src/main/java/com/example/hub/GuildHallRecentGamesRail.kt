package com.example.hub

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.registry.GameCatalog
import com.example.core.registry.GameDescriptor
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.storage.room.LocalMatchHistoryEntity
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HubPalette
import com.example.core.theme.ImperialJadeLight
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.PressableTabletopCard

/**
 * Aggregated recency model for a game surfaced in the "Recently Played" Jump-Back-In rail.
 */
@Immutable
data class RecentPlayedGameEntry(
    val game: GameDescriptor,
    val lastActiveMs: Long,
    val hasSavedMatch: Boolean = false,
    val hasLiveOnlineRoom: Boolean = false,
    val lastWon: Boolean = false,
)

/**
 * Lightweight local storage recording the last timestamp a player opened each game from GuildHall.
 * Ensures newly opened games surface immediately in "Recently Played" even before a full match finishes.
 */
object GuildRecentGamesPrefs {
    private const val PREFS_NAME = "guildhall_recent_opened_games"

    fun loadOpenedTimestamps(context: Context): Map<String, Long> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.all.mapNotNull { (key, value) ->
            val ts = (value as? Long) ?: return@mapNotNull null
            if (ts > 0L) key to ts else null
        }.toMap()
    }

    fun recordGameOpened(
        context: Context,
        gameId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Map<String, Long> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(gameId, nowMs).apply()
        return loadOpenedTimestamps(context)
    }
}

/**
 * Merges active online rooms, saved local matches, completed match history, and recent launch
 * timestamps into a deduplicated newest-first list for the "Recently Played" rail.
 */
fun buildRecentlyPlayedGames(
    savedLocalMatches: List<SavedLocalMatchSummary>,
    unfinishedOnlineRooms: List<OnlineRoomSummary>,
    matchHistory: List<LocalMatchHistoryEntity>,
    openedTimestamps: Map<String, Long>,
    maxItems: Int = 5,
): List<RecentPlayedGameEntry> {
    data class Accumulator(
        var latestMs: Long = 0L,
        var hasSaved: Boolean = false,
        var hasLiveOnline: Boolean = false,
        var latestFinishedMs: Long = 0L,
        var lastWon: Boolean = false,
    )

    val byGameId = linkedMapOf<String, Accumulator>()
    fun acc(gameId: String): Accumulator = byGameId.getOrPut(gameId) { Accumulator() }

    openedTimestamps.forEach { (gameId, ts) ->
        if (ts > 0L && GameCatalog.gameById(gameId) != null) {
            val a = acc(gameId)
            if (ts > a.latestMs) a.latestMs = ts
        }
    }

    matchHistory.forEach { record ->
        if (GameCatalog.gameById(record.gameId) != null) {
            val a = acc(record.gameId)
            val ts = record.playedAtEpochMs.coerceAtLeast(1L)
            if (ts > a.latestMs) a.latestMs = ts
            if (ts >= a.latestFinishedMs) {
                a.latestFinishedMs = ts
                a.lastWon = record.rank == 1
            }
        }
    }

    savedLocalMatches.forEach { saved ->
        if (GameCatalog.gameById(saved.gameId) != null) {
            val a = acc(saved.gameId)
            a.hasSaved = true
            val ts = saved.savedAtEpochMs.coerceAtLeast(1L)
            if (ts > a.latestMs) a.latestMs = ts
        }
    }

    unfinishedOnlineRooms.forEach { room ->
        if (GameCatalog.gameById(room.gameId) != null) {
            val a = acc(room.gameId)
            a.hasLiveOnline = true
            val ts = room.updatedAt?.toDate()?.time
                ?: room.createdAt?.toDate()?.time
                ?: System.currentTimeMillis()
            if (ts > a.latestMs) a.latestMs = ts
        }
    }

    return byGameId.entries
        .mapNotNull { (gameId, data) ->
            val game = GameCatalog.gameById(gameId) ?: return@mapNotNull null
            RecentPlayedGameEntry(
                game = game,
                lastActiveMs = data.latestMs,
                hasSavedMatch = data.hasSaved,
                hasLiveOnlineRoom = data.hasLiveOnline,
                lastWon = data.lastWon,
            )
        }
        .sortedByDescending { it.lastActiveMs }
        .take(maxItems)
}

/**
 * Compact horizontal "Recently Played" Jump-Back-In rail placed at the top of the library.
 * Keeps the main categorized catalog order predictable (preserving spatial muscle memory)
 * while making your most recent games reachable in a single tap.
 */
@Composable
internal fun GuildRecentlyPlayedRail(
    recentGames: List<RecentPlayedGameEntry>,
    onOpenGame: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (recentGames.isEmpty()) return
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("guildhall_recently_played_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = BurnishedGold,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (strings.isPersian) "بازی‌های اخیر" else "Recently Played",
                style = MaterialTheme.typography.titleSmall.copy(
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
                                BurnishedGold.copy(alpha = 0.36f),
                                Color.Transparent,
                            )
                        )
                    )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            recentGames.forEach { entry ->
                RecentGameQuickCard(
                    entry = entry,
                    onClick = { onOpenGame(entry.game.gameId) },
                )
            }
        }
    }
}

@Composable
private fun RecentGameQuickCard(
    entry: RecentPlayedGameEntry,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val categoryAccent = Color(entry.game.category.accentHex)
    val statusText = when {
        entry.hasLiveOnlineRoom -> if (strings.isPersian) "اتاق آنلاین باز" else "Live room"
        entry.hasSavedMatch -> if (strings.isPersian) "بازی نیمه‌تمام" else "In progress"
        else -> formatRecentRelativeTime(entry.lastActiveMs, strings.isPersian, strings::digits)
    }

    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        containerColor = MahoganyInk,
        borderBrush = Brush.horizontalGradient(
            colors = listOf(
                BurnishedGoldBright.copy(alpha = 0.78f),
                categoryAccent.copy(alpha = 0.72f),
            )
        ),
        borderWidth = 1.1.dp,
        elevation = 5.dp,
        modifier = Modifier
            .width(196.dp)
            .heightIn(min = 74.dp)
            .testTag("recent_game_card_${entry.game.gameId}"),
    ) {
        AsyncDrawableImage(
            resId = entry.game.bannerRes,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            targetWidthDp = 196.dp,
            targetHeightDp = 74.dp,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to HubPalette.AlphaFAMahogany_FA140A09,
                        0.68f to HubPalette.AlphaD8Mahogany_D8150B0A,
                        1.0f to HubPalette.AlphaA6Mahogany_A6140B0A,
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            AsyncDrawableImage(
                resId = entry.game.iconRes,
                contentDescription = entry.game.title(strings.isPersian),
                contentScale = ContentScale.Crop,
                targetWidthDp = 46.dp,
                targetHeightDp = 46.dp,
                modifier = Modifier
                    .size(46.dp)
                    .shadow(4.dp, RoundedCornerShape(11.dp))
                    .clip(RoundedCornerShape(11.dp))
                    .border(1.3.dp, BurnishedGoldBright, RoundedCornerShape(11.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = entry.game.title(strings.isPersian),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 16.sp,
                    ),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (entry.hasLiveOnlineRoom || entry.hasSavedMatch) {
                        LiveBeaconDot(
                            color = if (entry.hasLiveOnlineRoom) BurnishedGoldBright else ImperialJadeLight,
                            size = 6.dp,
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = when {
                            entry.hasLiveOnlineRoom -> BurnishedGoldBright
                            entry.hasSavedMatch -> HubPalette.Emerald_FF9DF8D6
                            else -> IvoryCardSurface.copy(alpha = 0.74f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = LacquerRed.copy(alpha = 0.90f),
                border = BorderStroke(0.9.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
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

private fun formatRecentRelativeTime(
    timestampMs: Long,
    isPersian: Boolean,
    digits: (Any) -> String,
): String {
    if (timestampMs <= 1L) {
        return if (isPersian) "اخیراً بازی شده" else "Played recently"
    }
    val deltaMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = deltaMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 2L -> if (isPersian) "همین الان" else "Just now"
        minutes < 60L -> if (isPersian) "${digits(minutes)} دقیقه پیش" else "${minutes}m ago"
        hours < 24L -> if (isPersian) "${digits(hours)} ساعت پیش" else "${hours}h ago"
        days == 1L -> if (isPersian) "دیروز" else "Yesterday"
        days < 7L -> if (isPersian) "${digits(days)} روز پیش" else "${days}d ago"
        else -> if (isPersian) "اخیراً بازی شده" else "Played recently"
    }
}
