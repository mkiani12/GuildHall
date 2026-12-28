package com.example.games.hokm.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HokmPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.ShelemPalette
import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.model.HokmRoundSummary
import com.example.games.hokm.model.HokmTrumpMode
import com.example.games.hokm.stats.HokmCareerStats
import com.example.games.hokm.stats.HokmMatchRecord
import java.text.DateFormat
import java.util.Date

@Composable
fun HokmCareerHeroCard(
    displayName: String,
    stats: HokmCareerStats,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val isFa = strings.isPersian
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.6.dp, BurnishedGoldBright),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hokm_stats_hero_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            HokmPalette.SapphireCarpetBase,
                            HokmPalette.SeatCardActive,
                            HokmPalette.SapphireCarpetBase,
                        ),
                    ),
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HokmWinRateGauge(
                    winRatePercent = stats.matchWinRatePercent,
                    strings = strings,
                    modifier = Modifier.size(92.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.example.core.ui.AsyncDrawableImage(
                            resId = R.drawable.img_hokm_icon_royal,
                            contentDescription = if (isFa) "حُکم" else "Hokm",
                            contentScale = ContentScale.Crop,
                            targetWidthDp = 28.dp,
                            targetHeightDp = 28.dp,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, BurnishedGoldBright, RoundedCornerShape(8.dp)),
                        )
                        Text(
                            text = displayName.ifBlank { strings.guildPlayerFallback },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HokmPalette.HudPillChip,
                        border = BorderStroke(1.dp, HokmPalette.HakemCrownGold.copy(alpha = 0.75f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = HokmPalette.HakemCrownGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isFa) stats.rankTitleFa else stats.rankTitleEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = HokmPalette.HakemCrownGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = if (isFa) {
                            "${strings.digits(stats.matchesWon)} برد · ${strings.digits(stats.matchesLost)} باخت (${strings.digits(stats.matchesPlayed)} بازی)"
                        } else {
                            "${stats.matchesWon}W – ${stats.matchesLost}L (${stats.matchesPlayed} Matches)"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryCardSurface.copy(alpha = 0.88f),
                    )
                }
            }

            // Streaks & Recent Form Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HokmHeroMiniPill(
                    label = if (isFa) "نوار برد فعلی" else "Win Streak",
                    value = strings.digits(stats.currentWinStreak),
                    accent = HokmPalette.TeamAGold,
                    modifier = Modifier.weight(1f),
                )
                HokmHeroMiniPill(
                    label = if (isFa) "بهترین نوار" else "Best Streak",
                    value = strings.digits(stats.bestWinStreak),
                    accent = HokmPalette.PartnerTeal,
                    modifier = Modifier.weight(1f),
                )
                HokmHeroMiniPill(
                    label = if (isFa) "حکم محبوب" else "Favorite",
                    value = stats.favoriteTrump?.let {
                        if (isFa) "${it.symbol} ${it.titleFa}" else "${it.symbol} ${it.titleEn}"
                    } ?: "—",
                    accent = HokmPalette.SarasCyan,
                    modifier = Modifier.weight(1.15f),
                )
            }

            if (stats.recentForm.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isFa) "فرم اخیر" else "Recent Form",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface.copy(alpha = 0.78f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        stats.recentForm.forEach { won ->
                            Surface(
                                shape = CircleShape,
                                color = if (won) HokmPalette.PartnerTeal else HokmPalette.HakemKotiCrimsonAccent,
                                modifier = Modifier.size(18.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (won) {
                                            if (isFa) "ب" else "W"
                                        } else {
                                            if (isFa) "ش" else "L"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = HokmPalette.SapphireCarpetBase,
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

@Composable
private fun HokmWinRateGauge(
    winRatePercent: Int,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val clamped = winRatePercent.coerceIn(0, 100)
    val trackColor = HokmPalette.HudPillChip
    val arcStart = BurnishedGold
    val arcEnd = HokmPalette.HakemCrownGold

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = size.minDimension * 0.11f
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (clamped > 0) {
                drawArc(
                    brush = Brush.sweepGradient(colors = listOf(arcStart, arcEnd, arcStart)),
                    startAngle = -90f,
                    sweepAngle = 360f * (clamped / 100f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${strings.digits(clamped)}%",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum",
                ),
                color = HokmPalette.HakemCrownGold,
            )
            Text(
                text = if (strings.isPersian) "برد" else "WIN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                ),
                color = IvoryCardSurface.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun HokmHeroMiniPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = HokmPalette.HudPillDark,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = IvoryCardSurface.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun HokmHonorsShowcaseGrid(
    stats: HokmCareerStats,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val isFa = strings.isPersian
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hokm_stats_honors_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HokmHonorStatTile(
                icon = Icons.Default.AutoAwesome,
                title = if (isFa) "کُت (۷–۰)" else "Kot (7–0)",
                value = strings.digits(stats.kotCount),
                subtitle = if (isFa) "+۲ امتیاز حاکم" else "Hakem +2 Sweeps",
                accent = HokmPalette.KotAmberAccent,
                containerBg = HokmPalette.KotAmberBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hokm_stat_kot_tile"),
            )
            HokmHonorStatTile(
                icon = Icons.Default.LocalFireDepartment,
                title = if (isFa) "حاکم کُتی (۷–۰)" else "Hakem Koti",
                value = strings.digits(stats.hakemKotiCount),
                subtitle = if (isFa) "+۳ امتیاز مدافع" else "Defender +3 Sweeps",
                accent = HokmPalette.HakemKotiCrimsonAccent,
                containerBg = HokmPalette.HakemKotiCrimsonBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hokm_stat_hakem_koti_tile"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HokmHonorStatTile(
                icon = Icons.Default.EmojiEvents,
                title = if (isFa) "بام / پَربام (۱۳–۰)" else "Baam (13–0)",
                value = strings.digits(stats.baamCount),
                subtitle = if (isFa) "برد فوری کل بازی" else "Instant Match Slams",
                accent = HokmPalette.BaamRoyalAccent,
                containerBg = HokmPalette.BaamRoyalBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hokm_stat_baam_tile"),
            )
            HokmHonorStatTile(
                icon = Icons.Default.MilitaryTech,
                title = if (isFa) "موفقیت حاکمی" else "Hakem Win Rate",
                value = "${strings.digits(stats.hakemSuccessRatePercent)}%",
                subtitle = if (isFa) {
                    "${strings.digits(stats.hakemHandsWon)} از ${strings.digits(stats.timesHakem)} دست"
                } else {
                    "${stats.hakemHandsWon} / ${stats.timesHakem} as Hakem"
                },
                accent = HokmPalette.HakemCrownGold,
                containerBg = HokmPalette.SeatCardActive,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hokm_stat_hakem_rate_tile"),
            )
        }
    }
}

@Composable
private fun HokmHonorStatTile(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    containerBg: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum",
                ),
                color = accent,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = IvoryCardSurface.copy(alpha = 0.76f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HokmMasteryBreakdownCard(
    stats: HokmCareerStats,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val isFa = strings.isPersian
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hokm_stats_mastery_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isFa) "تحلیل دست‌ها، خال حکم و حالت‌های بازی" else "Hands, Tricks & Trump Mastery",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
            )

            HokmRatioBar(
                label = if (isFa) "درصد برد دست‌ها" else "Hands Won",
                percent = stats.handWinRatePercent,
                detail = if (isFa) {
                    "${strings.digits(stats.handsWon)} / ${strings.digits(stats.handsPlayed)}"
                } else {
                    "${stats.handsWon} / ${stats.handsPlayed}"
                },
                accent = ImperialJade,
                strings = strings,
            )

            HokmRatioBar(
                label = if (isFa) "درصد برد دستک‌ها (تریک)" else "Tricks Won",
                percent = stats.trickWinRatePercent,
                detail = if (isFa) {
                    "${strings.digits(stats.tricksWon)} / ${strings.digits(stats.tricksWon + stats.tricksLost)}"
                } else {
                    "${stats.tricksWon} / ${stats.tricksWon + stats.tricksLost}"
                },
                accent = BurnishedGold,
                strings = strings,
            )

            // Secondary specialty pills
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HokmCompactMetricChip(
                    label = if (isFa) "↑ سرس برده" else "↑ Saras Wins",
                    value = strings.digits(stats.sarasHandsWon),
                    accent = HokmPalette.SarasCyan,
                )
                HokmCompactMetricChip(
                    label = if (isFa) "↓ نرس برده" else "↓ Naras Wins",
                    value = strings.digits(stats.narasHandsWon),
                    accent = HokmPalette.NarasRose,
                )
                HokmCompactMetricChip(
                    label = if (isFa) "تلاش بام ناموفق" else "Failed Baam",
                    value = strings.digits(stats.failedBaamCount),
                    accent = BurnishedGold,
                )
                HokmCompactMetricChip(
                    label = if (isFa) "کُت خورده" else "Kot Suffered",
                    value = strings.digits(stats.kotSufferedCount),
                    accent = LacquerRed,
                )
            }

            // Trump Suit Distribution
            val totalTrumpCalls = stats.trumpBreakdown.values.sum()
            if (totalTrumpCalls > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Text(
                    text = if (isFa) "فراوانی خال حکم انتخابی" else "Trump Call Distribution",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HokmTrumpMode.entries.forEach { mode ->
                        val count = stats.trumpBreakdown[mode] ?: 0
                        val isFav = mode == stats.favoriteTrump
                        val accent = when {
                            mode == HokmTrumpMode.SARAS -> HokmPalette.SarasCyan
                            mode == HokmTrumpMode.NARAS -> HokmPalette.NarasRose
                            mode.suit?.isRed == true -> LacquerRed
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isFav) BurnishedGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (isFav) 1.4.dp else 0.8.dp,
                                color = if (isFav) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = mode.symbol,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = accent,
                                )
                                Text(
                                    text = strings.digits(count),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Play Mode Breakdown
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                stats.modeBreakdown.forEach { m ->
                    val modeTitle = when (m.mode) {
                        HokmPlayMode.ONLINE -> strings.modeLabelOnline
                        HokmPlayMode.NEARBY -> strings.modeLabelNearbyLocal
                        HokmPlayMode.PASS_AND_PLAY -> strings.modeLabelPassAndPlay
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = modeTitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${strings.digits(m.won)}W / ${strings.digits(m.played)}G",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HokmRatioBar(
    label: String,
    percent: Int,
    detail: String,
    accent: Color,
    strings: AppStrings,
) {
    val clamped = percent.coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$detail (${strings.digits(clamped)}%)",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = accent,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (clamped / 100f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent),
            )
        }
    }
}

@Composable
private fun HokmCompactMetricChip(
    label: String,
    value: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum",
                ),
                color = accent,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HokmMatchHistoryCard(
    record: HokmMatchRecord,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val isFa = strings.isPersian
    val dateLabel = remember(record.playedAtEpochMs) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(record.playedAtEpochMs))
    }
    val modeLabel = when (record.mode) {
        HokmPlayMode.ONLINE -> strings.modeLabelOnline
        HokmPlayMode.NEARBY -> strings.modeLabelNearbyLocal
        HokmPlayMode.PASS_AND_PLAY -> strings.modeLabelPassAndPlay
    }
    val borderAccent = when {
        record.baamWins > 0 -> HokmPalette.BaamRoyalAccent
        record.wonMatch -> ImperialJade
        else -> MaterialTheme.colorScheme.outline
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (record.wonMatch) 1.4.dp else 1.dp, borderAccent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggleExpand)
            .testTag("hokm_history_card_${record.matchId}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top Row: Win/Loss pill + Score + Expand Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (record.wonMatch) ImperialJade.copy(alpha = 0.18f) else LacquerRed.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, if (record.wonMatch) ImperialJade else LacquerRed),
                ) {
                    Text(
                        text = if (record.wonMatch) {
                            if (isFa) "پیروزی" else "VICTORY"
                        } else {
                            if (isFa) "شکست" else "DEFEAT"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = if (record.wonMatch) ImperialJade else LacquerRed,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = "${strings.digits(record.localTeamScore)} – ${strings.digits(record.opponentTeamScore)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = if (isFa) "/ ${strings.digits(record.targetScore)}" else "to ${record.targetScore}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.weight(1f))

                if (record.syncedToCloud) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = strings.cachedCloudBadge,
                        tint = ImperialJade,
                        modifier = Modifier.size(16.dp),
                    )
                }

                if (record.rounds.isNotEmpty()) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isFa) "جزئیات دست‌ها" else "Toggle round details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Roster & Mode line
            val opponentsJoined = record.opponentNames.joinToString(" & ").ifBlank { if (isFa) "حریفان" else "Opponents" }
            val partnerLabel = record.partnerName.ifBlank { if (isFa) "یار" else "Partner" }
            Text(
                text = if (isFa) {
                    "یار: $partnerLabel · مقابل $opponentsJoined"
                } else {
                    "Partner: $partnerLabel · vs $opponentsJoined"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = if (isFa) {
                        "تریک ${strings.digits(record.tricksWon)}–${strings.digits(record.tricksLost)} · دست ${strings.digits(record.handsWon)}/${strings.digits(record.handsPlayed)}"
                    } else {
                        "Tricks ${record.tricksWon}–${record.tricksLost} · Hands ${record.handsWon}/${record.handsPlayed}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            // Honor Badges for this match
            val hasBadges = record.baamWins > 0 || record.hakemKotiWins > 0 || record.kotWins > 0 ||
                record.sarasHandsWon > 0 || record.narasHandsWon > 0 || record.timesHakem > 0
            if (hasBadges) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (record.baamWins > 0) {
                        HokmHistoryBadge(
                            text = if (isFa) "★ بام ۱۳–۰" else "★ BAAM 13–0",
                            bg = HokmPalette.BaamRoyalBg,
                            fg = HokmPalette.BaamRoyalAccent,
                        )
                    }
                    if (record.hakemKotiWins > 0) {
                        HokmHistoryBadge(
                            text = if (isFa) "🔥 حاکم کُتی ×${strings.digits(record.hakemKotiWins)}" else "🔥 HAKEM KOTI ×${record.hakemKotiWins}",
                            bg = HokmPalette.HakemKotiCrimsonBg,
                            fg = HokmPalette.HakemKotiCrimsonAccent,
                        )
                    }
                    if (record.kotWins > 0) {
                        HokmHistoryBadge(
                            text = if (isFa) "⚡ کُت ×${strings.digits(record.kotWins)}" else "⚡ KOT ×${record.kotWins}",
                            bg = HokmPalette.KotAmberBg,
                            fg = HokmPalette.KotAmberAccent,
                        )
                    }
                    if (record.sarasHandsWon > 0) {
                        HokmHistoryBadge(
                            text = if (isFa) "↑ سرس ×${strings.digits(record.sarasHandsWon)}" else "↑ SARAS ×${record.sarasHandsWon}",
                            bg = HokmPalette.HudPillChip,
                            fg = HokmPalette.SarasCyan,
                        )
                    }
                    if (record.narasHandsWon > 0) {
                        HokmHistoryBadge(
                            text = if (isFa) "↓ نرس ×${strings.digits(record.narasHandsWon)}" else "↓ NARAS ×${record.narasHandsWon}",
                            bg = HokmPalette.HudPillChip,
                            fg = HokmPalette.NarasRose,
                        )
                    }
                    if (record.timesHakem > 0) {
                        HokmHistoryBadge(
                            text = if (isFa) {
                                "حاکم ${strings.digits(record.hakemHandsWon)}/${strings.digits(record.timesHakem)}"
                            } else {
                                "Hakem ${record.hakemHandsWon}/${record.timesHakem}"
                            },
                            bg = MaterialTheme.colorScheme.surfaceVariant,
                            fg = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Expandable Round-by-Round Breakdown
            AnimatedVisibility(
                visible = expanded && record.rounds.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("hokm_history_rounds_${record.matchId}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Text(
                        text = if (isFa) "شرح دست‌به‌دست این مسابقه" else "Round-by-Round Breakdown",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    record.rounds.forEach { round ->
                        HokmRoundLedgerMiniRow(round = round, strings = strings)
                    }
                }
            }
        }
    }
}

@Composable
private fun HokmHistoryBadge(
    text: String,
    bg: Color,
    fg: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(0.9.dp, fg.copy(alpha = 0.7f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black),
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun HokmRoundLedgerMiniRow(
    round: HokmRoundSummary,
    strings: AppStrings,
) {
    val isFa = strings.isPersian
    val outcomeLabel = when (round.outcome) {
        HokmHandOutcome.BAAM -> if (isFa) "بام ۱۳–۰" else "Baam 13–0"
        HokmHandOutcome.PAR_BAAM -> if (isFa) "پَربام ۱۳–۰" else "Par-Baam 13–0"
        HokmHandOutcome.HAKEM_KOTI -> if (isFa) "حاکم کُتی (+۳)" else "Hakem Koti (+3)"
        HokmHandOutcome.KOT -> if (isFa) "کُت (+۲)" else "Kot (+2)"
        HokmHandOutcome.FAILED_BAAM -> if (isFa) "بام متوقف (+۱)" else "Failed Baam (+1)"
        HokmHandOutcome.NORMAL -> if (isFa) "عادی (+۱)" else "Normal (+1)"
    }
    val trumpAccent = when {
        round.trumpMode == HokmTrumpMode.SARAS -> HokmPalette.SarasCyan
        round.trumpMode == HokmTrumpMode.NARAS -> HokmPalette.NarasRose
        round.trumpMode.suit?.isRed == true -> LacquerRed
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (isFa) "دست ${strings.digits(round.roundNumber)}" else "R${round.roundNumber}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "${round.trumpMode.symbol} ${if (isFa) round.trumpMode.titleFa else round.trumpMode.titleEn}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = trumpAccent,
            )
            Text(
                text = "${strings.digits(round.teamATricks)}–${strings.digits(round.teamBTricks)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = outcomeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = when (round.outcome) {
                    HokmHandOutcome.BAAM, HokmHandOutcome.PAR_BAAM -> BurnishedGold
                    HokmHandOutcome.HAKEM_KOTI -> LacquerRed
                    HokmHandOutcome.KOT -> ShelemPalette.FiligreeGold
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.End,
            )
        }
    }
}
