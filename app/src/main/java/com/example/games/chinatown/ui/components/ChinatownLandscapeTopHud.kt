package com.example.games.chinatown.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.clanColor
import com.example.core.ui.GuildTopHudDivider
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState

/**
 * Slim single-row Landscape Telemetry Top HUD benchmarked on Risk & Dead of Winter:
 * - Framed Back/Exit button
 * - Compact Year 1–6 Lantern Stepper
 * - Live Phase pill
 * - Viewing Family Cash + Live Projected Yearly Income (+$K/yr)
 * - Compact Clan Status Strip (instant Pass-and-Play switch in Trade, or opens Clans tab)
 * - Logs, Online Chat, Rules, Sound toggle & Guild Menu button
 */
@Composable
fun ChinatownLandscapeTopHud(
    gameState: GameState,
    viewingPlayer: PlayerState,
    soundEnabled: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    unreadLedgerCount: Int = 0,
    onBackPressed: () -> Unit,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    onOpenClansTab: () -> Unit,
    onOpenLogs: () -> Unit = {},
    onShowRules: () -> Unit,
    onOpenChat: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenMatchMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val phase = gameState.phaseEnum()
    val projectedIncome = remember(gameState.boardLots, viewingPlayer.id) {
        ChinatownEngine.projectedIncomeForPlayer(gameState, viewingPlayer.id)
    }
    val canDirectSwitchSeat = gameState.modeEnum() == GameMode.PASS_AND_PLAY && phase == GamePhase.TRADE

    Surface(
        color = MahoganyInk,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chinatown_landscape_top_hud"),
    ) {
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
                )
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
                // 1. Framed Back / Leave button matching right utility tools
                GuildTopHudIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.leaveButton,
                    onClick = onBackPressed,
                    testTag = "chinatown_hud_back_btn",
                )

                // 2. Compact Year 1–6 Lantern Stepper
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = ChinatownPalette.Mahogany_FF3A1A16,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("chinatown_hud_year_track"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = strings.yearBadge(gameState.year),
                            style = TextStyle(
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Black,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(2.dp))
                        for (yr in 1..ChinatownEngine.TOTAL_YEARS) {
                            val isCurrent = yr == gameState.year
                            val isPast = yr < gameState.year
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 9.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> LacquerRed
                                            isPast -> ImperialJade
                                            else -> ChinatownPalette.Sepia_FF5D4837
                                        },
                                    )
                                    .then(
                                        if (isCurrent) {
                                            Modifier.border(1.dp, BurnishedGoldBright, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            )
                        }
                    }
                }

                // 3. Active Phase Pill
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = LacquerRed.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("chinatown_hud_phase_pill"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        Text(
                            text = strings.phaseTitle(phase),
                            style = TextStyle(
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Black,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // 4. Viewing Clan Cash + Live Projected Yearly Income
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = ChinatownPalette.Mahogany_FF2A1D19,
                    border = BorderStroke(1.1.dp, clanColor(viewingPlayer.colorIndex).copy(alpha = 0.85f)),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("chinatown_hud_wealth_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = viewingPlayer.avatarId,
                            ringColor = clanColor(viewingPlayer.colorIndex),
                            size = 22.dp,
                            isActive = true,
                            isBot = viewingPlayer.isBot,
                        )
                        Text(
                            text = strings.formatShortUsd(viewingPlayer.cash),
                            style = TextStyle(
                                fontSize = 11.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Black,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                        )
                        if (projectedIncome > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ImperialJade.copy(alpha = 0.25f),
                                border = BorderStroke(0.7.dp, ChinatownPalette.Emerald_FF7BE0B8),
                                modifier = Modifier.height(18.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                ) {
                                    Text(
                                        text = "+${strings.formatShortUsd(projectedIncome)}",
                                        style = TextStyle(
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = ChinatownPalette.Emerald_FF7BE0B8,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Scrollable Compact Clan Status Strip (middle flexible area)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .testTag("player_dashboard_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    gameState.players.forEach { player ->
                        val isViewer = player.id == viewingPlayer.id
                        val isDone = when (phase) {
                            GamePhase.DEAL_LOTS -> player.lotSelectionDone
                            GamePhase.DRAW_SHOPS -> player.shopsDrawnThisYear
                            GamePhase.TRADE -> player.doneTrading
                            GamePhase.BUILD -> player.doneBuilding
                            GamePhase.INCOME, GamePhase.GAME_OVER -> true
                        }
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                if (canDirectSwitchSeat && !player.isBot && !isViewer) {
                                    onSwitchPassAndPlayPlayer(player.id)
                                } else {
                                    onOpenClansTab()
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isViewer) BurnishedGold.copy(alpha = 0.22f) else ChinatownPalette.Mahogany_FF261A17,
                            border = BorderStroke(
                                width = if (isViewer) 1.2.dp else 0.8.dp,
                                color = if (isViewer) BurnishedGoldBright else clanColor(player.colorIndex).copy(alpha = 0.6f),
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hud_clan_chip_${player.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(clanColor(player.colorIndex)),
                                )
                                Text(
                                    text = player.name.take(7),
                                    style = TextStyle(
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = if (isViewer) FontWeight.Black else FontWeight.SemiBold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = if (isViewer) IvoryCardSurface else ChinatownPalette.Sepia_FFE5D4BE,
                                    maxLines = 1,
                                )
                                if (isDone && phase != GamePhase.INCOME && phase != GamePhase.GAME_OVER) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = ChinatownPalette.Emerald_FF7BE0B8,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle brass hairline separating telemetry from utility tools
                GuildTopHudDivider()

                // 6. Right Quick Utility Icons (uniform framed lacquer buttons + Menu)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (showChatButton) {
                        GuildTopHudIconButton(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = strings.roomChatButtonLabel,
                            onClick = onOpenChat,
                            badgeText = if (unreadChatCount > 0) strings.digits(unreadChatCount.coerceAtMost(99)) else null,
                            testTag = "match_room_chat_button",
                        )
                    }
                    // Match Ledger Logs button with live unread pill badge
                    GuildTopHudIconButton(
                        icon = Icons.Default.History,
                        contentDescription = if (strings.isPersian) "گزارش بازی" else "Match Log",
                        onClick = onOpenLogs,
                        badgeText = if (unreadLedgerCount > 0) {
                            if (unreadLedgerCount > 9) "${strings.digits(9)}+" else strings.digits(unreadLedgerCount)
                        } else {
                            null
                        },
                        badgeTestTag = "chinatown_hud_logs_badge",
                        testTag = "chinatown_hud_logs_btn",
                    )
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = strings.rulesButton,
                        onClick = onShowRules,
                        testTag = "chinatown_hud_rules_btn",
                    )
                    GuildTopHudIconButton(
                        icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (strings.isPersian) "صدا" else "Sound",
                        iconTint = if (soundEnabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                        onClick = onToggleSound,
                        testTag = "chinatown_hud_sound_btn",
                    )
                    GuildTopHudMenuButton(
                        onClick = onOpenMatchMenu,
                        size = 34.dp,
                        badgeCount = if (showChatButton) unreadChatCount else 0,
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
    }
}
