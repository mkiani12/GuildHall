package com.example.games.risk.ui.screens

import com.example.core.theme.RiskPalette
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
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
import com.example.core.ui.ResumeOrRestartMatchDialog
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.core.ui.TranslucentObsidianChip
import com.example.core.voice.NearbyHostVoicePolicyCard
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.preparation.GamePreparationState
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskMatchOptionsPanel
import com.example.games.risk.ui.riskFactionColor
import com.example.games.risk.ui.riskFactionName

private fun riskRequiredNearbyPermissions(): Array<String> =
    NearbyRadioHelper.requiredPermissionsForSdk(Build.VERSION.SDK_INT).toTypedArray()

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
                        RiskPalette.Mahogany_FF1F110E,
                        RiskPalette.Mahogany_FF391412,
                        RiskPalette.Mahogany_FF1A0E0C,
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
                backgroundColor = RiskPalette.AlphaCCMahogany_CC120908,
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
    revisedStaticSetup: Boolean = false,
    troopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    botDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    bannerMessage: String?,
    onSelectVictoryMode: (RiskVictoryMode) -> Unit,
    onSelectSetupStyle: (RiskSetupStyle) -> Unit,
    onSelectRevisedStaticSetup: (Boolean) -> Unit = {},
    onSelectTroopLimitMode: (RiskTroopLimitMode) -> Unit = {},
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
    savedLocalMatch: SavedLocalMatchSummary? = null,
    onResumeSavedMatch: () -> Unit = {},
    preparationStageEnabled: Boolean = false,
    activePreparation: GamePreparationState? = null,
    onTogglePreparationStage: (Boolean) -> Unit = {},
    onRollPrepDie: (String) -> Unit = {},
    onRollAllPrepDice: () -> Unit = {},
    onPickPrepColor: (String, Int) -> Unit = { _, _ -> },
    onLaunchPreparedMatch: () -> Unit = {},
    onCancelPreparation: () -> Unit = {},
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    var editingAvatarSeat by remember { mutableStateOf<LobbySeat?>(null) }
    var showResumeDialog by remember { mutableStateOf(false) }

    val botCount = seats.count { it.isBot }
    val humanCount = seats.size - botCount

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = if (isDark) RiskPalette.AlphaF5Mahogany_F5180E0C else MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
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
                            if (savedLocalMatch != null) {
                                showResumeDialog = true
                            } else {
                                onStartMatch()
                            }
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

                    RiskMatchOptionsPanel(
                        options = RiskMatchOptions(
                            victoryMode = victoryMode,
                            setupStyle = setupStyle,
                            revisedStaticSetup = revisedStaticSetup,
                            troopLimitMode = troopLimitMode,
                            botDifficulty = botDifficulty,
                            preparationStageEnabled = preparationStageEnabled,
                        ),
                        playerCount = seats.size,
                        strings = strings,
                        isHostEditable = true,
                        onOptionsChanged = { updated ->
                            if (updated.victoryMode != victoryMode) onSelectVictoryMode(updated.victoryMode)
                            if (updated.setupStyle != setupStyle) onSelectSetupStyle(updated.setupStyle)
                            if (updated.revisedStaticSetup != revisedStaticSetup) onSelectRevisedStaticSetup(updated.revisedStaticSetup)
                            if (updated.troopLimitMode != troopLimitMode) onSelectTroopLimitMode(updated.troopLimitMode)
                            if (updated.botDifficulty != botDifficulty) onSelectBotDifficulty(updated.botDifficulty)
                            if (updated.preparationStageEnabled != preparationStageEnabled) {
                                onTogglePreparationStage(updated.preparationStageEnabled)
                            }
                        },
                        showPreparationToggle = true,
                        prepSwitchTestTag = "risk_prep_toggle_switch",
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

    if (showResumeDialog && savedLocalMatch != null) {
        val riskTitle = remember(strings.isPersian) {
            GameCatalog.gameById(GameCatalog.RISK_ID)?.title(strings.isPersian) ?: "Risk: Global Conquest"
        }
        ResumeOrRestartMatchDialog(
            gameTitle = riskTitle,
            summary = savedLocalMatch,
            isPersian = strings.isPersian,
            onResume = {
                showResumeDialog = false
                onResumeSavedMatch()
            },
            onRestart = {
                showResumeDialog = false
                onStartMatch()
            },
            onDismiss = { showResumeDialog = false },
        )
    }

    if (activePreparation != null) {
        GamePreparationOverlay(
            state = activePreparation,
            localSeatId = null,
            isPassAndPlay = true,
            isHostOrLocal = true,
            isPersian = strings.isPersian,
            onRollDie = onRollPrepDie,
            onRollAllRemaining = onRollAllPrepDice,
            onPickColor = onPickPrepColor,
            onLaunchMatch = onLaunchPreparedMatch,
            onCancel = onCancelPreparation,
        )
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
        color = if (isDark) RiskPalette.Mahogany_FF1F1412 else MaterialTheme.colorScheme.surface,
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
                    val avatarChangeDesc = if (strings.isPersian) "تغییر آواتار" else "Change Avatar"
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = avatarChangeDesc }
                            .clickable { onEditAvatar() }
                            .testTag("risk_seat_avatar_$index"),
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
                            .heightIn(min = 48.dp)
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
                            .heightIn(min = 48.dp)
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
                                .heightIn(min = 48.dp)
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
    revisedStaticSetup: Boolean = false,
    troopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    botDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    voiceChatEnabled: Boolean = true,
    onToggleVoiceChat: (Boolean) -> Unit = {},
    onSelectVictoryMode: (RiskVictoryMode) -> Unit,
    onSelectSetupStyle: (RiskSetupStyle) -> Unit,
    onSelectRevisedStaticSetup: (Boolean) -> Unit = {},
    onSelectTroopLimitMode: (RiskTroopLimitMode) -> Unit = {},
    onSelectBotDifficulty: (RiskBotDifficulty) -> Unit = {},
    onStartHosting: () -> Unit,
    onStartScanning: () -> Unit,
    onConnectToTable: (String, String) -> Unit,
    onStartMatchAsHost: () -> Unit,
    onStopAndBack: () -> Unit,
    localPlayerId: String = "",
    preparationStageEnabled: Boolean = false,
    activePreparation: GamePreparationState? = null,
    onTogglePreparationStage: (Boolean) -> Unit = {},
    onRollPrepDie: (String) -> Unit = {},
    onPickPrepColor: (String, Int) -> Unit = { _, _ -> },
    onLaunchPreparedMatch: () -> Unit = {},
    onCancelPreparation: () -> Unit = {},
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
                        color = if (isDark) RiskPalette.Mahogany_FF1F1412 else MaterialTheme.colorScheme.surface,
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
                                    bevelBottomColor = RiskPalette.Jade_FF0A3323,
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

                    if (nearbyState.role == NearbyRole.HOST || nearbyState.role == NearbyRole.GUEST) {
                        RiskMatchOptionsPanel(
                            options = RiskMatchOptions(
                                victoryMode = victoryMode,
                                setupStyle = setupStyle,
                                revisedStaticSetup = revisedStaticSetup,
                                troopLimitMode = troopLimitMode,
                                botDifficulty = botDifficulty,
                                preparationStageEnabled = preparationStageEnabled,
                            ),
                            playerCount = roster.size.coerceAtLeast(2),
                            strings = strings,
                            isHostEditable = nearbyState.role == NearbyRole.HOST,
                            onOptionsChanged = { updated ->
                                if (updated.victoryMode != victoryMode) onSelectVictoryMode(updated.victoryMode)
                                if (updated.setupStyle != setupStyle) onSelectSetupStyle(updated.setupStyle)
                                if (updated.revisedStaticSetup != revisedStaticSetup) onSelectRevisedStaticSetup(updated.revisedStaticSetup)
                                if (updated.troopLimitMode != troopLimitMode) onSelectTroopLimitMode(updated.troopLimitMode)
                                if (updated.botDifficulty != botDifficulty) onSelectBotDifficulty(updated.botDifficulty)
                                if (updated.preparationStageEnabled != preparationStageEnabled) {
                                    onTogglePreparationStage(updated.preparationStageEnabled)
                                }
                            },
                            showPreparationToggle = true,
                            prepSwitchTestTag = "risk_nearby_prep_toggle_switch",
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
                                containerColor = if (isDark) RiskPalette.Mahogany_FF1F1412 else MaterialTheme.colorScheme.surface,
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
                                        .background(if (isDark) RiskPalette.Mahogany_FF1F1412 else MaterialTheme.colorScheme.surface)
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

    if (activePreparation != null) {
        GamePreparationOverlay(
            state = activePreparation,
            localSeatId = localPlayerId,
            isPassAndPlay = false,
            isHostOrLocal = nearbyState.role == NearbyRole.HOST,
            isPersian = strings.isPersian,
            onRollDie = onRollPrepDie,
            onRollAllRemaining = null,
            onPickColor = onPickPrepColor,
            onLaunchMatch = onLaunchPreparedMatch,
            onCancel = onCancelPreparation,
        )
    }
}
