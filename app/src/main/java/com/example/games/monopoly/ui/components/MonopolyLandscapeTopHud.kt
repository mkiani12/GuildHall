package com.example.games.monopoly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.core.ui.GuildTopHudDivider
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.ui.MonopolyStrings

/**
 * Slim single-row Landscape Top HUD styled to match Chinatown's landscape top bar:
 * - Framed Back button
 * - Round + Phase pill
 * - Viewing/Active player Cash + Net Worth pill
 * - Optional Free Parking Jackpot counter
 * - Compact scrollable Player Roster chips
 * - Logs, Online Chat, Rules, Sound Toggle, and Unified Guild Menu button
 */
@Composable
fun MonopolyLandscapeTopHud(
    state: MonopolyGameState,
    viewingPlayerId: String?,
    soundEnabled: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    isPersian: Boolean,
    onBackPressed: () -> Unit,
    onOpenLogs: () -> Unit,
    onShowRules: () -> Unit,
    onOpenChat: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenMatchMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val phase = state.phaseEnum()
    val focusPlayer = state.playerById(viewingPlayerId) ?: state.activePlayer ?: state.players.firstOrNull()
    val netWorth = focusPlayer?.let { MonopolyEngine.calculateNetWorth(state, it.id) } ?: 0

    Surface(
        color = MahoganyInk,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("monopoly_landscape_top_hud"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(DarkLacquerSurface, MahoganyInk)))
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
                    onClick = onBackPressed,
                    testTag = "monopoly_hud_back_btn",
                )

                // Round + Phase badge
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = DarkLacquerSurfaceVariant,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.height(30.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = MonopolyStrings.roundLabel(isPersian, state.roundNumber),
                            color = BurnishedGoldBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    when (phase) {
                                        MonopolyPhase.AUCTION -> LacquerRed
                                        MonopolyPhase.DEBT_RECOVERY -> LacquerRed
                                        else -> ImperialJade
                                    },
                                ),
                        )
                        Text(
                            text = MonopolyStrings.phaseLabel(phase, isPersian),
                            color = WarmIvoryText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }

                // Focus Player Cash + Net Worth
                if (focusPlayer != null) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = ImperialJade.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, ImperialJade.copy(alpha = 0.8f)),
                        modifier = Modifier.height(30.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "$${focusPlayer.cash}",
                                color = BurnishedGoldBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                            )
                            Text(
                                text = "${MonopolyStrings.netWorthLabel(isPersian)} $$netWorth",
                                color = WarmIvoryText.copy(alpha = 0.85f),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Compact Player Roster Strip
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (player in state.players) {
                        val isActive = state.activePlayer?.id == player.id
                        val seatColor = MonopolyPalette.seatColor(player.seatIndex)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) seatColor.copy(alpha = 0.34f) else DarkLacquerSurfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(
                                width = if (isActive) 1.4.dp else 0.8.dp,
                                color = if (isActive) BurnishedGoldBright else seatColor.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier.height(30.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = player.avatarId,
                                    ringColor = seatColor,
                                    size = 20.dp,
                                )
                                Column {
                                    Text(
                                        text = player.name,
                                        color = if (player.bankrupt) WarmIvoryText.copy(alpha = 0.4f) else WarmIvoryText,
                                        fontSize = 9.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    )
                                    Text(
                                        text = if (player.bankrupt) {
                                            MonopolyStrings.bankruptBadge(isPersian)
                                        } else {
                                            "$${player.cash}"
                                        },
                                        color = if (player.bankrupt) LacquerRed else BurnishedGoldBright,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    )
                                }
                            }
                        }
                    }
                }

                GuildTopHudDivider()

                // Right Utility Controls (matching Chinatown topbar)
                GuildTopHudIconButton(
                    icon = Icons.Default.History,
                    contentDescription = MonopolyStrings.logsTitle(isPersian),
                    onClick = onOpenLogs,
                    testTag = "monopoly_hud_logs_btn",
                )
                if (showChatButton) {
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = if (isPersian) "گفتگو" else "Chat",
                        badgeText = if (unreadChatCount > 0) unreadChatCount.coerceAtMost(99).toString() else null,
                        onClick = onOpenChat,
                        testTag = "monopoly_hud_chat_btn",
                    )
                }
                GuildTopHudIconButton(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = MonopolyStrings.rulesTitle(isPersian),
                    onClick = onShowRules,
                    testTag = "monopoly_hud_rules_btn",
                )
                GuildTopHudIconButton(
                    icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (isPersian) "جلوه‌های صوتی" else "Sound Effects",
                    onClick = onToggleSound,
                    testTag = "monopoly_hud_sound_btn",
                )
                GuildTopHudMenuButton(
                    onClick = onOpenMatchMenu,
                    testTag = "monopoly_hud_menu_btn",
                )
            }
        }
    }
}
