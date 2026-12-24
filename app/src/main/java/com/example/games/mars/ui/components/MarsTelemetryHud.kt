package com.example.games.mars.ui.components

import com.example.core.theme.MarsPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import com.example.core.ui.GuildAnimatedCounterText
import com.example.core.ui.GuildChangePopBox
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.ui.GuildTopHudDivider
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Authentic Deep-Space Cosmos Tabletop Background shared across the board, drafting phase,
 * corporation setup, and endgame ceremony so the entire app feels like the real board game.
 */
@Composable
fun MarsSpaceTabletopBackdrop(
    scrimAlpha: Float = 0.42f,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_mars_space_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) {
                        MarsPalette.Navy_FF070B12.copy(alpha = scrimAlpha)
                    } else {
                        MaterialTheme.colorScheme.background.copy(alpha = (scrimAlpha * 0.45f).coerceIn(0.10f, 0.28f))
                    },
                ),
        )
    }
}

/**
 * Dedicated Tactile Martian Telemetry HUD Component.
 *
 * Displays:
 * 1. Top Command Header: Back button, embossed Generation plate, Active Faction/Phase plate, and Rivals/Log/Rules actions.
 * 2. Global Terraforming Copper Progress Trackers:
 *    - Temperature (-30°C → +8°C) with official thermometer icon & milestone ticks (-24°C, -20°C, 0°C Ocean).
 *    - Oxygen (0% → 14%) with official O₂ badge & 8% (+Temp) milestone tick.
 *    - Oceans (0/9) with official Ocean hex icon & 9 discrete copper-bezeled ocean pips.
 * 3. Individual Progress Telemetry Strip:
 *    - Personal Terraforming Rating (TR globe), Net M€ Income/Gen (TR + M€ Prod),
 *      Owned Tiles / Played Projects count, and overall Terraforming completion % copper gauge.
 */
@Composable
fun MarsTelemetryHud(
    state: MarsMatchState,
    viewingPlayer: MarsPlayerState,
    strings: MarsStringBundle,
    onBack: () -> Unit,
    onOpenOpponents: () -> Unit = {},
    onOpenLog: () -> Unit = {},
    onOpenRules: () -> Unit = {},
    onOpenMenu: () -> Unit = onOpenRules,
    phaseOverrideStage: MarsTurnTrackerStage? = null,
    onOpenPhaseTracker: () -> Unit = {},
    onOpenProjectDeck: () -> Unit = {},
    onOpenGlobalTracks: () -> Unit = {},
    soundEnabled: Boolean = true,
    onToggleSound: (() -> Unit)? = null,
    showRoomChat: Boolean = false,
    unreadChatCount: Int = 0,
    onOpenRoomChat: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()
    val goldBezelBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                MarsTokens.CopperDeep,
                BurnishedGold,
                BurnishedGoldBright,
                BurnishedGold,
                MarsTokens.CopperDeep,
            ),
        )
    }

    val tempProgress = ((state.temperature - MarsRulesEngine.MIN_TEMP).toFloat() / 38f).coerceIn(0f, 1f)
    val o2Progress = (state.oxygen.toFloat() / MarsRulesEngine.MAX_OXYGEN.toFloat()).coerceIn(0f, 1f)
    val oceanProgress = (state.oceansPlaced.toFloat() / MarsRulesEngine.MAX_OCEANS.toFloat()).coerceIn(0f, 1f)
    val overallGlobalPct = (((tempProgress + o2Progress + oceanProgress) / 3f) * 100f).toInt().coerceIn(0, 100)

    val viewingCorp = remember(viewingPlayer.corporationId) { MarsCorpCatalog.get(viewingPlayer.corporationId) }
    val ownedTileCount = remember(state.hexes, viewingPlayer.id) {
        state.hexes.count { it.ownerId == viewingPlayer.id && it.tileType != null }
    }
    val mcIncomePerGen = viewingPlayer.tr + viewingPlayer.production.mc

    val logCount = maxOf(state.structuredLog.size, state.turnLog.size)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("mars_telemetry_hud"),
    ) {
        // 1. Unified Chinatown-Style Top Command Header Strip (Back · Turn Pill · Deck · Chat/Log/Rules/Sound/Menu)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ChinatownPalette.Mahogany_FF261A17,
                            MahoganyInk,
                        ),
                    ),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                GuildTopHudIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.backDesc,
                    onClick = onBack,
                    testTag = "mars_hud_back_btn",
                )

                // Active Turn & Phase Status Pill
                val active = state.activePlayer
                if (active != null) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = ChinatownPalette.Mahogany_FF2A1D19,
                        border = BorderStroke(1.1.dp, Color(active.colorHex).copy(alpha = 0.85f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = active.avatarId,
                                ringColor = Color(active.colorHex),
                                size = 20.dp,
                                isActive = active.id == viewingPlayer.id,
                                isBot = active.isBot,
                            )
                            AnimatedContent(
                                targetState = "${active.name} · ${strings.phaseLabel(state.phase)}",
                                transitionSpec = {
                                    (slideInVertically(tween(180)) { it / 3 } + fadeIn(tween(160)) togetherWith
                                        slideOutVertically(tween(130)) { -it / 3 } + fadeOut(tween(110)))
                                        .using(SizeTransform(clip = false))
                                },
                                label = "mars_active_phase_pill",
                            ) { label ->
                                Text(
                                    text = label,
                                    fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                // Compact Copper Project Deck Quick-Access Pill (48dp touch target around 32dp visual pill)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(role = Role.Button) {
                            haptics.cardTap()
                            onOpenProjectDeck()
                        }
                        .testTag("mars_hud_deck_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = ChinatownPalette.Mahogany_FF2A1D19,
                        border = BorderStroke(1.dp, MarsTokens.TrackCopperLight),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Style,
                                contentDescription = strings.deckTitle,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${state.deckIds.size}",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = BurnishedGoldBright,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                GuildTopHudDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (showRoomChat) {
                        GuildTopHudIconButton(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = if (strings.isPersian) "گفتگوی اتاق" else "Room Chat",
                            onClick = onOpenRoomChat,
                            badgeText = if (unreadChatCount > 0) "${unreadChatCount.coerceAtMost(99)}" else null,
                            testTag = "mars_hud_chat_btn",
                        )
                    }
                    GuildTopHudIconButton(
                        icon = Icons.Default.History,
                        contentDescription = if (strings.isPersian) "گزارش بازی" else "Match Log",
                        onClick = onOpenLog,
                        badgeText = if (logCount > 0) {
                            if (logCount > 99) "99+" else "$logCount"
                        } else {
                            null
                        },
                        testTag = "mars_hud_log_btn",
                    )
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = if (strings.isPersian) "قوانین بازی" else "Rules",
                        onClick = onOpenRules,
                        testTag = "mars_hud_rules_btn",
                    )
                    if (onToggleSound != null) {
                        GuildTopHudIconButton(
                            icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (strings.isPersian) "صدا" else "Sound",
                            iconTint = if (soundEnabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                            onClick = onToggleSound,
                            testTag = "mars_hud_sound_btn",
                        )
                    }
                    GuildTopHudMenuButton(
                        onClick = onOpenMenu,
                        size = 34.dp,
                        badgeCount = if (showRoomChat) unreadChatCount else 0,
                        tint = BurnishedGoldBright,
                        containerColor = ChinatownPalette.Mahogany_FF2A1D19,
                        testTag = "guild_match_menu_btn",
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.2.dp)
                    .background(BurnishedGold.copy(alpha = 0.62f)),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {

            // 2. Physical Copper-Accented Generation & Turn Phase Tracker (Research -> Action -> Prod -> Solar)
            MarsCopperTurnPhaseTracker(
                state = state,
                strings = strings,
                overrideStage = phaseOverrideStage,
                compact = false,
                onClick = onOpenPhaseTracker,
            )

            // 3. Global Terraforming Copper Progress Trackers (Temperature | Oxygen | Oceans)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_global_trackers_row"),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CopperTemperatureTracker(
                    temperature = state.temperature,
                    progress = tempProgress,
                    isMaxed = state.temperature >= MarsRulesEngine.MAX_TEMP,
                    modifier = Modifier.weight(1.24f),
                    isPersian = strings.isPersian,
                    onClick = onOpenGlobalTracks,
                )
                CopperOxygenTracker(
                    oxygen = state.oxygen,
                    progress = o2Progress,
                    isMaxed = state.oxygen >= MarsRulesEngine.MAX_OXYGEN,
                    modifier = Modifier.weight(1.06f),
                    isPersian = strings.isPersian,
                    onClick = onOpenGlobalTracks,
                )
                CopperOceanTracker(
                    oceansPlaced = state.oceansPlaced,
                    isMaxed = state.oceansPlaced >= MarsRulesEngine.MAX_OCEANS,
                    modifier = Modifier.weight(0.84f),
                    isPersian = strings.isPersian,
                    lakefrontBonus = viewingPlayer.corporationId == MarsCorpCatalog.LAKEFRONT_RESORTS,
                    onClick = onOpenGlobalTracks,
                )
            }

            // 3. Individual Progress & Planetary Completion Strip (GuildHall Gilded Telemetry Plate)
            val playedCount = viewingPlayer.playedCardIds.size + viewingPlayer.playedEventIds.size
            val liveSelfVp = remember(state, viewingPlayer.id) {
                MarsRulesEngine.calculateDetailedVpStandings(state)
                    .firstOrNull { it.summary.playerId == viewingPlayer.id }
                    ?.summary
                    ?.totalVp ?: viewingPlayer.tr
            }
            Surface(
                onClick = onOpenOpponents,
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_individual_telemetry_strip"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    // Personal TR Globe + Rating (rolling odometer)
                    GuildChangePopBox(triggerKey = viewingPlayer.tr, peakScale = 1.12f) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            MarsTrGlobeIcon(size = 18.dp)
                            GuildAnimatedCounterText(
                                numericValue = viewingPlayer.tr,
                                formattedText = "${viewingPlayer.tr}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = MarsTokens.uiAccentGold,
                            )
                        }
                    }

                    // Live Total Victory Points Badge (tapping row opens full per-source breakdown)
                    GuildChangePopBox(triggerKey = liveSelfVp, peakScale = 1.12f) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BurnishedGold.copy(alpha = if (isDark) 0.20f else 0.14f),
                            border = BorderStroke(0.9.dp, BurnishedGold),
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .testTag("mars_hud_live_vp_badge"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = strings.vpSectionTitle,
                                    tint = MarsTokens.uiAccentGold,
                                    modifier = Modifier.size(11.dp),
                                )
                                GuildAnimatedCounterText(
                                    numericValue = liveSelfVp,
                                    formattedText = "$liveSelfVp VP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = MarsTokens.uiAccentGold,
                                )
                            }
                        }
                    }

                    HudVerticalDivider()

                    // Personal Net Income / Gen (TR + M€ Prod)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MarsOfficialResourceCube(type = MarsResourceType.MC, size = 16.dp)
                        GuildAnimatedCounterText(
                            numericValue = mcIncomePerGen,
                            formattedText = "${if (mcIncomePerGen >= 0) "+" else ""}$mcIncomePerGen/${if (strings.isPersian) "نسل" else "g"}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = MarsTokens.uiAccentGold,
                        )
                    }

                    HudVerticalDivider()

                    // Corporation & Personal Tableau Footprint
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = viewingCorp.name(strings.isPersian),
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "$ownedTileCount کاشی · $playedCount کارت"
                            } else {
                                "$ownedTileCount tiles · $playedCount played"
                            },
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 8.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    // Global Terraforming Completion Gilded Badge
                    GuildChangePopBox(triggerKey = overallGlobalPct, peakScale = 1.12f) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BurnishedGold.copy(alpha = if (isDark) 0.22f else 0.16f),
                            border = BorderStroke(0.9.dp, BurnishedGold),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = if (strings.isPersian) "مریخ" else "TERRA",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MarsTokens.uiAccentGold,
                                )
                                GuildAnimatedCounterText(
                                    numericValue = overallGlobalPct,
                                    formattedText = "$overallGlobalPct%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = if (overallGlobalPct == 100) MarsTokens.uiJadeAccent else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Brushed Gold Trim Line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(goldBezelBrush),
        )
    }
}

data class MarsTempBonusStatus(
    val nextBonusTemp: Int?,
    val stepsRemaining: Int,
    val degreesRemaining: Int,
    val isOceanBonus: Boolean,
    val claimedCount: Int,
    val stepsToMax: Int,
)

data class MarsOxygenBonusStatus(
    val bonusClaimed: Boolean,
    val stepsRemaining: Int,
    val stepsToMax: Int,
)

fun computeTempBonusStatus(temperature: Int): MarsTempBonusStatus {
    val thresholds = listOf(-24, -20, 0)
    val next = thresholds.firstOrNull { temperature < it }
    val stepsRem = if (next != null) ((next - temperature) / 2).coerceAtLeast(0) else 0
    val degRem = stepsRem * 2
    val claimed = thresholds.count { temperature >= it }
    val stepsMax = ((MarsRulesEngine.MAX_TEMP - temperature) / 2).coerceAtLeast(0)
    return MarsTempBonusStatus(
        nextBonusTemp = next,
        stepsRemaining = stepsRem,
        degreesRemaining = degRem,
        isOceanBonus = next == 0,
        claimedCount = claimed,
        stepsToMax = stepsMax,
    )
}

fun computeOxygenBonusStatus(oxygen: Int): MarsOxygenBonusStatus {
    val claimed = oxygen >= 8
    val stepsRem = if (!claimed) (8 - oxygen).coerceAtLeast(0) else 0
    val stepsMax = (MarsRulesEngine.MAX_OXYGEN - oxygen).coerceAtLeast(0)
    return MarsOxygenBonusStatus(
        bonusClaimed = claimed,
        stepsRemaining = stepsRem,
        stepsToMax = stepsMax,
    )
}

@Composable
fun CopperTemperatureTracker(
    temperature: Int,
    progress: Float,
    isMaxed: Boolean,
    modifier: Modifier = Modifier,
    isPersian: Boolean = LocalAppStrings.current.isPersian,
    onClick: (() -> Unit)? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val trackBg = if (isDark) MarsPalette.Mahogany_FF2B1E1A else MarsPalette.Sepia_FFD9CAB0
    val bonus = remember(temperature) { computeTempBonusStatus(temperature) }
    val nearBonus = !isMaxed && bonus.nextBonusTemp != null && bonus.stepsRemaining == 1

    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isMaxed || nearBonus) 1.4.dp else 1.dp,
            color = when {
                isMaxed -> BurnishedGold
                nearBonus -> BurnishedGoldBright
                else -> MarsTokens.uiGoldBorder
            },
        ),
        modifier = modifier.testTag("mars_temp_tracker"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    MarsThermometerIcon(size = 14.dp)
                    GuildAnimatedCounterText(
                        numericValue = temperature,
                        formattedText = "${temperature}°C",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = if (isMaxed) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (isMaxed) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = LocalAppStrings.current.let { if (it.isPersian) "حداکثر دما" else "Max Temp" },
                        tint = MarsTokens.uiJadeAccent,
                        modifier = Modifier.size(12.dp),
                    )
                } else {
                    Text(
                        text = "+8°",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 8.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 19-Step Graduated Thermal Track + Smooth Spring Fill + 3 Milestone Markers (-24, -20, 0)
            val animatedTempProgress by animateFloatAsState(
                targetValue = progress.coerceIn(0f, 1f),
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "mars_temp_progress_fill",
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
            ) {
                val barTop = size.height * 0.22f
                val barH = size.height * 0.56f
                val r = CornerRadius(barH / 2f, barH / 2f)
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(0f, barTop),
                    size = Size(size.width, barH),
                    cornerRadius = r,
                )

                // Highlight exact remaining segment from current temperature to next unclaimed bonus
                if (bonus.nextBonusTemp != null) {
                    val curX = size.width * animatedTempProgress
                    val targetX = size.width * ((bonus.nextBonusTemp - MarsRulesEngine.MIN_TEMP).toFloat() / 38f)
                    if (targetX > curX) {
                        drawRect(
                            color = BurnishedGold.copy(alpha = if (nearBonus) 0.48f else 0.30f),
                            topLeft = Offset(curX, barTop + 1f),
                            size = Size(targetX - curX, barH - 2f),
                        )
                    }
                }

                // Current filled gradient bar
                val fillW = (size.width * animatedTempProgress).coerceAtLeast(if (animatedTempProgress > 0f) barH else 0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(MarsTokens.TempFrost, BurnishedGold, MarsTokens.TempCoral),
                        ),
                        topLeft = Offset(0f, barTop),
                        size = Size(fillW, barH),
                        cornerRadius = r,
                    )
                }

                // Subtle 19-step tick marks across -30..+8
                for (step in 1 until 19) {
                    val tx = size.width * (step / 19f)
                    drawLine(
                        color = Color.Black.copy(alpha = 0.22f),
                        start = Offset(tx, barTop + 1.5f),
                        end = Offset(tx, barTop + barH - 1.5f),
                        strokeWidth = 0.8.dp.toPx(),
                    )
                }

                // Bar frame
                drawRoundRect(
                    color = BurnishedGold.copy(alpha = 0.75f),
                    topLeft = Offset(0f, barTop),
                    size = Size(size.width, barH),
                    cornerRadius = r,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Official Milestone Pins: -24° (6/38), -20° (10/38), 0° Ocean (30/38)
                listOf(
                    Triple(-24, 6f / 38f, MarsTokens.ResHeat),
                    Triple(-20, 10f / 38f, MarsTokens.ResHeat),
                    Triple(0, 30f / 38f, MarsTokens.OceanCerulean),
                ).forEach { (thresh, frac, col) ->
                    val cx = size.width * frac
                    val cy = size.height / 2f
                    val claimed = temperature >= thresh
                    val isNext = bonus.nextBonusTemp == thresh
                    if (isNext) {
                        drawCircle(
                            color = BurnishedGoldBright,
                            radius = size.height * 0.42f,
                            center = Offset(cx, cy),
                        )
                    }
                    drawCircle(
                        color = if (claimed) MarsPalette.Emerald_FF28A866 else col,
                        radius = if (isNext) size.height * 0.30f else size.height * 0.24f,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = if (claimed) 0.55f else 0.9f),
                        radius = if (isNext) size.height * 0.30f else size.height * 0.24f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }

            // Explicit Remaining Steps & Bonus Reward Countdown Badge
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = when {
                    isMaxed || bonus.nextBonusTemp == null -> MarsTokens.uiJadeAccent.copy(alpha = if (isDark) 0.16f else 0.12f)
                    nearBonus -> BurnishedGold.copy(alpha = if (isDark) 0.24f else 0.22f)
                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    0.7.dp,
                    when {
                        isMaxed || bonus.nextBonusTemp == null -> MarsTokens.uiJadeAccent.copy(alpha = 0.55f)
                        nearBonus -> BurnishedGoldBright
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("mars_temp_bonus_hint"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                ) {
                    when {
                        isMaxed -> {
                            Text(
                                text = if (isPersian) "حداکثر +۸°C ✓" else "MAX +8°C ✓",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsTokens.uiJadeAccent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        bonus.nextBonusTemp == null -> {
                            Text(
                                text = if (isPersian) "✓ پاداش‌ها · ${bonus.stepsToMax}→+۸°" else "✓ All · ${bonus.stepsToMax}→+8°",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarsTokens.uiJadeAccent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        else -> {
                            val labelText = if (isPersian) {
                                "${bonus.stepsRemaining}گام (+${bonus.degreesRemaining}°) → ${bonus.nextBonusTemp}°"
                            } else {
                                "${bonus.stepsRemaining}× (+${bonus.degreesRemaining}°) → ${bonus.nextBonusTemp}°"
                            }
                            Text(
                                text = labelText,
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = if (nearBonus) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (bonus.isOceanBonus) {
                                MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 10.dp)
                            } else {
                                MarsOfficialResourceCube(type = MarsResourceType.HEAT, size = 10.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CopperOxygenTracker(
    oxygen: Int,
    progress: Float,
    isMaxed: Boolean,
    modifier: Modifier = Modifier,
    isPersian: Boolean = LocalAppStrings.current.isPersian,
    onClick: (() -> Unit)? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val trackBg = if (isDark) MarsPalette.Jade_FF1F2622 else MarsPalette.Sepia_FFD6CEBC
    val o2Bonus = remember(oxygen) { computeOxygenBonusStatus(oxygen) }
    val nearBonus = !o2Bonus.bonusClaimed && o2Bonus.stepsRemaining == 1

    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isMaxed || nearBonus) 1.4.dp else 1.dp,
            color = when {
                isMaxed -> MarsTokens.uiJadeAccent
                nearBonus -> BurnishedGoldBright
                else -> MarsTokens.uiGoldBorder
            },
        ),
        modifier = modifier.testTag("mars_o2_tracker"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    MarsOxygenBadgeIcon(size = 14.dp)
                    GuildAnimatedCounterText(
                        numericValue = oxygen,
                        formattedText = "$oxygen%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = if (isMaxed) MarsTokens.uiJadeAccent else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (isMaxed) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = LocalAppStrings.current.let { if (it.isPersian) "حداکثر اکسیژن" else "Max O2" },
                        tint = MarsTokens.uiJadeAccent,
                        modifier = Modifier.size(12.dp),
                    )
                } else {
                    Text(
                        text = "14%",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 8.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 14-Cell Discrete Stepped Oxygen Gauge with Highlighted Remaining Gap to 8% Temp Bonus
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
            ) {
                val barTop = size.height * 0.22f
                val barH = size.height * 0.56f
                val r = CornerRadius(barH / 2f, barH / 2f)
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(0f, barTop),
                    size = Size(size.width, barH),
                    cornerRadius = r,
                )

                val totalCells = MarsRulesEngine.MAX_OXYGEN
                val gap = 1.5.dp.toPx()
                val innerPad = 2.dp.toPx()
                val cellW = ((size.width - innerPad * 2 - gap * (totalCells - 1)) / totalCells).coerceAtLeast(1f)
                val cellTop = barTop + 2f
                val cellH = (barH - 4f).coerceAtLeast(2f)

                for (i in 1..totalCells) {
                    val left = innerPad + (i - 1) * (cellW + gap)
                    val cellColor = when {
                        i <= oxygen -> MarsTokens.OxygenEmerald
                        !o2Bonus.bonusClaimed && i <= 8 -> MarsTokens.TempCoral.copy(alpha = if (nearBonus) 0.58f else 0.36f)
                        else -> if (isDark) MarsPalette.Jade_FF2D3832 else MarsPalette.Sepia_FFC2B7A3
                    }
                    drawRoundRect(
                        color = cellColor,
                        topLeft = Offset(left, cellTop),
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                    )
                }

                // Frame
                drawRoundRect(
                    color = BurnishedGold.copy(alpha = 0.75f),
                    topLeft = Offset(0f, barTop),
                    size = Size(size.width, barH),
                    cornerRadius = r,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Crowned 8% Bonus Milestone Pin (+1 Temp step) at cell 8
                val pinX = size.width * (8f / 14f)
                val pinY = size.height / 2f
                if (!o2Bonus.bonusClaimed) {
                    drawCircle(
                        color = BurnishedGoldBright,
                        radius = size.height * 0.40f,
                        center = Offset(pinX, pinY),
                    )
                }
                drawCircle(
                    color = if (o2Bonus.bonusClaimed) MarsPalette.Emerald_FF28A866 else MarsTokens.TempCoral,
                    radius = size.height * 0.28f,
                    center = Offset(pinX, pinY),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = size.height * 0.28f,
                    center = Offset(pinX, pinY),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Explicit Oxygen Bonus Countdown Badge
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = when {
                    o2Bonus.bonusClaimed -> MarsTokens.uiJadeAccent.copy(alpha = if (isDark) 0.16f else 0.12f)
                    nearBonus -> BurnishedGold.copy(alpha = if (isDark) 0.24f else 0.22f)
                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    0.7.dp,
                    when {
                        o2Bonus.bonusClaimed -> MarsTokens.uiJadeAccent.copy(alpha = 0.55f)
                        nearBonus -> BurnishedGoldBright
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("mars_o2_bonus_hint"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                ) {
                    when {
                        isMaxed -> {
                            Text(
                                text = if (isPersian) "حداکثر ۱۴٪ ✓" else "MAX 14% ✓",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsTokens.uiJadeAccent,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        o2Bonus.bonusClaimed -> {
                            Text(
                                text = if (isPersian) "۸٪ ✓ · ${o2Bonus.stepsToMax}٪ باقی" else "8% ✓ · ${o2Bonus.stepsToMax}% left",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarsTokens.uiJadeAccent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        else -> {
                            Text(
                                text = if (isPersian) "${o2Bonus.stepsRemaining}٪ → ۸٪" else "${o2Bonus.stepsRemaining}% → 8%",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = if (nearBonus) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                            MarsThermometerIcon(size = 10.dp)
                            Text(
                                text = if (isPersian) "+۲°" else "+2°",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsTokens.TempCoral,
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

@Composable
fun CopperOceanTracker(
    oceansPlaced: Int,
    isMaxed: Boolean,
    modifier: Modifier = Modifier,
    isPersian: Boolean = LocalAppStrings.current.isPersian,
    lakefrontBonus: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val trackBg = if (isDark) MarsPalette.Navy_FF1D222B else MarsPalette.Sepia_FFD5CAB5
    val emptyPip = if (isDark) MarsPalette.Navy_FF333B49 else MarsPalette.Sepia_FFBFB198
    val remaining = (MarsRulesEngine.MAX_OCEANS - oceansPlaced).coerceAtLeast(0)
    val adjMc = if (lakefrontBonus) 3 else 2

    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isMaxed) 1.4.dp else 1.dp,
            color = if (isMaxed) MarsTokens.OceanCerulean else MarsTokens.uiGoldBorder,
        ),
        modifier = modifier.testTag("mars_ocean_tracker"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 14.dp)
                    Text(
                        text = "$oceansPlaced/9",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isMaxed) MarsTokens.OceanCerulean else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
                if (isMaxed) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = if (isPersian) "حداکثر اقیانوس‌ها" else "Max Oceans",
                        tint = MarsTokens.uiJadeAccent,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            // 9 Discrete Gold-Framed Ocean Tile Pips aligned vertically with Temperature/Oxygen bars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(trackBg)
                        .border(0.9.dp, BurnishedGold.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (i in 1..MarsRulesEngine.MAX_OCEANS) {
                        val filled = i <= oceansPlaced
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(
                                    if (filled) MarsTokens.OceanCerulean else emptyPip,
                                ),
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = if (isMaxed) {
                    MarsTokens.OceanCerulean.copy(alpha = if (isDark) 0.18f else 0.14f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    0.7.dp,
                    if (isMaxed) MarsTokens.OceanCerulean.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("mars_ocean_bonus_hint"),
            ) {
                Text(
                    text = when {
                        isMaxed -> if (isPersian) "تکمیل ۹/۹ ✓" else "MAX 9/9 ✓"
                        isPersian -> "$remaining مانده · +${adjMc}M€"
                        else -> "$remaining left · +${adjMc}M€"
                    },
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isMaxed) MarsTokens.OceanCerulean else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun HudVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(18.dp)
            .background(MarsTokens.uiGoldBorder),
    )
}

@Composable
private fun HudActionIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(0.9.dp, MarsTokens.uiGoldBorder),
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
