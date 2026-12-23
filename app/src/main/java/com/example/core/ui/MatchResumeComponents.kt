package com.example.core.ui

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk

/**
 * Bilingual dialog presented when starting a local game that already has an unfinished saved match,
 * letting the player explicitly choose between resuming progress or starting fresh.
 */
@Composable
fun ResumeOrRestartMatchDialog(
    gameTitle: String,
    summary: SavedLocalMatchSummary,
    isPersian: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val progressText = if (isPersian) summary.progressFa else summary.progressEn
    val rosterText = summary.playerNames.filter { it.isNotBlank() }.joinToString(if (isPersian) "، " else ", ")

    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGoldBright),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .testTag("resume_or_restart_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ImperialJade.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ImperialJade),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = ImperialJade,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPersian) "ادامه بازی ناتمام؟" else "Unfinished Match Found",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = gameTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (progressText.isNotBlank()) {
                            Text(
                                text = progressText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (rosterText.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (isPersian) {
                                        "${strings.digits(summary.playerCount)} بازیکن: $rosterText"
                                    } else {
                                        "${summary.playerCount} Players: $rosterText"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (isPersian) {
                        "می‌توانید بازی قبلی را دقیقاً از همان لحظه ادامه دهید یا با شروع بازی جدید، ذخیره قبلی را پاک کنید."
                    } else {
                        "You can resume right where you left off, or start a fresh match (which replaces the saved match)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = {
                        haptics.cardTap()
                        onResume()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialJade,
                        contentColor = IvoryCardSurface,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("resume_saved_match_btn"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isPersian) "ادامه بازی قبلی" else "Resume Match",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onRestart()
                    },
                    border = BorderStroke(1.3.dp, LacquerRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("restart_new_match_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = LacquerRed,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isPersian) "شروع بازی جدید" else "Start New Match",
                        color = LacquerRed,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cancel_resume_dialog_btn"),
                    ) {
                        Text(
                            text = if (isPersian) "انصراف" else "Cancel",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact gilded banner displayed inside [GameLauncherScreen] when an unfinished saved local match
 * exists for the current title.
 */
@Composable
fun SavedLocalMatchBannerCard(
    summary: SavedLocalMatchSummary,
    gameTitle: String,
    isPersian: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val progressText = if (isPersian) summary.progressFa else summary.progressEn
    val shape = RoundedCornerShape(18.dp)

    Surface(
        shape = shape,
        color = MahoganyInk,
        border = BorderStroke(1.4.dp, BurnishedGoldBright),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("saved_local_match_banner_${summary.gameId}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(HubPalette.Mahogany_FF2B1814, HubPalette.Mahogany_FF1D110F),
                    ),
                ),
        ) {
            GildedCornerOrnamentCanvas(
                modifier = Modifier.matchParentSize(),
                color = BurnishedGoldBright.copy(alpha = 0.42f),
                inset = 8.dp,
                armLength = 10.dp,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiveBeaconDot(color = HubPalette.Teal_FF6CE5BE, size = 8.dp)
                    Text(
                        text = if (isPersian) "بازی ذخیره شده آماده ادامه" else "Saved Local Match In Progress",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HubPalette.Jade_FF284D3D,
                        border = BorderStroke(1.dp, HubPalette.Teal_FF6CE5BE.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = "${strings.digits(summary.playerCount)} ${strings.playersUnit}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                Text(
                    text = if (progressText.isNotBlank()) "$gameTitle · $progressText" else gameTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            haptics.cardTap()
                            onResume()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialJade,
                            contentColor = IvoryCardSurface,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("saved_match_resume_${summary.gameId}"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isPersian) "ادامه بازی" else "Resume",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onRestart()
                        },
                        border = BorderStroke(1.2.dp, BurnishedGoldBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("saved_match_restart_${summary.gameId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isPersian) "شروع جدید" else "Restart",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gilded Home Hub card listing all unfinished local/pass-and-play/solo matches so players can
 * resume or restart any saved match in one tap straight from GuildHall Home.
 */
@Composable
fun HomeResumeLocalMatchesBanner(
    matches: List<SavedLocalMatchSummary>,
    onResumeMatch: (gameId: String) -> Unit,
    onRestartMatch: (gameId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (matches.isEmpty()) return
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(HubPalette.Jade_FF1F2A24, HubPalette.Jade_FF151917),
                ),
            )
            .border(1.5.dp, BurnishedGoldBright, shape)
            .testTag("home_resume_local_banner"),
    ) {
        GildedCornerOrnamentCanvas(
            modifier = Modifier.matchParentSize(),
            color = BurnishedGoldBright.copy(alpha = 0.45f),
            inset = 8.dp,
            armLength = 10.dp,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiveBeaconDot(color = HubPalette.Teal_FF6CE5BE, size = 8.dp)
                    Text(
                        text = if (strings.isPersian) "ادامه بازی‌های آفلاین" else "Resume Saved Local Matches",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ImperialJade,
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                ) {
                    Text(
                        text = strings.digits(matches.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            matches.forEach { summary ->
                val gameDesc = GameCatalog.gameById(summary.gameId) ?: GameCatalog.defaultGame()
                val progressText = if (strings.isPersian) summary.progressFa else summary.progressEn
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HubPalette.Jade_FF1C231F,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncDrawableImage(
                            resId = gameDesc.iconRes,
                            contentDescription = gameDesc.title(strings.isPersian),
                            contentScale = ContentScale.Crop,
                            targetWidthDp = 42.dp,
                            targetHeightDp = 42.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.2.dp, BurnishedGoldBright, RoundedCornerShape(10.dp)),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = gameDesc.title(strings.isPersian),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = progressText,
                                style = MaterialTheme.typography.labelSmall,
                                color = BurnishedGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onRestartMatch(summary.gameId)
                            },
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_restart_local_${summary.gameId}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = if (strings.isPersian) "شروع جدید" else "Restart",
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Button(
                            onClick = {
                                haptics.cardTap()
                                onResumeMatch(summary.gameId)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ImperialJade,
                                contentColor = IvoryCardSurface,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_resume_local_${summary.gameId}"),
                        ) {
                            Text(
                                text = if (strings.isPersian) "ادامه" else "Resume",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Responsive recovery overlay shown whenever a match workspace opens or restores after background
 * process death while its in-memory game state is `null`, guaranteeing players never get stranded
 * on an endless loading spinner or blank screen.
 */
@Composable
fun MatchRecoveryOverlay(
    gameId: String,
    gameTitle: String,
    savedLocalMatch: SavedLocalMatchSummary?,
    isReconnectingOnline: Boolean,
    isPersian: Boolean,
    onResumeSavedMatch: () -> Unit,
    onRestartNewMatch: () -> Unit,
    onExitToHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    val strings = LocalAppStrings.current
    val progressText = savedLocalMatch?.let { if (isPersian) it.progressFa else it.progressEn }.orEmpty()

    TabletopAtmosphereBackground(
        modifier = modifier
            .fillMaxSize()
            .testTag("match_recovery_overlay"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isDark) HubPalette.AlphaF5Mahogany_F5211310 else IvoryCardSurface,
                border = BorderStroke(1.6.dp, BurnishedGoldBright),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = gameTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )

                    when {
                        isReconnectingOnline -> {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(38.dp),
                            )
                            Text(
                                text = if (isPersian) "در حال اتصال مجدد به بازی آنلاین..." else "Reconnecting to online match...",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (isPersian) {
                                    "در صورت طولانی شدن، می‌توانید به منوی اصلی برگردید."
                                } else {
                                    "If connection takes too long, you can return to GuildHall Home at any time."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }

                        savedLocalMatch != null -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = if (isPersian) "بازی ذخیره‌شده بازیابی شد" else "Saved Match Ready to Resume",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ImperialJade,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (progressText.isNotBlank()) {
                                        Text(
                                            text = progressText,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                    Text(
                                        text = if (isPersian) {
                                            "${strings.digits(savedLocalMatch.playerCount)} بازیکن"
                                        } else {
                                            "${savedLocalMatch.playerCount} Players"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onResumeSavedMatch()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ImperialJade,
                                    contentColor = IvoryCardSurface,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("recovery_resume_btn"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isPersian) "ادامه بازی" else "Resume Match",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onRestartNewMatch()
                                },
                                border = BorderStroke(1.2.dp, LacquerRed),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("recovery_restart_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    tint = LacquerRed,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isPersian) "شروع بازی جدید" else "Restart Fresh",
                                    color = LacquerRed,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = if (isPersian) "نشست این بازی دیگر فعال نیست" else "Match session is no longer active",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (isPersian) {
                                    "پس از خروج از برنامه، وضعیت این میز بازی در حافظه باقی نمانده است. می‌توانید بازی جدیدی شروع کنید یا به خانه برگردید."
                                } else {
                                    "After leaving the app in the background, this table session expired. Start a fresh match or return to GuildHall Home."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )

                            BeveledLacquerCtaButton(
                                onClick = {
                                    haptics.cardTap()
                                    onRestartNewMatch()
                                },
                                cornerRadius = 14.dp,
                                contentPaddingVertical = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("recovery_restart_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isPersian) "شروع بازی جدید" else "Start New Match",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                    ),
                                    color = IvoryCardSurface,
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onExitToHub()
                        },
                        border = BorderStroke(1.2.dp, BurnishedGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("recovery_hub_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isPersian) "بازگشت به منوی اصلی" else "Return to Hub",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
