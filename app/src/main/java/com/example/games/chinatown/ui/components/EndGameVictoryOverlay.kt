package com.example.games.chinatown.ui.components

import com.example.core.theme.ChinatownPalette
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Replay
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.achievements.MatchMilestonesStrip
import com.example.core.achievements.UnlockedBadgeAward
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.BotChipTag
import com.example.core.profile.PixelAvatarCatalog
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MutedSepiaText
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessChainSummary
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class PlayerEndGameStats(
    val rank: Int,
    val player: PlayerState,
    val completedMonopolies: Int,
    val totalChains: Int,
    val ownedPlots: Int,
    val distinctBlocks: Int,
    val year6Income: Int,
    val dealsClosed: Int,
    val cashSpentInTrades: Int,
    val crownJewel: BusinessChainSummary?,
)

data class EndGameMatchSummary(
    val rankedPlayers: List<PlayerEndGameStats>,
    val winner: PlayerEndGameStats,
    val leadOverSecond: Int,
    val isCashTie: Boolean,
    val totalCompletedMonopolies: Int,
    val totalDealsClosed: Int,
    val totalTradeCashVolume: Int,
)

/**
 * Computes rich end-of-game standings and statistics directly from the final Year 6 [GameState].
 * Ranking breaks cash ties by completed monopolies, then Year-6 income, then plots owned.
 */
fun computeEndGameSummary(gameState: GameState): EndGameMatchSummary {
    val allChains = ChinatownEngine.computeAllBusinessChains(gameState.boardLots)
    val chainsByOwner = allChains.groupBy { it.ownerId }

    val rawEntries = gameState.players.map { player ->
        val playerChains = chainsByOwner[player.id].orEmpty()
        val completedMonopolies = playerChains.count { it.complete }
        val ownedLots = ChinatownEngine.ownedLotsForPlayer(gameState, player.id)
        val distinctBlocks = ownedLots.mapNotNull { ChinatownBoardLayout.lotById[it.lotId]?.blockId }.toSet().size
        val crownJewel = playerChains.maxWithOrNull(
            compareBy<BusinessChainSummary> { it.payout }
                .thenBy { if (it.complete) 1 else 0 }
                .thenBy { it.lotIds.size }
        )
        PlayerEndGameStats(
            rank = 1,
            player = player,
            completedMonopolies = completedMonopolies,
            totalChains = playerChains.size,
            ownedPlots = ownedLots.size,
            distinctBlocks = distinctBlocks,
            year6Income = player.lastRoundIncome.coerceAtLeast(
                ChinatownEngine.projectedIncomeForPlayer(gameState, player.id)
            ),
            dealsClosed = player.dealsClosed,
            cashSpentInTrades = player.cashSpentInTrades,
            crownJewel = crownJewel,
        )
    }

    val sorted = rawEntries.sortedWith(
        compareByDescending<PlayerEndGameStats> { it.player.cash }
            .thenByDescending { it.completedMonopolies }
            .thenByDescending { it.year6Income }
            .thenByDescending { it.ownedPlots }
    ).mapIndexed { index, entry ->
        entry.copy(rank = index + 1)
    }

    val winner = sorted.first()
    val runnerUp = sorted.getOrNull(1)
    val leadOverSecond = if (runnerUp != null) (winner.player.cash - runnerUp.player.cash).coerceAtLeast(0) else 0
    val isCashTie = runnerUp != null && runnerUp.player.cash == winner.player.cash

    return EndGameMatchSummary(
        rankedPlayers = sorted,
        winner = winner,
        leadOverSecond = leadOverSecond,
        isCashTie = isCashTie,
        totalCompletedMonopolies = allChains.count { it.complete },
        totalDealsClosed = (gameState.players.sumOf { it.dealsClosed } / 2).coerceAtLeast(
            gameState.players.maxOfOrNull { it.dealsClosed } ?: 0
        ),
        totalTradeCashVolume = gameState.players.sumOf { it.cashSpentInTrades },
    )
}

/**
 * Celebratory End-of-Game Overlay layered over the completed Chinatown 1965 board.
 * Showcases animated fireworks & confetti, the champion's 32x32 pixel avatar,
 * rolling final score counter, detailed winner & table statistics, earned milestones,
 * and ranked standings with an option to inspect the final board.
 */
@Composable
fun EndGameVictoryOverlay(
    gameState: GameState,
    matchAwards: List<UnlockedBadgeAward>,
    onReplayBadges: () -> Unit,
    onInspectBoard: () -> Unit,
    onRematch: (() -> Unit)?,
    onExitToHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (gameState.players.isEmpty()) return

    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val summary = remember(gameState) { computeEndGameSummary(gameState) }
    val winner = summary.winner
    val winnerAvatarSpec = remember(winner.player.avatarId) {
        PixelAvatarCatalog.specFor(winner.player.avatarId)
    }

    var entered by remember(gameState.sessionId) { mutableStateOf(false) }
    var burstTrigger by remember { mutableIntStateOf(1) }

    LaunchedEffect(gameState.sessionId) {
        entered = true
        haptics.milestoneConfirm()
    }

    val overlayAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "victoryOverlayAlpha",
    )
    val cardScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "victoryCardScale",
    )
    val animatedWinningScore by animateIntAsState(
        targetValue = if (entered) winner.player.cash else 0,
        animationSpec = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
        label = "victoryRollingScore",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "victorySunburst")
    val sunburstAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sunburstRotation",
    )
    val avatarHaloPulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "winnerHaloPulse",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .testTag("end_game_victory_overlay"),
    ) {
        // 1. Atmospheric translucent Chinatown night sky scrim over the completed board
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MahoganyInk.copy(alpha = 0.88f),
                            ChinatownPalette.Mahogany_FF281210.copy(alpha = 0.80f),
                            MahoganyInk.copy(alpha = 0.86f),
                        )
                    )
                )
        )

        // 2. Full-screen Fireworks & Background Confetti Canvas
        CelebrationFireworksAndConfettiCanvas(
            burstTrigger = burstTrigger,
            showFireworks = true,
            showConfetti = true,
            confettiCount = 46,
            confettiSeed = 1965,
            confettiAlphaScale = 0.95f,
            modifier = Modifier.fillMaxSize(),
        )

        // 3. Scrollable Centered Victory Showcase Card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = BorderStroke(2.2.dp, BurnishedGold),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Hero Champion Banner (Dark Lacquer + Golden Sunburst + Winner Avatar + Rolling Final Score)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MahoganyInk,
                                        ChinatownPalette.Mahogany_FF471614,
                                        LacquerRed.copy(alpha = 0.94f),
                                    )
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Top Ribbon + Fireworks Replay Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MahoganyInk.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, BurnishedGoldBright),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "${strings.year6Complete} · ${strings.victoryChampionRibbon}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                                            ),
                                            color = BurnishedGoldBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        burstTrigger += 1
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("victory_fireworks_button"),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BurnishedGoldBright.copy(alpha = 0.20f),
                                        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.75f)),
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = strings.victoryCelebrateAgainButton,
                                                tint = BurnishedGoldBright,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Winner's 32x32 Pixel Avatar with Rotating Golden Sunburst & Crown Seal
                            Box(
                                modifier = Modifier
                                    .size(142.dp)
                                    .testTag("victory_winner_avatar"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val outerR = size.minDimension / 2f
                                    val innerR = outerR * 0.56f
                                    // Soft warm golden glow behind portrait
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                BurnishedGoldBright.copy(alpha = 0.45f),
                                                BurnishedGold.copy(alpha = 0.14f),
                                                Color.Transparent,
                                            ),
                                            center = center,
                                            radius = outerR,
                                        ),
                                        radius = outerR,
                                        center = center,
                                    )
                                    val rays = 16
                                    for (i in 0 until rays) {
                                        val deg = sunburstAngle + i * (360f / rays)
                                        val rad = deg * (PI / 180.0)
                                        val rEnd = if (i % 2 == 0) outerR else outerR * 0.86f
                                        drawLine(
                                            color = BurnishedGoldBright.copy(alpha = if (i % 2 == 0) 0.55f else 0.24f),
                                            start = Offset(
                                                center.x + (cos(rad) * innerR).toFloat(),
                                                center.y + (sin(rad) * innerR).toFloat(),
                                            ),
                                            end = Offset(
                                                center.x + (cos(rad) * rEnd).toFloat(),
                                                center.y + (sin(rad) * rEnd).toFloat(),
                                            ),
                                            strokeWidth = if (i % 2 == 0) 4.2f else 2.2f,
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = avatarHaloPulse
                                        scaleY = avatarHaloPulse
                                    }
                                ) {
                                    PixelAvatarMedallion(
                                        avatarId = winner.player.avatarId,
                                        ringColor = BurnishedGoldBright,
                                        size = 94.dp,
                                        isActive = true,
                                        isBot = winner.player.isBot,
                                    )
                                }

                                // Golden Trophy Crown Crest at top of medallion
                                Surface(
                                    shape = CircleShape,
                                    color = BurnishedGoldBright,
                                    border = BorderStroke(2.dp, MahoganyInk),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 6.dp)
                                        .size(30.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = strings.winnerLabel,
                                            tint = MahoganyInk,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            // Winner Name & Clan / Character Subtitle
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${winner.player.name} ${strings.rulesChinatownSuffix}",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryCardSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(clanColor(winner.player.colorIndex))
                                    )
                                    Text(
                                        text = "${strings.clanName(winner.player.colorIndex)} ${strings.clanSuffix} · " +
                                            if (strings.isPersian) winnerAvatarSpec.titleFa else winnerAvatarSpec.titleEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BurnishedGoldBright,
                                    )
                                    if (winner.player.isBot) BotChipTag()
                                }
                            }

                            // Rolling Final Score Plaque
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MahoganyInk.copy(alpha = 0.78f),
                                border = BorderStroke(1.5.dp, BurnishedGoldBright),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("victory_winner_score"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = strings.victoryFinalScoreLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = if (strings.isPersian) 0.sp else 1.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = BurnishedGoldBright,
                                    )
                                    Text(
                                        text = strings.formatUsd(animatedWinningScore),
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryCardSurface,
                                    )
                                    val marginText = when {
                                        summary.isCashTie -> strings.victoryTieBreakerLabel
                                        summary.leadOverSecond > 0 -> String.format(
                                            strings.victoryLeadFormat,
                                            strings.formatUsd(summary.leadOverSecond),
                                        )
                                        else -> null
                                    }
                                    if (marginText != null) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = ImperialJade.copy(alpha = 0.88f),
                                        ) {
                                            Text(
                                                text = marginText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = IvoryCardSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Body Content: Winner Stats, Crown Jewel, Achievements, Table Highlights, Standings & Actions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // 1. Champion Statistics 2x2 Grid
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("victory_winner_stats"),
                        ) {
                            Text(
                                text = strings.victoryWinnerStatsHeader,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WinnerStatCard(
                                    icon = Icons.Default.WorkspacePremium,
                                    accent = ImperialJade,
                                    label = strings.victoryStatMonopolies,
                                    value = strings.digits(winner.completedMonopolies),
                                    subValue = "${strings.digits(winner.totalChains)} ${strings.completedShopsUnit}",
                                    modifier = Modifier.weight(1f),
                                )
                                WinnerStatCard(
                                    icon = Icons.Default.GridView,
                                    accent = BurnishedGold,
                                    label = strings.victoryStatPlots,
                                    value = strings.digits(winner.ownedPlots),
                                    subValue = String.format(strings.victoryBlocksFormat, strings.digits(winner.distinctBlocks)),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WinnerStatCard(
                                    icon = Icons.Default.Handshake,
                                    accent = LacquerRed,
                                    label = strings.victoryStatDeals,
                                    value = strings.digits(winner.dealsClosed),
                                    subValue = if (winner.cashSpentInTrades > 0) {
                                        String.format(strings.victoryTradeSpentFormat, strings.formatShortUsd(winner.cashSpentInTrades))
                                    } else {
                                        strings.dealsUnit
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                WinnerStatCard(
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    accent = ImperialJade,
                                    label = strings.victoryStatYear6Income,
                                    value = "+${strings.formatShortUsd(winner.year6Income)}",
                                    subValue = "${strings.formatUsd(winner.year6Income)}${strings.perYearSuffix}",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // 2. Crown Jewel Business Plaque (if winner operated at least one business)
                        winner.crownJewel?.let { jewel ->
                            val biz = BusinessType.fromNameSafe(jewel.businessType)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, BurnishedGold),
                                            modifier = Modifier.size(38.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (biz != null) {
                                                    BusinessEmblemIcon(biz, Color(biz.colorHex), size = 22.dp)
                                                } else {
                                                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = BurnishedGold)
                                                }
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = strings.victoryCrownJewelLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            val bizTitle = biz?.let { strings.businessName(it) } ?: jewel.businessType
                                            val sizeNote = if (jewel.complete) strings.completeStar
                                            else "${strings.digits(jewel.lotIds.size)}/${strings.digits(biz?.maxSize ?: jewel.lotIds.size)}"
                                            Text(
                                                text = "$bizTitle · $sizeNote",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${strings.formatUsd(jewel.payout)}${strings.perYearSuffix}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }

                        // 3. Earned Match Milestones Strip (integrated with Local Achievement Tracker)
                        if (matchAwards.isNotEmpty()) {
                            MatchMilestonesStrip(
                                awards = matchAwards,
                                onReplayPopup = onReplayBadges,
                            )
                        }

                        // 4. Table-Wide Highlights Bar
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = strings.victoryTableHighlights,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TableHighlightPill(
                                        label = strings.statsMonopoliesLabel,
                                        value = strings.digits(summary.totalCompletedMonopolies),
                                        modifier = Modifier.weight(1f),
                                    )
                                    TableHighlightPill(
                                        label = strings.statsDealsLabel,
                                        value = strings.digits(summary.totalDealsClosed),
                                        modifier = Modifier.weight(1f),
                                    )
                                    TableHighlightPill(
                                        label = strings.cashLabel,
                                        value = strings.formatShortUsd(summary.totalTradeCashVolume),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        // 5. Full Final Standings Leaderboard
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("victory_standings_list"),
                        ) {
                            Text(
                                text = strings.victoryStandingsHeader,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val topCash = winner.player.cash.coerceAtLeast(1)
                            summary.rankedPlayers.forEach { entry ->
                                StandingLeaderboardRow(
                                    entry = entry,
                                    maxCash = topCash,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        // 6. Action Footer (all touch targets >= 48.dp)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (onRematch != null) {
                                Button(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onRematch()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("rematch_button"),
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = null, tint = IvoryCardSurface)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.playAnother6Years,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryCardSurface,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onInspectBoard()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, BurnishedGold),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("victory_inspect_board_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Map,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.victoryInspectBoardButton,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onExitToHub()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("return_hub_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.returnToHomeHub,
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
        }

        // 4. Light foreground confetti shimmer layer (non-blocking, adds depth around card edges)
        CelebrationFireworksAndConfettiCanvas(
            burstTrigger = 0,
            showFireworks = false,
            showConfetti = true,
            confettiCount = 14,
            confettiSeed = 1970,
            confettiAlphaScale = 0.52f,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun WinnerStatCard(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    subValue: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label: $value ($subValue)"
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TableHighlightPill(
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
            verticalArrangement = Arrangement.spacedBy(2.dp),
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

@Composable
private fun StandingLeaderboardRow(
    entry: PlayerEndGameStats,
    maxCash: Int,
) {
    val strings = LocalAppStrings.current
    val isFirst = entry.rank == 1
    val rankBadgeColor = when (entry.rank) {
        1 -> BurnishedGold
        2 -> ChinatownPalette.Cobalt_FF7D8B99
        3 -> ChinatownPalette.Amber_FFB56B38
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val progress = (entry.player.cash.toFloat() / maxCash.toFloat()).coerceIn(0.05f, 1f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isFirst) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isFirst) 1.8.dp else 1.dp,
            color = if (isFirst) BurnishedGold else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = rankBadgeColor,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "#${strings.digits(entry.rank)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (entry.rank <= 3) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    PixelAvatarMedallion(
                        avatarId = entry.player.avatarId,
                        ringColor = clanColor(entry.player.colorIndex),
                        size = 38.dp,
                        isActive = isFirst,
                        isBot = entry.player.isBot,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = entry.player.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isFirst) FontWeight.ExtraBold else FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (entry.player.isBot) BotChipTag()
                        }
                        Text(
                            text = "${strings.digits(entry.completedMonopolies)} ${strings.statsMonopoliesLabel} · " +
                                "${strings.digits(entry.ownedPlots)} ${strings.plotsUnit} · " +
                                "${strings.digits(entry.dealsClosed)} ${strings.dealsUnit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.formatUsd(entry.player.cash),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isFirst) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "+${strings.formatShortUsd(entry.year6Income)}${strings.perYearSuffix}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = if (isFirst) BurnishedGold else clanColor(entry.player.colorIndex).copy(alpha = 0.72f),
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )
        }
    }
}
