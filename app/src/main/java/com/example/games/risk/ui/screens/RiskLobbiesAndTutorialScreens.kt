package com.example.games.risk.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.ImperialJadeLight
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LacquerRedDark
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.PressableTabletopCard
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.core.ui.TranslucentObsidianChip
import com.example.core.voice.NearbyHostVoicePolicyCard
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import com.example.games.risk.ui.riskFactionName

private fun riskRequiredNearbyPermissions(): Array<String> =
    NearbyRadioHelper.requiredPermissionsForSdk(Build.VERSION.SDK_INT).toTypedArray()

private data class RiskOptionVisual<T>(
    val value: T,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val badge: String? = null,
)

@Composable
private fun RiskWarRoomHeader(
    title: String,
    subtitle: String,
    badgeText: String,
    leadingIcon: ImageVector,
    backTestTag: String,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val headerShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, headerShape)
            .clip(headerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1F110E),
                        Color(0xFF391412),
                        Color(0xFF1A0E0C),
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        BurnishedGold.copy(alpha = 0.45f),
                        BurnishedGoldBright.copy(alpha = 0.85f),
                    )
                ),
                shape = headerShape,
            ),
    ) {
        GildedCornerOrnamentCanvas(
            modifier = Modifier
                .matchParentSize()
                .statusBarsPadding(),
            color = BurnishedGoldBright.copy(alpha = 0.55f),
            inset = 10.dp,
            armLength = 12.dp,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MahoganyInk.copy(alpha = 0.88f),
                border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                modifier = Modifier.size(48.dp),
            ) {
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(backTestTag),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = appStrings.backLabel,
                        tint = IvoryCardSurface,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (appStrings.isPersian) 0.sp else 1.1.sp,
                        ),
                        color = BurnishedGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    ),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            TranslucentObsidianChip(
                borderColor = BurnishedGoldBright.copy(alpha = 0.72f),
                backgroundColor = Color(0xCC120908),
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RiskSectionHeading(
    title: String,
    icon: ImageVector,
    isPersian: Boolean,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = LacquerRed.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
            modifier = Modifier.size(28.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (isPersian) 0.sp else 0.9.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/**
 * Pass-and-Play / Solo vs Tactical Bots War Room Lobby for Risk: Global Conquest.
 */
@Composable
fun RiskPassAndPlayLobbyScreen(
    seats: List<LobbySeat>,
    victoryMode: RiskVictoryMode,
    setupStyle: RiskSetupStyle,
    botDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    bannerMessage: String?,
    onSelectVictoryMode: (RiskVictoryMode) -> Unit,
    onSelectSetupStyle: (RiskSetupStyle) -> Unit,
    onSelectBotDifficulty: (RiskBotDifficulty) -> Unit = {},
    onUpdateSeatName: (String, String) -> Unit,
    onCycleSeatColor: (String) -> Unit,
    onUpdateSeatAvatar: (String, Int) -> Unit,
    onToggleSeatBot: (String) -> Unit,
    onCycleSeatBotDifficulty: (String) -> Unit = {},
    onAddSeat: () -> Unit,
    onRemoveSeat: (String) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    var editingAvatarSeat by remember { mutableStateOf<LobbySeat?>(null) }

    val botCount = seats.count { it.isBot }
    val humanCount = seats.size - botCount

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = if (isDark) Color(0xF5180E0C) else MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 14.dp,
                border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.victoryModeTitle(victoryMode),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (strings.isPersian) {
                                "${strings.digits(humanCount)} بازیکن · ${strings.digits(botCount)} ربات"
                            } else {
                                "$humanCount Human · $botCount Bot"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            onStartMatch()
                        },
                        enabled = seats.size in 2..6,
                        cornerRadius = 16.dp,
                        contentPaddingVertical = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .heightIn(min = 54.dp)
                            .testTag("risk_start_pnp_match_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = strings.startConquest,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                            ),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
    ) { padding ->
        TabletopAtmosphereBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RiskWarRoomHeader(
                    title = strings.passAndPlayTitle,
                    subtitle = if (strings.isPersian) "اتاق جنگ کمپین · ریسک" else "CAMPAIGN WAR ROOM · RISK",
                    badgeText = "${strings.digits(seats.size)}/6",
                    leadingIcon = Icons.Default.MilitaryTech,
                    backTestTag = "risk_pnp_back_btn",
                    onBack = onBack,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .widthIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    if (bannerMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.2.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = bannerMessage,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }

                    // 1. Victory Mode Selector
                    RiskModeOptionSection(
                        header = strings.victoryModeHeader,
                        headerIcon = Icons.Default.EmojiEvents,
                        options = listOf(
                            RiskOptionVisual(
                                value = RiskVictoryMode.WORLD_DOMINATION,
                                title = strings.victoryModeTitle(RiskVictoryMode.WORLD_DOMINATION),
                                description = strings.victoryModeDesc(RiskVictoryMode.WORLD_DOMINATION),
                                icon = Icons.Default.Public,
                                badge = if (strings.isPersian) "کلاسیک" else "CLASSIC",
                            ),
                            RiskOptionVisual(
                                value = RiskVictoryMode.SECRET_MISSIONS,
                                title = strings.victoryModeTitle(RiskVictoryMode.SECRET_MISSIONS),
                                description = strings.victoryModeDesc(RiskVictoryMode.SECRET_MISSIONS),
                                icon = Icons.Default.Visibility,
                                badge = if (strings.isPersian) "محرمانه" else "COVERT",
                            ),
                            RiskOptionVisual(
                                value = RiskVictoryMode.REVISED_COMMAND_ROOM,
                                title = strings.victoryModeTitle(RiskVictoryMode.REVISED_COMMAND_ROOM),
                                description = strings.victoryModeDesc(RiskVictoryMode.REVISED_COMMAND_ROOM),
                                icon = Icons.Default.MilitaryTech,
                                badge = if (strings.isPersian) "پایتخت‌ها" else "CAPITALS",
                            ),
                        ),
                        selected = victoryMode,
                        onSelect = {
                            haptics.cardTap()
                            onSelectVictoryMode(it)
                        },
                        tagPrefix = "risk_victory_mode",
                    )

                    // 2. Setup Style Selector OR Revised Edition Briefing
                    if (victoryMode == RiskVictoryMode.REVISED_COMMAND_ROOM) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDark) Color(0xFF281912) else BurnishedGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.3.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = BurnishedGold.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, BurnishedGoldBright),
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = strings.revisedSetupNote,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 19.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        RiskModeOptionSection(
                            header = strings.setupStyleHeader,
                            headerIcon = Icons.Default.Map,
                            options = listOf(
                                RiskOptionVisual(
                                    value = RiskSetupStyle.AUTO_DEAL,
                                    title = strings.setupStyleTitle(RiskSetupStyle.AUTO_DEAL),
                                    description = strings.setupStyleDesc(RiskSetupStyle.AUTO_DEAL),
                                    icon = Icons.Default.AutoAwesome,
                                ),
                                RiskOptionVisual(
                                    value = RiskSetupStyle.MANUAL_DRAFT,
                                    title = strings.setupStyleTitle(RiskSetupStyle.MANUAL_DRAFT),
                                    description = strings.setupStyleDesc(RiskSetupStyle.MANUAL_DRAFT),
                                    icon = Icons.Default.Map,
                                ),
                            ),
                            selected = setupStyle,
                            onSelect = {
                                haptics.cardTap()
                                onSelectSetupStyle(it)
                            },
                            tagPrefix = "risk_setup_style",
                        )
                    }

                    // 3. Global Bot Intelligence Selector (Easy / Medium / Hard)
                    RiskBotDifficultySelectorSection(
                        header = strings.botDifficultyHeader,
                        selected = botDifficulty,
                        isPersian = strings.isPersian,
                        onSelect = {
                            haptics.cardTap()
                            onSelectBotDifficulty(it)
                        },
                        tagPrefix = "risk_bot_difficulty",
                    )

                    BrassOrnamentDivider()

                    // 4. Commanders Roster (2..6)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RiskSectionHeading(
                            title = "${strings.commandersHeader} (${strings.digits(seats.size)}/6)",
                            icon = Icons.Default.Groups,
                            isPersian = strings.isPersian,
                            trailing = if (seats.size < 6) {
                                {
                                    Surface(
                                        onClick = {
                                            haptics.cardTap()
                                            onAddSeat()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = LacquerRed.copy(alpha = 0.14f),
                                        border = BorderStroke(1.2.dp, BurnishedGold),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("risk_add_commander_btn"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = strings.addCommander,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            } else {
                                null
                            },
                        )

                        Text(
                            text = strings.fillWithBotsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            seats.forEachIndexed { idx, seat ->
                                RiskCommanderSeatCard(
                                    seat = seat,
                                    index = idx,
                                    defaultBotDifficulty = botDifficulty,
                                    canRemove = seats.size > 2,
                                    strings = strings,
                                    onUpdateName = { onUpdateSeatName(seat.id, it) },
                                    onCycleColor = {
                                        haptics.cardTap()
                                        onCycleSeatColor(seat.id)
                                    },
                                    onEditAvatar = { editingAvatarSeat = seat },
                                    onToggleBot = {
                                        haptics.cardTap()
                                        onToggleSeatBot(seat.id)
                                    },
                                    onCycleBotDifficulty = {
                                        haptics.cardTap()
                                        onCycleSeatBotDifficulty(seat.id)
                                    },
                                    onRemove = {
                                        haptics.cardTap()
                                        onRemoveSeat(seat.id)
                                    },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }

    editingAvatarSeat?.let { seat ->
        ProfileAvatarPickerDialog(
            currentName = seat.name,
            currentAvatarId = seat.avatarId,
            onSave = { newName, newAvatar ->
                onUpdateSeatName(seat.id, newName)
                onUpdateSeatAvatar(seat.id, newAvatar)
                editingAvatarSeat = null
            },
            onDismiss = { editingAvatarSeat = null },
        )
    }
}

@Composable
private fun <T> RiskModeOptionSection(
    header: String,
    headerIcon: ImageVector,
    options: List<RiskOptionVisual<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String,
) {
    val isPersian = LocalAppStrings.current.isPersian
    val isDark = LocalIsDarkTheme.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RiskSectionHeading(
            title = header,
            icon = headerIcon,
            isPersian = isPersian,
        )

        if (options.size <= 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                options.forEachIndexed { idx, option ->
                    val isSelected = option.value == selected
                    val containerColor = when {
                        isSelected && isDark -> Color(0xFF311914)
                        isSelected -> Color(0xFFFBF3E4)
                        isDark -> Color(0xFF1D1311)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val borderBrush = if (isSelected) {
                        Brush.linearGradient(listOf(BurnishedGoldBright, BurnishedGold, BurnishedGoldBright))
                    } else {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                            )
                        )
                    }

                    PressableTabletopCard(
                        onClick = { onSelect(option.value) },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = containerColor,
                        borderBrush = borderBrush,
                        borderWidth = if (isSelected) 2.dp else 1.dp,
                        elevation = if (isSelected) 8.dp else 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("${tagPrefix}_$idx"),
                    ) {
                        if (isSelected) {
                            GildedCornerOrnamentCanvas(
                                modifier = Modifier.matchParentSize(),
                                color = BurnishedGoldBright.copy(alpha = 0.5f),
                                inset = 7.dp,
                                armLength = 10.dp,
                                strokeWidth = 1.2.dp,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) LacquerRed else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    ),
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = option.icon,
                                            contentDescription = null,
                                            tint = if (isSelected) IvoryCardSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BurnishedGoldBright,
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MahoganyInk,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                options.forEachIndexed { idx, option ->
                    val isSelected = option.value == selected
                    val containerColor = when {
                        isSelected && isDark -> Color(0xFF311914)
                        isSelected -> Color(0xFFFBF3E4)
                        isDark -> Color(0xFF1D1311)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val borderBrush = if (isSelected) {
                        Brush.linearGradient(listOf(BurnishedGoldBright, BurnishedGold, BurnishedGoldBright))
                    } else {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                            )
                        )
                    }

                    PressableTabletopCard(
                        onClick = { onSelect(option.value) },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = containerColor,
                        borderBrush = borderBrush,
                        borderWidth = if (isSelected) 2.dp else 1.dp,
                        elevation = if (isSelected) 8.dp else 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${tagPrefix}_$idx"),
                    ) {
                        if (isSelected) {
                            GildedCornerOrnamentCanvas(
                                modifier = Modifier.matchParentSize(),
                                color = BurnishedGoldBright.copy(alpha = 0.45f),
                                inset = 7.dp,
                                armLength = 10.dp,
                                strokeWidth = 1.2.dp,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) LacquerRed else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isSelected) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier.size(46.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) IvoryCardSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = option.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (option.badge != null) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isSelected) {
                                                BurnishedGold.copy(alpha = 0.22f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            border = BorderStroke(
                                                0.8.dp,
                                                if (isSelected) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            ),
                                        ) {
                                            Text(
                                                text = option.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = if (isPersian) 0.sp else 0.7.sp,
                                                ),
                                                color = if (isSelected) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) BurnishedGoldBright else Color.Transparent
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isSelected) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MahoganyInk,
                                        modifier = Modifier.size(16.dp),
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
private fun RiskBotDifficultySelectorSection(
    header: String,
    selected: RiskBotDifficulty,
    isPersian: Boolean,
    onSelect: (RiskBotDifficulty) -> Unit,
    tagPrefix: String,
) {
    val isDark = LocalIsDarkTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RiskSectionHeading(
            title = header,
            icon = Icons.Default.SmartToy,
            isPersian = isPersian,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RiskBotDifficulty.entries.forEachIndexed { idx, diff ->
                val isSelected = diff == selected
                val accent = when (diff) {
                    RiskBotDifficulty.EASY -> ImperialJade
                    RiskBotDifficulty.MEDIUM -> BurnishedGold
                    RiskBotDifficulty.HARD -> LacquerRed
                }
                val tierDots = idx + 1
                val containerColor = when {
                    isSelected && isDark -> accent.copy(alpha = 0.22f)
                    isSelected -> accent.copy(alpha = 0.12f)
                    isDark -> Color(0xFF1D1311)
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderBrush = if (isSelected) {
                    Brush.linearGradient(listOf(accent, BurnishedGoldBright, accent))
                } else {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        )
                    )
                }

                PressableTabletopCard(
                    onClick = { onSelect(diff) },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = containerColor,
                    borderBrush = borderBrush,
                    borderWidth = if (isSelected) 2.dp else 1.dp,
                    elevation = if (isSelected) 7.dp else 2.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("${tagPrefix}_$idx"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(if (isSelected) accent else accent.copy(alpha = 0.35f)),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    repeat(3) { dotIdx ->
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (dotIdx < tierDots) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                                ),
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = diff.title(isPersian),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = diff.description(isPersian),
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RiskCommanderSeatCard(
    seat: LobbySeat,
    index: Int,
    defaultBotDifficulty: RiskBotDifficulty,
    canRemove: Boolean,
    strings: RiskStringBundle,
    onUpdateName: (String) -> Unit,
    onCycleColor: () -> Unit,
    onEditAvatar: () -> Unit,
    onToggleBot: () -> Unit,
    onCycleBotDifficulty: () -> Unit,
    onRemove: () -> Unit,
) {
    val factionColor = riskFactionColor(seat.colorIndex)
    val isDark = LocalIsDarkTheme.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) Color(0xFF1F1412) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.3.dp, factionColor.copy(alpha = 0.65f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(factionColor),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onEditAvatar() },
                        contentAlignment = Alignment.Center,
                    ) {
                        PixelAvatarMedallion(
                            avatarId = seat.avatarId,
                            ringColor = factionColor,
                            size = 44.dp,
                        )
                    }

                    OutlinedTextField(
                        value = seat.name,
                        onValueChange = onUpdateName,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("risk_seat_name_$index"),
                    )

                    if (canRemove) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("risk_remove_seat_$index"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = if (strings.isPersian) "حذف" else "Remove",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onCycleColor,
                        shape = RoundedCornerShape(999.dp),
                        color = factionColor,
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("risk_seat_color_$index"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = riskFactionName(seat.colorIndex, strings.isPersian),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleBot,
                        shape = RoundedCornerShape(999.dp),
                        color = if (seat.isBot) ImperialJade.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (seat.isBot) ImperialJade else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("risk_seat_bot_toggle_$index"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                                contentDescription = null,
                                tint = if (seat.isBot) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (seat.isBot) strings.botLabel else strings.humanLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (seat.isBot) {
                        val overrideDiff = seat.botDifficulty?.let { RiskBotDifficulty.fromNameSafe(it) }
                        val effectiveDiff = overrideDiff ?: defaultBotDifficulty
                        val diffAccent = when (effectiveDiff) {
                            RiskBotDifficulty.EASY -> ImperialJade
                            RiskBotDifficulty.MEDIUM -> BurnishedGold
                            RiskBotDifficulty.HARD -> LacquerRed
                        }
                        val label = if (overrideDiff == null) {
                            "${strings.botDifficultyMatchDefault}: ${defaultBotDifficulty.title(strings.isPersian)}"
                        } else {
                            overrideDiff.title(strings.isPersian)
                        }
                        Surface(
                            onClick = onCycleBotDifficulty,
                            shape = RoundedCornerShape(999.dp),
                            color = if (overrideDiff != null) diffAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (overrideDiff != null) 1.5.dp else 1.dp,
                                color = if (overrideDiff != null) diffAccent else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("risk_seat_bot_diff_$index"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (overrideDiff != null) diffAccent else MaterialTheme.colorScheme.onSurface,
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
}

/**
 * Nearby Local Bluetooth / Wi-Fi Direct War Table for Risk: Global Conquest.
 */
@Composable
fun RiskNearbyLobbyScreen(
    displayName: String,
    nearbyState: NearbyConnectionUiState,
    roster: List<LobbySeat>,
    victoryMode: RiskVictoryMode,
    setupStyle: RiskSetupStyle,
    botDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    voiceChatEnabled: Boolean = true,
    onToggleVoiceChat: (Boolean) -> Unit = {},
    onSelectVictoryMode: (RiskVictoryMode) -> Unit,
    onSelectSetupStyle: (RiskSetupStyle) -> Unit,
    onSelectBotDifficulty: (RiskBotDifficulty) -> Unit = {},
    onStartHosting: () -> Unit,
    onStartScanning: () -> Unit,
    onConnectToTable: (String, String) -> Unit,
    onStartMatchAsHost: () -> Unit,
    onStopAndBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (NearbyRadioHelper.hasAllRequiredPermissions(context)) {
            permissionDeniedNote = false
            pendingAction?.invoke()
        } else {
            permissionDeniedNote = true
        }
        pendingAction = null
    }

    fun runWithPerms(action: () -> Unit) {
        if (NearbyRadioHelper.hasAllRequiredPermissions(context)) {
            permissionDeniedNote = false
            action()
        } else {
            pendingAction = action
            permLauncher.launch(riskRequiredNearbyPermissions())
        }
    }

    BackHandler(onBack = onStopAndBack)

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        TabletopAtmosphereBackground {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RiskWarRoomHeader(
                    title = strings.nearbyLobbyTitle,
                    subtitle = if (strings.isPersian) "میز نزدیک · بلوتوث و وای‌فای" else "NEARBY WAR TABLE · LAN / BT",
                    badgeText = "${strings.digits(roster.size)}/6",
                    leadingIcon = Icons.Default.BluetoothConnected,
                    backTestTag = "risk_nearby_back_btn",
                    onBack = onStopAndBack,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .widthIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(
                        color = if (isDark) Color(0xFF1F1412) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.4.dp, BurnishedGold),
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                LiveBeaconDot(
                                    color = if (nearbyState.role == NearbyRole.IDLE) BurnishedGold else ImperialJadeLight,
                                    size = 8.dp,
                                )
                                Text(
                                    text = nearbyState.statusMessage,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (permissionDeniedNote) {
                                Text(
                                    text = if (strings.isPersian) "دسترسی بلوتوث و دستگاه‌های نزدیک وای‌فای برای یافتن میزهای محلی لازم است." else "Bluetooth & Nearby Wi-Fi permissions are required to host or discover local tables.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                }
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("risk_nearby_open_app_settings_btn"),
                                ) {
                                    Text(if (strings.isPersian) "باز کردن تنظیمات برنامه" else "Open App Permissions")
                                }
                            }
                            if (nearbyState.errorMessage != null) {
                                Text(
                                    text = nearbyState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("risk_nearby_open_bluetooth_settings_btn"),
                                    ) {
                                        Text(if (strings.isPersian) "تنظیمات بلوتوث" else "Bluetooth")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("risk_nearby_open_wifi_settings_btn"),
                                    ) {
                                        Text(if (strings.isPersian) "تنظیمات وای‌فای" else "Wi-Fi")
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                BeveledLacquerCtaButton(
                                    onClick = {
                                        haptics.cardTap()
                                        runWithPerms(onStartHosting)
                                    },
                                    shimmer = false,
                                    cornerRadius = 14.dp,
                                    contentPaddingHorizontal = 10.dp,
                                    contentPaddingVertical = 10.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("risk_nearby_host_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WifiTethering,
                                        contentDescription = null,
                                        tint = IvoryCardSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (strings.isPersian) "میزبانی میز" else "Host Table",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BeveledLacquerCtaButton(
                                    onClick = {
                                        haptics.cardTap()
                                        runWithPerms(onStartScanning)
                                    },
                                    shimmer = false,
                                    accentStart = ImperialJadeLight,
                                    accentEnd = ImperialJade,
                                    bevelBottomColor = Color(0xFF0A3323),
                                    cornerRadius = 14.dp,
                                    contentPaddingHorizontal = 10.dp,
                                    contentPaddingVertical = 10.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("risk_nearby_scan_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = IvoryCardSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (strings.isPersian) "جستجوی میز" else "Join Table",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Host-configurable Local Voice Chat policy (Nearby lobby only before match launch)
                    NearbyHostVoicePolicyCard(
                        isHost = nearbyState.role == NearbyRole.HOST,
                        isConnectedToHost = nearbyState.role == NearbyRole.GUEST && nearbyState.hostEndpointId != null,
                        voiceChatEnabled = voiceChatEnabled,
                        isPersian = strings.isPersian,
                        onToggleVoiceChat = onToggleVoiceChat,
                    )

                    if (nearbyState.role == NearbyRole.HOST) {
                        RiskModeOptionSection(
                            header = strings.victoryModeHeader,
                            headerIcon = Icons.Default.EmojiEvents,
                            options = listOf(
                                RiskOptionVisual(
                                    RiskVictoryMode.WORLD_DOMINATION,
                                    strings.victoryModeTitle(RiskVictoryMode.WORLD_DOMINATION),
                                    strings.victoryModeDesc(RiskVictoryMode.WORLD_DOMINATION),
                                    Icons.Default.Public,
                                    if (strings.isPersian) "کلاسیک" else "CLASSIC",
                                ),
                                RiskOptionVisual(
                                    RiskVictoryMode.SECRET_MISSIONS,
                                    strings.victoryModeTitle(RiskVictoryMode.SECRET_MISSIONS),
                                    strings.victoryModeDesc(RiskVictoryMode.SECRET_MISSIONS),
                                    Icons.Default.Visibility,
                                    if (strings.isPersian) "محرمانه" else "COVERT",
                                ),
                                RiskOptionVisual(
                                    RiskVictoryMode.REVISED_COMMAND_ROOM,
                                    strings.victoryModeTitle(RiskVictoryMode.REVISED_COMMAND_ROOM),
                                    strings.victoryModeDesc(RiskVictoryMode.REVISED_COMMAND_ROOM),
                                    Icons.Default.MilitaryTech,
                                    if (strings.isPersian) "پایتخت‌ها" else "CAPITALS",
                                ),
                            ),
                            selected = victoryMode,
                            onSelect = onSelectVictoryMode,
                            tagPrefix = "risk_nearby_victory",
                        )
                        if (victoryMode == RiskVictoryMode.REVISED_COMMAND_ROOM) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isDark) Color(0xFF281912) else BurnishedGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = strings.revisedSetupNote,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            RiskModeOptionSection(
                                header = strings.setupStyleHeader,
                                headerIcon = Icons.Default.Map,
                                options = listOf(
                                    RiskOptionVisual(
                                        RiskSetupStyle.AUTO_DEAL,
                                        strings.setupStyleTitle(RiskSetupStyle.AUTO_DEAL),
                                        strings.setupStyleDesc(RiskSetupStyle.AUTO_DEAL),
                                        Icons.Default.AutoAwesome,
                                    ),
                                    RiskOptionVisual(
                                        RiskSetupStyle.MANUAL_DRAFT,
                                        strings.setupStyleTitle(RiskSetupStyle.MANUAL_DRAFT),
                                        strings.setupStyleDesc(RiskSetupStyle.MANUAL_DRAFT),
                                        Icons.Default.Map,
                                    ),
                                ),
                                selected = setupStyle,
                                onSelect = onSelectSetupStyle,
                                tagPrefix = "risk_nearby_setup",
                            )
                        }
                        RiskBotDifficultySelectorSection(
                            header = strings.botDifficultyHeader,
                            selected = botDifficulty,
                            isPersian = strings.isPersian,
                            onSelect = {
                                haptics.cardTap()
                                onSelectBotDifficulty(it)
                            },
                            tagPrefix = "risk_nearby_bot_difficulty",
                        )
                    }

                    if (nearbyState.discoveredTables.isNotEmpty()) {
                        RiskSectionHeading(
                            title = if (strings.isPersian) "میزهای نبرد یافت‌شده" else "Discovered War Tables",
                            icon = Icons.Default.Search,
                            isPersian = strings.isPersian,
                        )
                        nearbyState.discoveredTables.forEach { table ->
                            val accent = if (table.inMatch) BurnishedGold else ImperialJade
                            PressableTabletopCard(
                                onClick = { onConnectToTable(table.endpointId, table.tableName) },
                                shape = RoundedCornerShape(16.dp),
                                containerColor = if (isDark) Color(0xFF1F1412) else MaterialTheme.colorScheme.surface,
                                borderBrush = Brush.linearGradient(listOf(accent, BurnishedGoldBright)),
                                borderWidth = 1.4.dp,
                                elevation = 5.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("risk_nearby_table_${table.endpointId}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = table.tableName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (table.inMatch) {
                                                if (strings.isPersian) "نبرد در جریان · اتصال مجدد به صندلی شما" else "Match in progress · Reclaim your seat"
                                            } else {
                                                if (strings.isPersian) "لابی باز · آماده ورود" else "Open lobby · Tap to join"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, accent),
                                    ) {
                                        Text(
                                            text = if (table.inMatch) {
                                                if (strings.isPersian) "اتصال مجدد" else "Reconnect"
                                            } else {
                                                if (strings.isPersian) "اتصال" else "Connect"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (roster.isNotEmpty()) {
                        RiskSectionHeading(
                            title = "${strings.commandersHeader} (${strings.digits(roster.size)}/6)",
                            icon = Icons.Default.Groups,
                            isPersian = strings.isPersian,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            roster.forEach { seat ->
                                val color = riskFactionColor(seat.colorIndex)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isDark) Color(0xFF1F1412) else MaterialTheme.colorScheme.surface)
                                        .border(1.2.dp, color.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PixelAvatarMedallion(
                                        avatarId = seat.avatarId,
                                        ringColor = color,
                                        size = 38.dp,
                                    )
                                    Text(
                                        text = seat.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = color.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, color),
                                    ) {
                                        Text(
                                            text = riskFactionName(seat.colorIndex, strings.isPersian),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = color,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (nearbyState.role == NearbyRole.HOST) {
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.cardTap()
                                onStartMatchAsHost()
                            },
                            enabled = roster.size in 2..6,
                            cornerRadius = 16.dp,
                            contentPaddingVertical = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("risk_nearby_start_match_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = IvoryCardSurface,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "${strings.startConquest} (${strings.digits(roster.size)}/6)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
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

/**
 * 5-Step Interactive Risk Field Training Tutorial.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RiskInteractiveTutorialScreen(
    onFinishTutorial: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    var step by remember { mutableIntStateOf(0) }

    val steps = remember(strings.isPersian) {
        if (strings.isPersian) {
            listOf(
                Triple("۱. نقشه جهانی ۴۲ سرزمین", "جهان به ۶ قاره و ۴۲ سرزمین تقسیم شده است. کنترل کامل هر قاره در آغاز هر نوبت نیروهای پاداش می‌دهد. با دو انگشت نقشه را بزرگ‌نمایی و جابه‌جا کنید.", "🗺"),
                Triple("۲. تقویت و کارت‌های جنگی افزایشی", "در شروع هر نوبت حداقل ۳ نیرو (یا یک‌سوم سرزمین‌ها) به‌علاوه پاداش قاره‌ها می‌گیرید. با فتح حداقل ۱ سرزمین، کارت جنگی می‌گیرید و مبادله ست‌ها پاداش افزایشی ۴ ← ۶ ← ۸ ← ۱۰ ← ۱۲ ← ۱۵ (+۵) دارد.", "🃏"),
                Triple("۳. نبرد تاس دستی و حمله سریع (Blitz)", "از سرزمینی با حداقل ۲ نیرو به همسایه دشمن حمله کنید. می‌توانید هر نوبت ۱ تا ۳ تاس دستی بریزید یا با Auto-Blitz کل نبرد را خودکار حل کنید. در تساوی، مدافع برنده است.", "🎲"),
                Triple("۴. پیشروی و تجدید آرایش (Fortify)", "پس از فتح یک سرزمین، تعداد نیروهای پیشروی را با اسلایدر تعیین کنید. در پایان نوبت، می‌توانید از یک سرزمین به هر سرزمین متصل خودی نیرو منتقل کنید.", "🛡"),
                Triple("۵. سلطه جهانی یا مأموریت‌های مخفی", "پیش از شروع نبرد انتخاب کنید: فتح کل جهان (سلطه جهانی) یا اجرای پرونده محرمانه خود (مأموریت‌های مخفی) مانند تسخیر دو قاره یا ۲۴ سرزمین!", "🏆"),
            )
        } else {
            listOf(
                Triple("1. The Classic 42-Territory World Map", "The globe spans 6 continents and 42 interconnected territories (including the Alaska ↔ Kamchatka Pacific sea-lane). Pinch to zoom and drag to pan the tabletop map at any time.", "🗺"),
                Triple("2. Reinforcements & Escalating War Cards", "Each turn grants max(3, territories ÷ 3) plus full Continent bonuses. Conquer at least 1 territory to draw a War Card. Trading matching sets escalates: 4 → 6 → 8 → 10 → 12 → 15 → 20 (+5), plus +2 bonus armies on an owned card territory!", "🃏"),
                Triple("3. Manual Dice Volleys & Auto-Blitz", "Attack adjacent enemies from any territory holding 2+ armies. Roll 1–3 dice manually for full tactical control, or tap Auto-Blitz to resolve the clash automatically. Highest dice pair off — ties favor the Defender.", "🎲"),
                Triple("4. Occupy & Contiguous Fortify", "After conquering a territory, slide how many armies advance onto it. Once your attacks conclude, Fortify once by moving troops between any two territories linked through your contiguous empire.", "🛡"),
                Triple("5. World Domination or Secret Missions", "Choose your campaign mode in setup: conquer all 42 territories (World Domination), or race to complete your private Secret Mission dossier first!", "🏆"),
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.tutorialTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("risk_tutorial_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = appStrings.backLabel)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Step Progress Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    steps.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (idx == step) 12.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (idx <= step) LacquerRed else MaterialTheme.colorScheme.outline)
                        )
                    }
                }

                val (title, body, emblem) = steps[step]
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.6.dp, BurnishedGold),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(text = emblem, fontSize = 52.sp)
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )

                        if (step == 0) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    RiskContinent.entries.forEach { c ->
                                        val count = RiskWorldAtlas.territoriesByContinent[c]?.size ?: 0
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${c.title(strings.isPersian)} (${strings.digits(count)})",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "+${strings.digits(c.bonusArmies)}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (step == 1) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(4, 6, 8, 10, 12, 15, 20).forEach { bonus ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = LacquerRed,
                                        border = BorderStroke(1.dp, BurnishedGoldBright),
                                    ) {
                                        Text(
                                            text = "+${strings.digits(bonus)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryCardSurface,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                step--
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("risk_tutorial_prev_btn"),
                        ) {
                            Text(
                                text = strings.tutorialPrev,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Button(
                        onClick = {
                            haptics.cardTap()
                            if (step < steps.lastIndex) step++ else onFinishTutorial()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (step == steps.lastIndex) ImperialJade else LacquerRed),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 50.dp)
                            .testTag("risk_tutorial_next_btn"),
                    ) {
                        Text(
                            text = if (step == steps.lastIndex) strings.tutorialFinish else strings.tutorialNext,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (step < steps.lastIndex) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
