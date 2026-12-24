package com.example.hub

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.firebase.OnlineRoomInvitePlanner
import com.example.core.preparation.GamePreparationToggleCard
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.registry.GameCatalog
import com.example.core.registry.GameDescriptor
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.multiplayer.model.OnlineUiState
import com.example.games.chinatown.viewmodel.FriendsUiSnapshot
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskMatchOptionsPanel
import com.example.games.risk.ui.components.RiskOptionsTagMode

/**
 * Friend candidate shown in the advance room creation & invite modal.
 */
data class InvitableFriendOption(
    val uid: String,
    val displayName: String,
    val avatarId: Int,
    val isOnline: Boolean,
)

/**
 * Confirmed payload emitted by [AdvanceCreateRoomDialog] ONLY AFTER the user picks a game type.
 */
data class RoomCreationRequest(
    val gameId: String,
    val inviteeUidsAndNames: List<Pair<String, String>>,
    val riskVictoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
    val riskSetupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
    val riskRevisedStaticSetup: Boolean = false,
    val riskTroopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    val riskBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    val marsCorporateEra: Boolean = true,
    val marsDraftEnabled: Boolean = true,
    val marsPreludeEnabled: Boolean = false,
    val marsBonusExpansionsEnabled: Boolean = false,
    val preparationStageEnabled: Boolean = false,
)

/**
 * Builds the sorted list of accepted friends eligible for online room invitations
 * (online friends first, excluding any UIDs in [excludeUids]).
 */
fun extractInvitableFriends(
    friendsState: FriendsUiSnapshot,
    myUid: String,
    excludeUids: Set<String> = emptySet(),
): List<InvitableFriendOption> {
    if (myUid.isBlank()) return emptyList()
    val accepted = (friendsState.friendshipsState as? OnlineUiState.Success)
        ?.data
        ?.filter { it.status == "ACCEPTED" }
        .orEmpty()
    return accepted
        .mapNotNull { friendship ->
            val friendUid = friendship.otherUid(myUid)
            if (friendUid.isBlank() || friendUid == myUid || friendUid in excludeUids) return@mapNotNull null
            val profile = friendsState.friendProfiles[friendUid]
            val name = profile?.displayName?.ifBlank { null }
                ?: friendship.otherName(myUid).ifBlank { "Guild Player" }
            val avatarId = profile?.avatarId ?: friendship.otherAvatarId(myUid)
            val isOnline = profile?.isEffectivelyOnline() == true
            InvitableFriendOption(
                uid = friendUid,
                displayName = name,
                avatarId = avatarId,
                isOnline = isOnline,
            )
        }
        .sortedWith(
            compareByDescending<InvitableFriendOption> { if (it.isOnline) 1 else 0 }
                .thenBy { it.displayName.lowercase() }
        )
}

/**
 * Advance Room Creation & Friend Invite Dialog.
 * Ensures the user explicitly picks a game type (and optional game rules & friend invitees) BEFORE
 * any online room document or room invite is created.
 */
@Composable
fun AdvanceCreateRoomDialog(
    friends: List<InvitableFriendOption>,
    initialGameId: String? = null,
    preselectedFriendUids: Set<String> = emptySet(),
    initialRiskVictoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
    initialRiskSetupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
    initialRiskRevisedStaticSetup: Boolean = false,
    initialRiskTroopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    initialRiskBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    initialMarsCorporateEra: Boolean = true,
    initialMarsDraftEnabled: Boolean = true,
    initialMarsPreludeEnabled: Boolean = false,
    initialMarsBonusExpansionsEnabled: Boolean = false,
    initialPreparationStageEnabled: Boolean = false,
    isSubmitting: Boolean = false,
    onConfirm: (RoomCreationRequest) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val fa = strings.isPersian

    var selectedGameId by remember(initialGameId) {
        mutableStateOf(initialGameId?.takeIf { it in GameCatalog.registeredGameIds })
    }
    var selectedFriendUids by remember(preselectedFriendUids, initialGameId) {
        val cap = selectedGameId?.let { OnlineRoomInvitePlanner.maxInviteesForGame(it) } ?: Int.MAX_VALUE
        mutableStateOf(
            friends.map { it.uid }
                .filter { it in preselectedFriendUids }
                .take(cap)
                .toSet()
        )
    }
    var riskVictoryMode by remember(initialRiskVictoryMode) { mutableStateOf(initialRiskVictoryMode) }
    var riskSetupStyle by remember(initialRiskSetupStyle) { mutableStateOf(initialRiskSetupStyle) }
    var riskRevisedStaticSetup by remember(initialRiskRevisedStaticSetup) { mutableStateOf(initialRiskRevisedStaticSetup) }
    var riskTroopLimitMode by remember(initialRiskTroopLimitMode) { mutableStateOf(initialRiskTroopLimitMode) }
    var riskBotDifficulty by remember(initialRiskBotDifficulty) { mutableStateOf(initialRiskBotDifficulty) }
    var marsCorporateEra by remember(initialMarsCorporateEra) { mutableStateOf(initialMarsCorporateEra) }
    var marsDraftEnabled by remember(initialMarsDraftEnabled) { mutableStateOf(initialMarsDraftEnabled) }
    var marsPreludeEnabled by remember(initialMarsPreludeEnabled) { mutableStateOf(initialMarsPreludeEnabled) }
    var marsBonusExpansionsEnabled by remember(initialMarsBonusExpansionsEnabled) { mutableStateOf(initialMarsBonusExpansionsEnabled) }
    var preparationStageEnabled by remember(initialPreparationStageEnabled) { mutableStateOf(initialPreparationStageEnabled) }
    var hasSubmitted by remember { mutableStateOf(false) }

    val selectedGame: GameDescriptor? = remember(selectedGameId) {
        selectedGameId?.let { GameCatalog.gameById(it) }
    }
    val maxInvitees = remember(selectedGameId) {
        selectedGameId?.let { OnlineRoomInvitePlanner.maxInviteesForGame(it) } ?: Int.MAX_VALUE
    }
    val sortedFriends = remember(friends, preselectedFriendUids) {
        friends.sortedWith(
            compareByDescending<InvitableFriendOption> { if (it.uid in preselectedFriendUids) 1 else 0 }
                .thenByDescending { if (it.isOnline) 1 else 0 }
                .thenBy { it.displayName.lowercase() }
        )
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = { if (!isSubmitting && !hasSubmitted) onDismiss() },
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.6.dp, BurnishedGold),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 700.dp)
                .testTag("advance_create_room_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Mahogany & Brass Dialog Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(HubPalette.Mahogany_FF2D1916, MahoganyInk)
                            )
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(BurnishedGold.copy(alpha = 0.2f))
                                .border(1.2.dp, BurnishedGoldBright, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.advanceCreateRoomTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = strings.advanceCreateRoomSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!isSubmitting && !hasSubmitted) onDismiss()
                            },
                            enabled = !isSubmitting && !hasSubmitted,
                            modifier = Modifier.testTag("advance_room_close_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.closeLabel,
                                tint = BurnishedGoldBright,
                            )
                        }
                    }
                }

                // Scrollable Step 1 (Game Type + Advance Options) & Step 2 (Friend Invites)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = strings.advanceStepGameTypeHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (fa) 0.sp else 0.7.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameCatalog.allGames.forEach { game ->
                            val isSelected = game.gameId == selectedGameId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) BurnishedGold else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isSubmitting && !hasSubmitted) {
                                        haptics.cardTap()
                                        selectedGameId = game.gameId
                                        val nextCap = OnlineRoomInvitePlanner.maxInviteesForGame(game.gameId)
                                        if (selectedFriendUids.size > nextCap) {
                                            selectedFriendUids = sortedFriends
                                                .map { it.uid }
                                                .filter { it in selectedFriendUids }
                                                .take(nextCap)
                                                .toSet()
                                        }
                                    }
                                    .testTag("advance_game_option_${game.gameId}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                1.3.dp,
                                                if (isSelected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.65f),
                                                RoundedCornerShape(10.dp),
                                            ),
                                    ) {
                                        com.example.core.ui.AsyncDrawableImage(
                                            resId = game.iconRes,
                                            contentDescription = game.title(fa),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            targetWidthDp = 40.dp,
                                            targetHeightDp = 40.dp,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = game.title(fa),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (fa) {
                                                "${strings.digits(game.minPlayers)} تا ${strings.digits(game.maxPlayers)} بازیکن · ~${strings.digits(game.estimatedMinutes)} دقیقه"
                                            } else {
                                                "${game.minPlayers}–${game.maxPlayers} players · ~${game.estimatedMinutes} min"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    if (isSelected) {
                                        Surface(
                                            shape = CircleShape,
                                            color = ImperialJade,
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = IvoryCardSurface,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Advance Room Configuration Card tailored to the chosen Game Type
                    when (selectedGameId) {
                        GameCatalog.RISK_ID -> {
                            val riskStrings = remember(fa) { RiskStringBundle(fa) }
                            RiskMatchOptionsPanel(
                                options = RiskMatchOptions(
                                    victoryMode = riskVictoryMode,
                                    setupStyle = riskSetupStyle,
                                    revisedStaticSetup = riskRevisedStaticSetup,
                                    troopLimitMode = riskTroopLimitMode,
                                    botDifficulty = riskBotDifficulty,
                                    preparationStageEnabled = preparationStageEnabled,
                                ),
                                playerCount = (selectedFriendUids.size + 1).coerceIn(2, 6),
                                strings = riskStrings,
                                isHostEditable = !isSubmitting && !hasSubmitted,
                                onOptionsChanged = { updated ->
                                    riskVictoryMode = updated.victoryMode
                                    riskSetupStyle = updated.setupStyle
                                    riskRevisedStaticSetup = updated.revisedStaticSetup
                                    riskTroopLimitMode = updated.troopLimitMode
                                    riskBotDifficulty = updated.botDifficulty
                                },
                                showPreparationToggle = false,
                                tagMode = RiskOptionsTagMode.ADVANCE_DIALOG,
                                modifier = Modifier.testTag("advance_risk_options_card"),
                            )
                        }
                        GameCatalog.MARS_ID -> {
                            AdvanceMarsOptionsPanel(
                                corporateEra = marsCorporateEra,
                                draftEnabled = marsDraftEnabled,
                                preludeEnabled = marsPreludeEnabled,
                                bonusExpansionsEnabled = marsBonusExpansionsEnabled,
                                enabled = !isSubmitting && !hasSubmitted,
                                onToggleCorporateEra = {
                                    haptics.cardTap()
                                    marsCorporateEra = it
                                },
                                onToggleDraftEnabled = {
                                    haptics.cardTap()
                                    marsDraftEnabled = it
                                },
                                onTogglePreludeEnabled = {
                                    haptics.cardTap()
                                    marsPreludeEnabled = it
                                },
                                onToggleBonusExpansionsEnabled = {
                                    haptics.cardTap()
                                    marsBonusExpansionsEnabled = it
                                },
                            )
                        }
                        GameCatalog.CHINATOWN_ID -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("advance_chinatown_info_card"),
                            ) {
                                Text(
                                    text = if (fa) {
                                        "قوانین کلاسیک ۶ ساله خیابان مات · نیاز به ۳ تا ۵ بازیکن برای شروع معامله"
                                    } else {
                                        "Classic 6-Year Mott Street rules · Requires 3–5 players to deal Year 1"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        GameCatalog.DEAD_OF_WINTER_ID -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("advance_dow_info_card"),
                            ) {
                                Text(
                                    text = if (fa) {
                                        "بقای نیمه‌همکاری کلنی با کارت‌های چهارراه، بحران مخفی و امکان خائن · ۲ تا ۵ بازیکن (صندلی‌های خالی با بات هوشمند پر می‌شوند)"
                                    } else {
                                        "Semi-cooperative colony survival with Crossroads, secret objectives & Betrayer tension · 2–5 players (open seats can be filled with AI bots)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        GameCatalog.SHELEM_ID -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("advance_shelem_info_card"),
                            ) {
                                Text(
                                    text = if (fa) {
                                        "شلم رسمی با خوانش، زمین (بانک)، حکم و جوکر · پشتیبانی از میزهای ۳ نفره، ۴ نفره تیمی و ۵ نفره (میزبان قوانین را در اتاق تنظیم می‌کند)"
                                    } else {
                                        "Authentic Persian Shelem with bidding, widow exchange, trumps & optional Jokers · Supports 3P, 4P Partnership & 5P tables"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        GameCatalog.HOKM_ID,
                        GameCatalog.HEARTS_ID,
                        GameCatalog.HAFT_KHABIS_ID,
                        GameCatalog.MONOPOLY_ID,
                        GameCatalog.CATAN_ID,
                        GameCatalog.POWERGRID_ID -> {
                            val summaryText = when (selectedGameId) {
                                GameCatalog.POWERGRID_ID -> if (fa) {
                                    "شبکه برق با مزایده نیروگاه، بازار سوخت، ساخت شبکه و برق‌رسانی به ۱۷ شهر · ۲ تا ۶ بازیکن · نقشه آلمان"
                                } else {
                                    "Power Grid with plant auctions, fuel markets, network building & powering 17 cities · 2–6 players · Germany map"
                                }
                                GameCatalog.HOKM_ID -> if (fa) {
                                    "حکم ۴ نفره تیمی با کُت، حاکم‌کُتی و بام · جای صندلی‌های خالی با بات پر می‌شود"
                                } else {
                                    "4-Player Partnership Hokm with Kot, Hakem-Koti & Baam · Open seats auto-fill with smart bots"
                                }
                                GameCatalog.HEARTS_ID -> if (fa) {
                                    "هارتس کلاسیک با پاس کارت، بی‌بی پیک و شلیک به ماه · ۴ بازیکن روی میز مخملی"
                                } else {
                                    "Classic 4-Player Hearts with card passing, Queen of Spades & Shoot the Moon"
                                }
                                GameCatalog.MONOPOLY_ID -> if (fa) {
                                    "مونوپولی کلاسیک آتلانتیک سیتی با مزایده زنده، معامله روی نقشه و خانه/هتل · ۲ تا ۶ بازیکن"
                                } else {
                                    "Classic Atlantic City Monopoly with live auctions, tap-on-board trades & houses/hotels · 2–6 players"
                                }
                                GameCatalog.CATAN_ID -> if (fa) {
                                    "کاتان کلاسیک روی جزیره ۱۹خانه‌ای با ساخت مستقیم روی نقشه، تجارت بندری و کارت توسعه · ۳ تا ۴ بازیکن"
                                } else {
                                    "Classic 19-hex Catan Island with tap-on-board building, harbor trading & Development Cards · 3–4 players"
                                }
                                else -> if (fa) {
                                    "هفت خبیث پرتحرک با کارت‌های جریمه و تغییر خال · ۲ تا ۵ بازیکن"
                                } else {
                                    "Fast-paced Haft Khabis with stackable draw penalties & wild suit calls · 2–5 players"
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("advance_card_game_info_card"),
                            ) {
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }

                    if (selectedGameId != null) {
                        GamePreparationToggleCard(
                            enabled = preparationStageEnabled,
                            canEdit = true,
                            isPersian = fa,
                            onToggle = { preparationStageEnabled = it },
                            switchTestTag = "advance_room_prep_toggle_switch",
                        )
                    }

                    if (sortedFriends.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = strings.advanceStepInviteFriendsHeader,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (fa) 0.sp else 0.7.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (selectedGame != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                                ) {
                                    Text(
                                        text = "${strings.digits(selectedFriendUids.size)}/${strings.digits(maxInvitees)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            sortedFriends.forEach { friend ->
                                val isChecked = friend.uid in selectedFriendUids
                                val canAddMore = isChecked || selectedFriendUids.size < maxInvitees
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isChecked) {
                                        ImperialJade.copy(alpha = 0.12f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        width = if (isChecked) 1.4.dp else 1.dp,
                                        color = if (isChecked) ImperialJade else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isSubmitting && !hasSubmitted && canAddMore) {
                                            haptics.cardTap()
                                            selectedFriendUids = if (isChecked) {
                                                selectedFriendUids - friend.uid
                                            } else {
                                                selectedFriendUids + friend.uid
                                            }
                                        }
                                        .testTag("advance_invite_friend_${friend.uid}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box {
                                            PixelAvatarMedallion(
                                                avatarId = friend.avatarId,
                                                ringColor = if (friend.isOnline) ImperialJade else MaterialTheme.colorScheme.outline,
                                                size = 34.dp,
                                                isActive = friend.isOnline,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (friend.isOnline) ImperialJade else MaterialTheme.colorScheme.outline
                                                    )
                                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = friend.displayName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (friend.isOnline) strings.statusOnlineLabel else strings.statusOfflineLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (friend.isOnline) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = null,
                                            enabled = !isSubmitting && !hasSubmitted && canAddMore,
                                            colors = CheckboxDefaults.colors(checkedColor = ImperialJade),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                // Sticky Footer: Hint + Cancel + Confirm Create/Invite
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (selectedGameId == null) {
                        Text(
                            text = strings.advanceSelectGameFirstHint,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = LacquerRed,
                            modifier = Modifier.testTag("advance_select_game_hint"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { if (!isSubmitting && !hasSubmitted) onDismiss() },
                            enabled = !isSubmitting && !hasSubmitted,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("advance_room_cancel_btn"),
                        ) {
                            Text(strings.cancelLabel)
                        }

                        Button(
                            onClick = {
                                val chosenGame = selectedGameId ?: return@Button
                                if (isSubmitting || hasSubmitted) return@Button
                                hasSubmitted = true
                                haptics.milestoneConfirm()
                                val pickedPairs = sortedFriends
                                    .filter { it.uid in selectedFriendUids }
                                    .take(OnlineRoomInvitePlanner.maxInviteesForGame(chosenGame))
                                    .map { it.uid to it.displayName }
                                onConfirm(
                                    RoomCreationRequest(
                                        gameId = chosenGame,
                                        inviteeUidsAndNames = pickedPairs,
                                        riskVictoryMode = riskVictoryMode,
                                        riskSetupStyle = riskSetupStyle,
                                        riskRevisedStaticSetup = riskRevisedStaticSetup,
                                        riskTroopLimitMode = riskTroopLimitMode,
                                        riskBotDifficulty = riskBotDifficulty,
                                        marsCorporateEra = marsCorporateEra,
                                        marsDraftEnabled = marsDraftEnabled,
                                        marsPreludeEnabled = marsPreludeEnabled,
                                        marsBonusExpansionsEnabled = marsBonusExpansionsEnabled,
                                        preparationStageEnabled = preparationStageEnabled,
                                    )
                                )
                            },
                            enabled = selectedGameId != null && !isSubmitting && !hasSubmitted,
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("confirm_create_and_invite_btn"),
                        ) {
                            if (isSubmitting || hasSubmitted) {
                                CircularProgressIndicator(
                                    color = IvoryCardSurface,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                val inviteCount = if (selectedGameId != null) {
                                    minOf(selectedFriendUids.size, maxInvitees)
                                } else {
                                    selectedFriendUids.size
                                }
                                Text(
                                    text = if (inviteCount > 0) {
                                        String.format(
                                            strings.advanceCreateRoomAndInviteCountFormat,
                                            strings.digits(inviteCount),
                                        )
                                    } else {
                                        strings.advanceCreateRoomOnlyButton
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvanceMarsOptionsPanel(
    corporateEra: Boolean,
    draftEnabled: Boolean,
    preludeEnabled: Boolean,
    bonusExpansionsEnabled: Boolean,
    enabled: Boolean,
    onToggleCorporateEra: (Boolean) -> Unit,
    onToggleDraftEnabled: (Boolean) -> Unit,
    onTogglePreludeEnabled: (Boolean) -> Unit,
    onToggleBonusExpansionsEnabled: (Boolean) -> Unit,
) {
    val fa = LocalAppStrings.current.isPersian
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("advance_mars_options_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (fa) "عصر شرکت‌ها (۲۰۸ کارت)" else "Corporate Era (208 Cards)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (fa) "پروژه‌ها و شرکت‌های پیشرفته اقتصادی" else "Full economy projects & advanced corporations",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = corporateEra,
                    enabled = enabled,
                    onCheckedChange = onToggleCorporateEra,
                    modifier = Modifier.testTag("advance_mars_corp_era_switch"),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (fa) "درفت پژوهش" else "Research Drafting",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (fa) "دست‌به‌دست کردن کارت‌ها در هر نسل" else "Pass-and-pick project cards each generation",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = draftEnabled,
                    enabled = enabled,
                    onCheckedChange = onToggleDraftEnabled,
                    modifier = Modifier.testTag("advance_mars_draft_switch"),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (fa) "بسته الحاقی پیش‌درآمد (Prelude)" else "Prelude Expansion (+35 Preludes, +5 Corps)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (fa) "انتخاب ۲ پیش‌درآمد در شروع · ۵ شرکت و ۷ کارت جدید" else "Pick 2 free Prelude cards at setup · 5 Corps & 7 Projects",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preludeEnabled,
                    enabled = enabled,
                    onCheckedChange = onTogglePreludeEnabled,
                    modifier = Modifier.testTag("advance_mars_prelude_switch"),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (fa) "کارت‌های تبلیغاتی و الحاقی (+۵۵ کارت، +۷ شرکت)" else "Promo & Expansion Cards (+55 Cards, +7 Corps)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (fa) "کارت‌های Promo، مستعمرات، تورمویل، ونوس و ۵ پیش‌درآمد اضافی" else "Promos, Colonies, Venus Next, Turmoil corps & 5 bonus Preludes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = bonusExpansionsEnabled,
                    enabled = enabled,
                    onCheckedChange = onToggleBonusExpansionsEnabled,
                    modifier = Modifier.testTag("advance_mars_expansions_switch"),
                )
            }
        }
    }
}
