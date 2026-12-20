package com.example.games.catan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.CatanPalette
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.MahoganyInk
import com.example.core.ui.GuildChangePopBox
import com.example.core.ui.GuildTopHudDivider
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.core.ui.LiveBeaconDot
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.ui.CatanStrings

/**
 * Slim GuildHall-compliant landscape Top HUD for Catan Classic matching Chinatown & Monopoly:
 * - Framed Back button (`GuildTopHudIconButton`)
 * - Active Turn + Avatar + LiveBeaconDot pill
 * - Pop-animated Last Roll Dice pill
 * - Longest Road & Largest Army gilded crests
 * - Target VP Goal counter
 * - Quick Logs, Online Room Chat, Rules, Sound Toggle, and canonical `GuildTopHudMenuButton` (`guild_match_menu_btn`)
 */
@Composable
fun CatanLandscapeTopHud(
    state: CatanGameState,
    isPersian: Boolean,
    isOnline: Boolean,
    unreadChatCount: Int,
    onBack: () -> Unit,
    onOpenOnlineChat: () -> Unit,
    onOpenMenu: () -> Unit,
    soundEnabled: Boolean = true,
    onToggleSound: (() -> Unit)? = null,
    onOpenLogs: (() -> Unit)? = null,
    onOpenRules: (() -> Unit)? = null,
    showPipHeatmap: Boolean = false,
    onTogglePipHeatmap: (() -> Unit)? = null,
    onOpenAnalytics: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val active = state.activePlayer
    val activeColor = CatanPalette.playerPieceColor(active.colorIndex)

    Surface(
        color = MahoganyInk,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("catan_landscape_top_hud"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(DarkLacquerSurface, CatanPalette.RailSurfaceDeep)))
                .statusBarsPadding()
                .displayCutoutPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                GuildTopHudIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.leaveButton,
                    onClick = {
                        haptics.cardTap()
                        onBack()
                    },
                    testTag = "catan_hud_back_btn",
                )

                // Active Turn + Player Medallion Telemetry Pill
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = CatanPalette.RailCardSurface,
                    border = BorderStroke(1.2.dp, activeColor.copy(alpha = 0.85f)),
                    modifier = Modifier.height(30.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = active.avatarId,
                            ringColor = activeColor,
                            size = 20.dp,
                            isActive = true,
                            isBot = active.effectiveBot(),
                        )
                        LiveBeaconDot(color = activeColor, size = 6.dp)
                        Text(
                            text = if (isPersian) "نوبت ${state.turnNumber} · ${active.name}" else "T${state.turnNumber} · ${active.name}",
                            color = CatanPalette.WarmIvory,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Scrollable middle telemetry pills (Dice Roll, Longest Road, Largest Army, Target VP)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Rolled Dice Display Pill with spring pop on new roll
                    state.lastDice?.let { (d1, d2) ->
                        val sum = d1 + d2
                        val diceAccent = when {
                            sum == 7 -> CatanPalette.DangerCrimson
                            sum == 6 || sum == 8 -> BurnishedGoldBright
                            else -> CatanPalette.CompassGold
                        }
                        GuildChangePopBox(triggerKey = state.turnNumber to state.lastDice) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (sum == 7) CatanPalette.DangerCrimson.copy(alpha = 0.22f) else CatanPalette.RailCardElevated,
                                border = BorderStroke(1.dp, diceAccent.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("catan_hud_dice_pill"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Casino,
                                        contentDescription = if (isPersian) "آخرین پرتاب تاس" else "Last Roll",
                                        tint = diceAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "$d1 + $d2 = $sum",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = diceAccent,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Target VP Goal Pill
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = CatanPalette.RailCardSurface,
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                        modifier = Modifier.height(30.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isPersian) "هدف ${state.rules.targetVictoryPoints} امتیاز" else "Goal ${state.rules.targetVictoryPoints} VP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BurnishedGoldBright,
                                maxLines = 1,
                            )
                        }
                    }

                    // Longest Road Badge (when claimed)
                    state.longestRoadHolderId?.let { holderId ->
                        val holder = state.playerById(holderId)
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = CatanPalette.RailCardElevated,
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.72f)),
                            modifier = Modifier.height(30.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Route,
                                    contentDescription = CatanStrings.longestRoad(isPersian),
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${holder?.name?.take(8).orEmpty()} (${state.longestRoadLength})",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Largest Army Badge (when claimed)
                    state.largestArmyHolderId?.let { holderId ->
                        val holder = state.playerById(holderId)
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = CatanPalette.RailCardElevated,
                            border = BorderStroke(1.dp, CatanPalette.DevKnightAccent.copy(alpha = 0.85f)),
                            modifier = Modifier.height(30.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MilitaryTech,
                                    contentDescription = CatanStrings.largestArmy(isPersian),
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${holder?.name?.take(8).orEmpty()} (${state.largestArmyCount})",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CatanPalette.WarmIvory,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Harbor Master Badge (when variant active & claimed)
                    if (state.rules.harborMasterEnabled) {
                        state.harborMasterHolderId?.let { holderId ->
                            val holder = state.playerById(holderId)
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = CatanPalette.RailCardElevated,
                                border = BorderStroke(1.dp, CatanPalette.HarborMasterTeal.copy(alpha = 0.88f)),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("catan_hud_harbor_master_pill"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Anchor,
                                        contentDescription = CatanStrings.harborMasterShort(isPersian),
                                        tint = CatanPalette.HarborMasterTeal,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "${holder?.name?.take(8).orEmpty()} (${state.harborMasterPoints})",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CatanPalette.HarborMasterTeal,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f, fill = false))
                }

                GuildTopHudDivider()

                if (onTogglePipHeatmap != null) {
                    GuildTopHudIconButton(
                        icon = Icons.Default.Grain,
                        contentDescription = CatanStrings.pipHeatmapLabel(isPersian),
                        iconTint = if (showPipHeatmap) BurnishedGoldBright else CatanPalette.WarmSubtext,
                        borderColor = if (showPipHeatmap) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.55f),
                        onClick = {
                            haptics.cardTap()
                            onTogglePipHeatmap()
                        },
                        testTag = "catan_hud_heatmap_btn",
                    )
                }

                if (onOpenAnalytics != null) {
                    GuildTopHudIconButton(
                        icon = Icons.Default.BarChart,
                        contentDescription = CatanStrings.tacticalStatsTooltip(isPersian),
                        onClick = {
                            haptics.cardTap()
                            onOpenAnalytics()
                        },
                        testTag = "catan_hud_analytics_btn",
                    )
                }

                if (onOpenLogs != null) {
                    GuildTopHudIconButton(
                        icon = Icons.Default.History,
                        contentDescription = CatanStrings.matchLog(isPersian),
                        onClick = {
                            haptics.cardTap()
                            onOpenLogs()
                        },
                        testTag = "catan_hud_logs_btn",
                    )
                }

                if (isOnline) {
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = if (isPersian) "گفتگو" else "Room Chat",
                        badgeText = if (unreadChatCount > 0) unreadChatCount.coerceAtMost(99).toString() else null,
                        onClick = {
                            haptics.cardTap()
                            onOpenOnlineChat()
                        },
                        testTag = "catan_online_chat_btn",
                    )
                }

                if (onOpenRules != null) {
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = CatanStrings.rulesGuide(isPersian),
                        onClick = {
                            haptics.cardTap()
                            onOpenRules()
                        },
                        testTag = "catan_hud_rules_btn",
                    )
                }

                if (onToggleSound != null) {
                    GuildTopHudIconButton(
                        icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (isPersian) "جلوه‌های صوتی" else "Sound Effects",
                        onClick = {
                            haptics.cardTap()
                            onToggleSound()
                        },
                        testTag = "catan_hud_sound_btn",
                    )
                }

                // Canonical GuildHall Menu Button with standard default testTag = "guild_match_menu_btn"
                GuildTopHudMenuButton(
                    onClick = {
                        haptics.cardTap()
                        onOpenMenu()
                    },
                )
            }
        }
    }
}
