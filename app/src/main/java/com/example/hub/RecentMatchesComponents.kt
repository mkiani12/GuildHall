package com.example.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.registry.GameCatalog
import com.example.core.storage.room.LocalMatchHistoryEntity
import com.example.core.storage.room.LocalProfileEntity
import com.example.core.theme.AppThemeMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import java.text.DateFormat
import java.util.Date

/**
 * Compact gilded lacquer pill for cycling global theme mode:
 * Auto (Match Device) -> Dark -> Light -> Auto.
 */
@Composable
fun ThemeModeTogglePill(
    themeMode: AppThemeMode,
    onCycleThemeMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val (icon, label) = when (themeMode) {
        AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto to strings.themeAutoLabel
        AppThemeMode.DARK -> Icons.Default.DarkMode to strings.themeDarkLabel
        AppThemeMode.LIGHT -> Icons.Default.LightMode to strings.themeLightLabel
    }

    Surface(
        onClick = onCycleThemeMode,
        shape = RoundedCornerShape(20.dp),
        color = MahoganyInk.copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, BurnishedGold),
        modifier = modifier.testTag("theme_mode_toggle_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = strings.themeToggleContentDescription,
                tint = BurnishedGoldBright,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = IvoryCardSurface,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * 3-option segmented appearance selector (Auto / Light / Dark) for Profile & Settings studio.
 */
@Composable
fun ThemeModeSelectorRow(
    selectedMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val options = listOf(
        Triple(AppThemeMode.SYSTEM, Icons.Default.BrightnessAuto, strings.themeAutoLabel),
        Triple(AppThemeMode.LIGHT, Icons.Default.LightMode, strings.themeLightLabel),
        Triple(AppThemeMode.DARK, Icons.Default.DarkMode, strings.themeDarkLabel),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = strings.themeModeLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { (mode, icon, label) ->
                val active = mode == selectedMode
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onSelectMode(mode)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) BurnishedGoldBright else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("theme_mode_option_${mode.storageKey.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (active) IvoryCardSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (active) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Offline-first Recent Match History card backed by Room SQLite.
 * Always accessible on the Home Hub even with zero network connectivity.
 */
@Composable
fun RecentMatchesDashboardCard(
    localProfile: LocalProfileEntity?,
    recentMatches: List<LocalMatchHistoryEntity>,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val previewItems = remember(recentMatches) { recentMatches.take(3) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.3.dp, BurnishedGold.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recent_matches_dashboard_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = strings.recentMatchesTitle,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.recentMatchesTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.OfflinePin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = strings.offlineSavedBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                if (recentMatches.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            haptics.cardTap()
                            onViewAllClick()
                        },
                        modifier = Modifier.testTag("recent_matches_view_all_btn"),
                    ) {
                        Text(
                            text = "${strings.viewAllMatchesButton} (${strings.digits(recentMatches.size)})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Offline Career Stats Strip (cached in Room LocalProfileEntity)
            if (localProfile != null && (localProfile.matchesPlayed > 0 || localProfile.bestCash > 0)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OfflineStatPill(
                        label = strings.statsMatchesLabel,
                        value = strings.digits(localProfile.matchesPlayed),
                        modifier = Modifier.weight(1f),
                    )
                    OfflineStatPill(
                        label = strings.statsWinsLabel,
                        value = strings.digits(localProfile.totalWins),
                        modifier = Modifier.weight(1f),
                    )
                    OfflineStatPill(
                        label = strings.careerBestCashLabel,
                        value = strings.formatShortUsd(localProfile.bestCash),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (previewItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = strings.noRecentMatchesTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = strings.noRecentMatchesBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                previewItems.forEach { record ->
                    LocalMatchHistoryRow(record = record)
                }
            }
        }
    }
}

/**
 * Full scrollable Room-backed Recent Match History dialog accessible offline.
 */
@Composable
fun RecentMatchesDialog(
    localProfile: LocalProfileEntity?,
    matches: List<LocalMatchHistoryEntity>,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, BurnishedGold),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 680.dp)
                .testTag("recent_matches_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Mahogany header
                Surface(
                    color = MahoganyInk,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(26.dp),
                            )
                            Column {
                                Text(
                                    text = strings.recentMatchesTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = IvoryCardSurface,
                                )
                                Text(
                                    text = strings.recentMatchesSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BurnishedGoldBright,
                                    maxLines = 2,
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_recent_matches_dialog_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.closeLabel,
                                tint = IvoryCardSurface,
                            )
                        }
                    }
                }

                if (localProfile != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OfflineStatPill(
                            label = strings.statsMatchesLabel,
                            value = strings.digits(localProfile.matchesPlayed),
                            modifier = Modifier.weight(1f),
                        )
                        OfflineStatPill(
                            label = strings.statsWinsLabel,
                            value = strings.digits(localProfile.totalWins),
                            modifier = Modifier.weight(1f),
                        )
                        OfflineStatPill(
                            label = strings.careerBestCashLabel,
                            value = strings.formatShortUsd(localProfile.bestCash),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (matches.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = strings.noRecentMatchesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.noRecentMatchesBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        matches.forEach { rec ->
                            LocalMatchHistoryRow(record = rec)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (matches.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onClearHistory()
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("clear_local_history_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(strings.clearHistoryButton, color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(strings.closeLabel, color = IvoryCardSurface)
                    }
                }
            }
        }
    }
}

@Composable
fun LocalMatchHistoryRow(
    record: LocalMatchHistoryEntity,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val game = remember(record.gameId) { GameCatalog.gameById(record.gameId) ?: GameCatalog.defaultGame() }
    val modeLabel = when (record.mode.uppercase()) {
        "NEARBY_LOCAL" -> strings.modeLabelNearbyLocal
        "ONLINE" -> strings.modeLabelOnline
        else -> strings.modeLabelPassAndPlay
    }
    val dateLabel = remember(record.playedAtEpochMs) {
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(record.playedAtEpochMs))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (record.rank == 1) 1.3.dp else 1.dp,
            color = if (record.rank == 1) BurnishedGold else MaterialTheme.colorScheme.outline,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("local_match_row_${record.matchKey}"),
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
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.2.dp, BurnishedGold, RoundedCornerShape(10.dp)),
            ) {
                com.example.core.ui.AsyncDrawableImage(
                    resId = game.iconRes,
                    contentDescription = game.title(strings.isPersian),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    targetWidthDp = 42.dp,
                    targetHeightDp = 42.dp,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "#${strings.digits(record.rank)}/${strings.digits(record.playerCount)} · ${strings.winnerLabel}: ${record.winnerName}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (record.syncedFromCloud) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = strings.cachedCloudBadge,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = strings.matchHistorySubtext(record.gameId, record.completedBusinesses),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = strings.matchHistoryScoreHeadline(record.gameId, record.completedBusinesses, record.finalCash),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun OfflineStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
