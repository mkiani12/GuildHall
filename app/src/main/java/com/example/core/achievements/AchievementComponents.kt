package com.example.core.achievements

import com.example.core.theme.HubPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.registry.GameCatalog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun achievementIcon(id: AchievementId): ImageVector = when (id) {
    AchievementId.FIRST_MONOPOLY -> Icons.Default.WorkspacePremium
    AchievementId.BIG_SPENDER -> Icons.Default.AttachMoney
    AchievementId.MASTER_TRADER -> Icons.Default.Handshake
    AchievementId.GRAND_RESTAURATEUR -> Icons.Default.Restaurant
    AchievementId.MOTT_STREET_TYCOON -> Icons.Default.EmojiEvents
    AchievementId.EMPIRE_ARCHITECT -> Icons.Default.Domain
    AchievementId.BLOCK_BARON -> Icons.Default.GridView
    AchievementId.FIRST_VICTORY -> Icons.Default.MilitaryTech
    AchievementId.HIGH_ROLLER_YEAR -> Icons.AutoMirrored.Filled.TrendingUp
    AchievementId.VETERAN_MERCHANT -> Icons.Default.AutoAwesome
    AchievementId.RISK_FIRST_CONQUEST -> Icons.Default.Flag
    AchievementId.RISK_CONTINENT_MARSHAL -> Icons.Default.Public
    AchievementId.RISK_CARD_STRATEGIST -> Icons.Default.Style
    AchievementId.RISK_BLITZ_COMMANDER -> Icons.Default.Bolt
    AchievementId.RISK_GLOBAL_VICTOR -> Icons.Default.EmojiEvents
    AchievementId.MARS_FIRST_MISSION -> Icons.Default.Public
    AchievementId.MARS_TERRAFORM_MASTER -> Icons.Default.AutoAwesome
    AchievementId.MARS_SOLO_CONQUEROR -> Icons.Default.MilitaryTech
    AchievementId.MARS_MILESTONE_HUNTER -> Icons.Default.WorkspacePremium
    AchievementId.MARS_VP_CENTURY -> Icons.Default.EmojiEvents
    AchievementId.DOW_FIRST_SURVIVAL -> Icons.Default.Flag
    AchievementId.DOW_COLONY_GUARDIAN -> Icons.Default.WorkspacePremium
    AchievementId.DOW_BETRAYER_VICTORY -> Icons.Default.Bolt
    AchievementId.DOW_ZOMBIE_SLAYER -> Icons.Default.MilitaryTech
    AchievementId.DOW_EXILE_JUSTICE -> Icons.Default.EmojiEvents
    AchievementId.SHELEM_FIRST_VICTORY -> Icons.Default.Style
    AchievementId.SHELEM_GRAND_SLAM -> Icons.Default.EmojiEvents
    AchievementId.SHELEM_TRIPLE_THREAT -> Icons.Default.MilitaryTech
    AchievementId.SHELEM_BARCODE_BARON -> Icons.Default.AutoAwesome
    AchievementId.SHELEM_SHARK_DEFENDER -> Icons.Default.WorkspacePremium
    AchievementId.HOKM_FIRST_VICTORY -> Icons.Default.Style
    AchievementId.HOKM_KOT_MASTER -> Icons.Default.MilitaryTech
    AchievementId.HOKM_HAKEM_KOTI_LEGEND -> Icons.Default.WorkspacePremium
    AchievementId.HOKM_BAAM_GRAND_SLAM -> Icons.Default.EmojiEvents
    AchievementId.HOKM_NO_TRUMP_TACTICIAN -> Icons.Default.AutoAwesome
    AchievementId.HEARTS_FIRST_VICTORY -> Icons.Default.Style
    AchievementId.HEARTS_CLEAN_SLATE -> Icons.Default.CheckCircle
    AchievementId.HEARTS_QUEEN_DODGER -> Icons.Default.MilitaryTech
    AchievementId.HEARTS_SHOOT_THE_MOON -> Icons.Default.EmojiEvents
    AchievementId.HEARTS_DIAMOND_OMNIBUS -> Icons.Default.AutoAwesome
    AchievementId.HAFT_KHABIS_FIRST_VICTORY -> Icons.Default.Style
    AchievementId.HAFT_KHABIS_EVIL_SEVEN_CHAIN -> Icons.Default.Bolt
    AchievementId.HAFT_KHABIS_TAK_KART_HUNTER -> Icons.Default.Flag
    AchievementId.HAFT_KHABIS_SURVIVOR -> Icons.Default.WorkspacePremium
    AchievementId.HAFT_KHABIS_ROYAL_FINISHER -> Icons.Default.EmojiEvents
    AchievementId.MONOPOLY_FIRST_VICTORY -> Icons.Default.EmojiEvents
    AchievementId.MONOPOLY_AUCTIONEER -> Icons.Default.Handshake
    AchievementId.MONOPOLY_HOTEL_MAGNATE -> Icons.Default.Domain
    AchievementId.MONOPOLY_DEBT_FREE_VICTOR -> Icons.Default.AttachMoney
    AchievementId.MONOPOLY_RAILROAD_BARON -> Icons.Default.WorkspacePremium
    AchievementId.CATAN_FIRST_VICTORY -> Icons.Default.EmojiEvents
    AchievementId.CATAN_LONGEST_ROAD -> Icons.AutoMirrored.Filled.TrendingUp
    AchievementId.CATAN_LARGEST_ARMY -> Icons.Default.MilitaryTech
    AchievementId.CATAN_METROPOLIS_BUILDER -> Icons.Default.Domain
    AchievementId.CATAN_HARBOR_MERCHANT -> Icons.Default.Handshake
    AchievementId.WINGSPAN_FIRST_EXPEDITION -> Icons.Default.Flag
    AchievementId.WINGSPAN_GRAND_AVIARY -> Icons.Default.AutoAwesome
    AchievementId.WINGSPAN_ALL_EXPANSIONS -> Icons.Default.Public
    AchievementId.WINGSPAN_FULL_TABLE -> Icons.Default.WorkspacePremium
    AchievementId.WINGSPAN_MASTER_NATURALIST -> Icons.Default.EmojiEvents
    AchievementId.POWERGRID_FIRST_GRID -> Icons.Default.Bolt
    AchievementId.POWERGRID_GRID_ARCHITECT -> Icons.Default.Domain
    AchievementId.POWERGRID_FULL_EXPANSION -> Icons.Default.Public
    AchievementId.POWERGRID_FULL_TABLE -> Icons.Default.WorkspacePremium
    AchievementId.POWERGRID_MASTER_ENGINEER -> Icons.Default.EmojiEvents
}

fun achievementTierAccent(tier: AchievementTier): Color = when (tier) {
    AchievementTier.BRONZE -> HubPalette.Amber_FFB56B38
    AchievementTier.SILVER -> HubPalette.Cobalt_FF4F6B88
    AchievementTier.GOLD -> BurnishedGold
    AchievementTier.IMPERIAL -> LacquerRed
}

@Composable
fun AchievementBadgeSeal(
    spec: AchievementSpec,
    unlocked: Boolean,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val accent = achievementTierAccent(spec.tier)
    val bgBrush = if (unlocked) {
        Brush.radialGradient(
            colors = listOf(
                if (spec.tier == AchievementTier.IMPERIAL) HubPalette.Crimson_FFD93838 else BurnishedGoldBright,
                accent,
                MahoganyInk,
            )
        )
    } else {
        Brush.radialGradient(
            colors = listOf(HubPalette.Ivory_FFD9CFC1, HubPalette.Sepia_FFBBAFA0)
        )
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgBrush),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = if (unlocked) 2.5.dp else 1.5.dp,
                color = if (unlocked) BurnishedGoldBright else HairlineSepia,
            ),
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (unlocked) achievementIcon(spec.id) else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (unlocked) IvoryCardSurface else MahoganyInk.copy(alpha = 0.48f),
                    modifier = Modifier.size(size * 0.46f),
                )
            }
        }
    }
}

/**
 * Celebratory end-of-game pop-up badge dialog showcasing newly unlocked achievements
 * and match milestones with animated sunburst rays, spring-pop medallion, and badge stepper.
 */
@Composable
fun EndGameAchievementPopupDialog(
    awards: List<UnlockedBadgeAward>,
    onDismiss: () -> Unit,
) {
    if (awards.isEmpty()) return
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var currentIndex by remember(awards) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, awards.lastIndex)
    val activeAward = awards[safeIndex]

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        entered = true
        haptics.milestoneConfirm()
    }

    val cardScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.82f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "achievementPopupScale",
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "achievementPopupAlpha",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "badgeRays")
    val rayAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sunburstAngle",
    )

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.5.dp, BurnishedGold),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = cardAlpha
                }
                .testTag("end_game_achievement_popup"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MahoganyInk,
                                HubPalette.Mahogany_FF3A1E1A,
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surface,
                            )
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header ribbon + counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (activeAward.isFirstTimeUnlock) LacquerRed else ImperialJade,
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                    ) {
                        Text(
                            text = if (activeAward.isFirstTimeUnlock) {
                                strings.achievementNewBadgeRibbon
                            } else {
                                strings.achievementMilestoneRibbon
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                            ),
                            color = IvoryCardSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    if (awards.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MahoganyInk.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = "${strings.digits(safeIndex + 1)} / ${strings.digits(awards.size)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BurnishedGoldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Animated Badge Spotlight
                AnimatedContent(
                    targetState = safeIndex,
                    transitionSpec = {
                        val dir = if (targetState >= initialState) 1 else -1
                        (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { dir * it / 4 } +
                            fadeIn(tween(220)) +
                            scaleIn(initialScale = 0.90f, animationSpec = tween(240))) togetherWith
                            (slideOutHorizontally(tween(180)) { -dir * it / 4 } + fadeOut(tween(150)))
                    },
                    label = "badgeSpotlightContent",
                ) { idx ->
                    val award = awards[idx.coerceIn(0, awards.lastIndex)]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Rotating Golden Sunburst + Medallion Seal
                        Box(
                            modifier = Modifier.size(134.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val outerR = size.minDimension / 2f
                                val innerR = outerR * 0.56f
                                val rayCount = 12
                                for (i in 0 until rayCount) {
                                    val deg = rayAngle + i * (360f / rayCount)
                                    val rad = deg * (PI / 180.0)
                                    val start = Offset(
                                        x = center.x + (cos(rad) * innerR).toFloat(),
                                        y = center.y + (sin(rad) * innerR).toFloat(),
                                    )
                                    val end = Offset(
                                        x = center.x + (cos(rad) * outerR).toFloat(),
                                        y = center.y + (sin(rad) * outerR).toFloat(),
                                    )
                                    drawLine(
                                        color = BurnishedGoldBright.copy(alpha = if (i % 2 == 0) 0.55f else 0.25f),
                                        start = start,
                                        end = end,
                                        strokeWidth = if (i % 2 == 0) 5f else 3f,
                                        cap = StrokeCap.Round,
                                    )
                                }
                            }
                            AchievementBadgeSeal(
                                spec = award.spec,
                                unlocked = true,
                                size = 94.dp,
                            )
                        }

                        // Badge Title & Description Panel
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.2.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = award.spec.title(strings.isPersian),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = award.spec.description(strings.isPersian),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(2.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        PixelAvatarMedallion(
                                            avatarId = award.earnedByAvatarId,
                                            ringColor = BurnishedGold,
                                            size = 24.dp,
                                        )
                                        Text(
                                            text = "${strings.achievementEarnedByPrefix} ${award.earnedByPlayerName}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick-select row if multiple badges earned in the same match
                if (awards.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        awards.forEachIndexed { idx, item ->
                            val selected = idx == safeIndex
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    currentIndex = idx
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier.testTag("popup_badge_chip_${item.spec.id.name}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AchievementBadgeSeal(spec = item.spec, unlocked = true, size = 26.dp)
                                    Text(
                                        text = item.spec.title(strings.isPersian),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (safeIndex < awards.lastIndex) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("achievement_popup_skip_button"),
                        ) {
                            Text(strings.closeLabel, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = {
                                haptics.milestoneConfirm()
                                currentIndex = safeIndex + 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("achievement_popup_next_button"),
                        ) {
                            Text(strings.achievementNextBadgeButton, color = IvoryCardSurface)
                        }
                    } else {
                        Button(
                            onClick = {
                                haptics.milestoneConfirm()
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("achievement_popup_collect_button"),
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BurnishedGoldBright)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.achievementCollectButton,
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact strip displayed on the Year 6 Final Standings screen summarizing all badges earned
 * during the completed match, with a quick button to replay the pop-up badge ceremony.
 */
@Composable
fun MatchMilestonesStrip(
    awards: List<UnlockedBadgeAward>,
    onReplayPopup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (awards.isEmpty()) return
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.5.dp, BurnishedGold),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("match_milestones_strip"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = strings.matchMilestonesHeader,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onReplayPopup()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = LacquerRed,
                    modifier = Modifier.testTag("replay_badges_button"),
                ) {
                    Text(
                        text = strings.viewAwardCeremonyButton,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                awards.forEach { award ->
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onReplayPopup()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (award.isFirstTimeUnlock) 1.6.dp else 1.dp,
                            color = if (award.isFirstTimeUnlock) BurnishedGold else MaterialTheme.colorScheme.outline,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AchievementBadgeSeal(spec = award.spec, unlocked = true, size = 38.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = award.spec.title(strings.isPersian),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (award.isFirstTimeUnlock) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = LacquerRed,
                                        ) {
                                            Text(
                                                text = strings.newBadgeLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                ),
                                                color = IvoryCardSurface,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = award.earnedByPlayerName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Global GuildHall Trophy Hall dialog accessible from the Home Hub or any Game Launcher.
 * Displays aggregated lifetime GuildHall career totals, game filter pills, unlock progress,
 * and every game's registered achievement medals.
 */
@Composable
fun AchievementTrophyCaseDialog(
    state: LocalAchievementState,
    onDismiss: () -> Unit,
    initialGameId: String? = null,
) {
    val strings = LocalAppStrings.current
    var selectedGameId by remember(initialGameId) { mutableStateOf(initialGameId) }
    val filteredSpecs = remember(selectedGameId) { AchievementCatalog.byGame(selectedGameId) }
    val totalCount = filteredSpecs.size
    val unlockedCount = filteredSpecs.count { state.isUnlocked(it.id) }
    val progress = if (totalCount > 0) unlockedCount.toFloat() / totalCount.toFloat() else 0f
    val gamesWithBadges = remember {
        AchievementCatalog.all.map { it.gameId }.distinct().mapNotNull { GameCatalog.gameById(it) }
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, BurnishedGold),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 690.dp)
                .testTag("achievements_trophy_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Dark Lacquer Header
                Surface(
                    color = MahoganyInk,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(28.dp),
                                )
                                Column {
                                    Text(
                                        text = strings.globalTrophyHallTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = IvoryCardSurface,
                                    )
                                    Text(
                                        text = String.format(
                                            strings.achievementsProgressSubtitle,
                                            strings.digits(unlockedCount),
                                            strings.digits(totalCount),
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BurnishedGoldBright,
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_achievements_dialog_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.closeLabel,
                                    tint = IvoryCardSurface,
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            color = BurnishedGoldBright,
                            trackColor = IvoryCardSurface.copy(alpha = 0.22f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                    }
                }

                // Lifetime / Filter-Aware Stats Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatMiniTile(
                        label = strings.statsMatchesLabel,
                        value = strings.digits(state.matchesCompleted),
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniTile(
                        label = strings.statsWinsLabel,
                        value = strings.digits(state.totalWins),
                        modifier = Modifier.weight(1f),
                    )
                    if (selectedGameId == GameCatalog.CHINATOWN_ID) {
                        StatMiniTile(
                            label = strings.statsMonopoliesLabel,
                            value = strings.digits(state.totalMonopoliesBuilt),
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = strings.statsDealsLabel,
                            value = strings.digits(state.totalDealsClosed),
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        val completionPct = (progress * 100f).roundToInt().coerceIn(0, 100)
                        StatMiniTile(
                            label = strings.statsBadgesLabel,
                            value = "${strings.digits(unlockedCount)}/${strings.digits(totalCount)}",
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniTile(
                            label = strings.statsCompletionLabel,
                            value = "${strings.digits(completionPct)}%",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Game filter rail
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val allSelected = selectedGameId == null
                    Surface(
                        onClick = { selectedGameId = null },
                        shape = RoundedCornerShape(999.dp),
                        color = if (allSelected) LacquerRed else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (allSelected) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("trophy_filter_all"),
                    ) {
                        Text(
                            text = strings.allGamesFilterLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (allSelected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    gamesWithBadges.forEach { game ->
                        val active = selectedGameId == game.gameId
                        Surface(
                            onClick = { selectedGameId = game.gameId },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) LacquerRed else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (active) BurnishedGold else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("trophy_filter_${game.gameId}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                com.example.core.ui.AsyncDrawableImage(
                                    resId = game.iconRes,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    targetWidthDp = 18.dp,
                                    targetHeightDp = 18.dp,
                                )
                                Text(
                                    text = game.title(strings.isPersian),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Scrollable Badge Catalog
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    filteredSpecs.forEach { spec ->
                        val unlocked = state.isUnlocked(spec.id)
                        val gameDesc = GameCatalog.gameById(spec.gameId)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (unlocked) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (unlocked) 1.5.dp else 1.dp,
                                color = if (unlocked) BurnishedGold else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("achievement_row_${spec.id.name}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AchievementBadgeSeal(
                                    spec = spec,
                                    unlocked = unlocked,
                                    size = 50.dp,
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
                                            text = spec.title(strings.isPersian),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (unlocked) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = strings.achievementUnlockedLabel,
                                                tint = ImperialJade,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = spec.description(strings.isPersian),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (gameDesc != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(top = 2.dp),
                                        ) {
                                            com.example.core.ui.AsyncDrawableImage(
                                                resId = gameDesc.iconRes,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                targetWidthDp = 14.dp,
                                                targetHeightDp = 14.dp,
                                            )
                                            Text(
                                                text = gameDesc.title(strings.isPersian),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp),
                    ) {
                        Text(strings.closeLabel, color = IvoryCardSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniTile(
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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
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
