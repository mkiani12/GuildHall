package com.example.core.preparation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HubPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.risk.ui.components.Risk3DTumblingDie

/**
 * Shared lobby configuration toggle for the Dice Roll -> Color Draft -> Reverse Turn Order stage.
 * Renders cleanly for host (interactive Switch) or guest (read-only ON/OFF badge).
 */
@Composable
fun GamePreparationToggleCard(
    enabled: Boolean,
    canEdit: Boolean,
    isPersian: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    switchTestTag: String = "prep_stage_toggle_switch",
) {
    val haptics = rememberBoardHaptics()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (enabled) ImperialJade.copy(alpha = 0.8f) else BurnishedGold.copy(alpha = 0.55f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("prep_toggle_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (enabled) ImperialJade.copy(alpha = 0.18f) else BurnishedGold.copy(alpha = 0.16f),
                    )
                    .border(
                        1.dp,
                        if (enabled) ImperialJade else BurnishedGold,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Casino,
                    contentDescription = null,
                    tint = if (enabled) ImperialJade else BurnishedGold,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (isPersian) "آماده‌سازی با تاس و انتخاب رنگ" else "Dice Roll & Color Draft",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isPersian) {
                        "بیشترین تاس اول رنگ برمی‌دارد (تساوی = تاس مجدد) ← نفر آخرِ رنگ، بازی را شروع می‌کند"
                    } else {
                        "Highest die picks color #1 (ties re-roll) -> Last picker starts Turn #1"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
            if (canEdit) {
                Switch(
                    checked = enabled,
                    onCheckedChange = { next ->
                        haptics.cardTap()
                        onToggle(next)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = IvoryCardSurface,
                        checkedTrackColor = ImperialJade,
                    ),
                    modifier = Modifier.testTag(switchTestTag),
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (enabled) ImperialJade.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (enabled) ImperialJade else MaterialTheme.colorScheme.outline,
                    ),
                ) {
                    Text(
                        text = when {
                            enabled && isPersian -> "فعال"
                            enabled -> "ON"
                            isPersian -> "خاموش"
                            else -> "OFF"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (enabled) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

/**
 * Full-screen interactive Preparation Stage dialog shared across Chinatown 1965, Risk, and Terraforming Mars
 * in Pass & Play, Nearby Local, and Online rooms.
 */
@Composable
fun GamePreparationOverlay(
    state: GamePreparationState,
    localSeatId: String?,
    isPassAndPlay: Boolean,
    isHostOrLocal: Boolean,
    isPersian: Boolean,
    isBusy: Boolean = false,
    onRollDie: (seatId: String) -> Unit,
    onRollAllRemaining: (() -> Unit)? = null,
    onPickColor: (seatId: String, colorIndex: Int) -> Unit,
    onLaunchMatch: () -> Unit,
    onCancel: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val phase = state.phaseEnum()
    val isDark = LocalIsDarkTheme.current

    GuildEdgeToEdgeDialog(
        onDismissRequest = { if (isHostOrLocal && !isBusy) onCancel() },
        dismissOnBackPress = isHostOrLocal && !isBusy,
        dismissOnClickOutside = false,
        applySafeDrawingPadding = false,
    ) {
        TabletopAtmosphereBackground(
            modifier = Modifier
                .fillMaxSize()
                .testTag("prep_overlay"),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isCompactLandscape = maxWidth > maxHeight && maxHeight < 560.dp

                if (isCompactLandscape) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Slim Single-Row Landscape Header + Inline Stage Progress
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(HubPalette.Mahogany_FF281512, MahoganyInk, HubPalette.Mahogany_FF22110E),
                                    ),
                                )
                                .border(
                                    width = 1.dp,
                                    color = BurnishedGold.copy(alpha = 0.6f),
                                )
                                .statusBarsPadding()
                                .displayCutoutPadding()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(BurnishedGold.copy(alpha = 0.18f))
                                        .border(1.dp, BurnishedGoldBright, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Casino,
                                        contentDescription = null,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = if (isPersian) "آماده‌سازی بازی" else "Preparation",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                PreparationStepProgressBar(
                                    phase = phase,
                                    isPersian = isPersian,
                                    compact = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(max = 420.dp),
                                )
                                if (isHostOrLocal) {
                                    IconButton(
                                        onClick = {
                                            haptics.cardTap()
                                            onCancel()
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("prep_close_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (isPersian) "انصراف" else "Cancel",
                                            tint = IvoryCardSurface,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // 2-Pane Horizontal Body
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .guildNavBarSafePadding()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("prep_landscape_split"),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (phase) {
                                PreparationPhase.DICE_ROLL_OFF -> {
                                    Column(
                                        modifier = Modifier
                                            .weight(0.78f)
                                            .fillMaxHeight()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        PrepEventBannerSurface(
                                            state = state,
                                            phase = phase,
                                            isDark = isDark,
                                            isPersian = isPersian,
                                        )
                                        val pendingHumans = state.seats.count { !it.isBot && state.canSeatRoll(it.seatId) }
                                        if (isPassAndPlay && onRollAllRemaining != null && pendingHumans > 0) {
                                            BeveledLacquerCtaButton(
                                                onClick = {
                                                    haptics.cardTap()
                                                    onRollAllRemaining()
                                                },
                                                enabled = !isBusy,
                                                cornerRadius = 14.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("prep_roll_all_btn"),
                                            ) {
                                                Icon(Icons.Default.Casino, contentDescription = null, tint = IvoryCardSurface)
                                                Text(
                                                    text = if (isPersian) "تاس ریختن همگانی" else "Roll All Remaining",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = IvoryCardSurface,
                                                )
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = if (isPersian) {
                                                        "هر بازیکن منتظر باید تاس خود را بیندازد تا ترتیب انتخاب رنگ مشخص شود."
                                                    } else {
                                                        "Each waiting player must roll their die to set the color pick order."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(10.dp),
                                                )
                                            }
                                        }
                                    }

                                    LazyColumn(
                                        modifier = Modifier
                                            .weight(1.22f)
                                            .fillMaxHeight()
                                            .testTag("prep_overlay_list"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(state.seats, key = { it.seatId }) { seat ->
                                            val isWaitingToRoll = state.canSeatRoll(seat.seatId)
                                            val canTapRoll = !isBusy && isWaitingToRoll && !seat.isBot &&
                                                (isPassAndPlay || seat.seatId == localSeatId)
                                            val activeBracket = state.activeBrackets.firstOrNull { seat.seatId in it.seatIds }
                                            PrepDiceRollSeatCard(
                                                seat = seat,
                                                isSelf = seat.seatId == localSeatId,
                                                canRoll = canTapRoll,
                                                isTiedBracket = activeBracket != null && activeBracket.seatIds.size > 1 && state.roundNumber > 1,
                                                tieRangeLabel = activeBracket?.let { "#${it.startRank}–#${it.endRank}" },
                                                isPersian = isPersian,
                                                onRoll = {
                                                    haptics.cardTap()
                                                    onRollDie(seat.seatId)
                                                },
                                            )
                                        }
                                    }
                                }

                                PreparationPhase.COLOR_DRAFT -> {
                                    val picker = state.seatById(state.activePickerSeatId ?: "")
                                    val canLocalPick = !isBusy && picker != null && !picker.isBot &&
                                        (isPassAndPlay || picker.seatId == localSeatId)
                                    Column(
                                        modifier = Modifier
                                            .weight(1.18f)
                                            .fillMaxHeight()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        PrepColorPickerBoard(
                                            state = state,
                                            activePicker = picker,
                                            canPick = canLocalPick,
                                            isPersian = isPersian,
                                            compactLandscape = true,
                                            onPickColor = { cIdx ->
                                                val pid = picker?.seatId ?: return@PrepColorPickerBoard
                                                haptics.cardTap()
                                                onPickColor(pid, cIdx)
                                            },
                                        )
                                        PrepEventBannerSurface(
                                            state = state,
                                            phase = phase,
                                            isDark = isDark,
                                            isPersian = isPersian,
                                        )
                                    }

                                    LazyColumn(
                                        modifier = Modifier
                                            .weight(0.82f)
                                            .fillMaxHeight()
                                            .testTag("prep_overlay_list"),
                                        verticalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        items(state.seatsInPickOrder(), key = { it.seatId }) { seat ->
                                            val total = state.seats.size
                                            val expectedTurn = seat.resolvedPickRank?.let { (total - it) + 1 }
                                            val chosenColor = state.colorOptionFor(seat.chosenColorIndex)
                                            PrepPickLadderCard(
                                                seat = seat,
                                                isActivePicker = seat.seatId == state.activePickerSeatId,
                                                chosenColor = chosenColor,
                                                previewTurnOrder = expectedTurn,
                                                isPersian = isPersian,
                                                compact = true,
                                            )
                                        }
                                    }
                                }

                                PreparationPhase.ORDER_REVEAL -> {
                                    Column(
                                        modifier = Modifier
                                            .weight(0.78f)
                                            .fillMaxHeight()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        PrepEventBannerSurface(
                                            state = state,
                                            phase = phase,
                                            isDark = isDark,
                                            isPersian = isPersian,
                                        )
                                        if (isHostOrLocal) {
                                            BeveledLacquerCtaButton(
                                                onClick = {
                                                    haptics.cardTap()
                                                    onLaunchMatch()
                                                },
                                                enabled = !isBusy,
                                                cornerRadius = 14.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .testTag("prep_launch_match_btn"),
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = IvoryCardSurface)
                                                Text(
                                                    text = if (isPersian) "شروع بازی با همین ترتیب" else "Start Match",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = IvoryCardSurface,
                                                )
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = ImperialJade.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, ImperialJade),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("prep_waiting_host_banner"),
                                            ) {
                                                Text(
                                                    text = if (isPersian) {
                                                        "ترتیب بازی مشخص شد! منتظر تایید میزبان برای شروع بازی..."
                                                    } else {
                                                        "Turn order locked! Waiting for host to launch the match..."
                                                    },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = ImperialJade,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                )
                                            }
                                        }
                                    }

                                    LazyColumn(
                                        modifier = Modifier
                                            .weight(1.22f)
                                            .fillMaxHeight()
                                            .testTag("prep_overlay_list"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(state.seatsInFinalTurnOrder(), key = { it.seatId }) { seat ->
                                            PrepFinalTurnOrderCard(
                                                seat = seat,
                                                totalPlayers = state.seats.size,
                                                chosenColor = state.colorOptionFor(seat.chosenColorIndex),
                                                isSelf = seat.seatId == localSeatId,
                                                isPersian = isPersian,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(HubPalette.Mahogany_FF281512, MahoganyInk, HubPalette.Mahogany_FF22110E),
                                    ),
                                )
                                .border(
                                    width = 1.2.dp,
                                    color = BurnishedGold.copy(alpha = 0.6f),
                                )
                                .statusBarsPadding()
                                .displayCutoutPadding()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(BurnishedGold.copy(alpha = 0.18f))
                                        .border(1.2.dp, BurnishedGoldBright, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Casino,
                                        contentDescription = null,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isPersian) "مرحله آماده‌سازی بازی" else "Game Preparation Stage",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isPersian) {
                                            "تاس (رتبه‌بندی) · انتخاب رنگ · ترتیب معکوس بازی"
                                        } else {
                                            "Dice Roll-Off · Color Draft · Reverse Turn Order"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BurnishedGoldBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isHostOrLocal) {
                                    IconButton(
                                        onClick = {
                                            haptics.cardTap()
                                            onCancel()
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("prep_close_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (isPersian) "انصراف" else "Cancel",
                                            tint = IvoryCardSurface,
                                        )
                                    }
                                }
                            }
                        }

                        // 3-Step Stage Bar
                        PreparationStepProgressBar(
                            phase = phase,
                            isPersian = isPersian,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 620.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        )

                        // Live Event / Tie Banner
                        PrepEventBannerSurface(
                            state = state,
                            phase = phase,
                            isDark = isDark,
                            isPersian = isPersian,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 620.dp)
                                .padding(horizontal = 14.dp),
                        )

                        Spacer(Modifier.height(8.dp))

                        // Main Scrollable Body
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 620.dp)
                                .testTag("prep_overlay_list"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            when (phase) {
                                PreparationPhase.DICE_ROLL_OFF -> {
                                    items(state.seats, key = { it.seatId }) { seat ->
                                        val isWaitingToRoll = state.canSeatRoll(seat.seatId)
                                        val canTapRoll = !isBusy && isWaitingToRoll && !seat.isBot &&
                                            (isPassAndPlay || seat.seatId == localSeatId)
                                        val activeBracket = state.activeBrackets.firstOrNull { seat.seatId in it.seatIds }
                                        PrepDiceRollSeatCard(
                                            seat = seat,
                                            isSelf = seat.seatId == localSeatId,
                                            canRoll = canTapRoll,
                                            isTiedBracket = activeBracket != null && activeBracket.seatIds.size > 1 && state.roundNumber > 1,
                                            tieRangeLabel = activeBracket?.let { "#${it.startRank}–#${it.endRank}" },
                                            isPersian = isPersian,
                                            onRoll = {
                                                haptics.cardTap()
                                                onRollDie(seat.seatId)
                                            },
                                        )
                                    }
                                }

                                PreparationPhase.COLOR_DRAFT -> {
                                    item {
                                        val picker = state.seatById(state.activePickerSeatId ?: "")
                                        val canLocalPick = !isBusy && picker != null && !picker.isBot &&
                                            (isPassAndPlay || picker.seatId == localSeatId)
                                        PrepColorPickerBoard(
                                            state = state,
                                            activePicker = picker,
                                            canPick = canLocalPick,
                                            isPersian = isPersian,
                                            compactLandscape = false,
                                            onPickColor = { cIdx ->
                                                val pid = picker?.seatId ?: return@PrepColorPickerBoard
                                                haptics.cardTap()
                                                onPickColor(pid, cIdx)
                                            },
                                        )
                                    }
                                    items(state.seatsInPickOrder(), key = { it.seatId }) { seat ->
                                        val total = state.seats.size
                                        val expectedTurn = seat.resolvedPickRank?.let { (total - it) + 1 }
                                        val chosenColor = state.colorOptionFor(seat.chosenColorIndex)
                                        PrepPickLadderCard(
                                            seat = seat,
                                            isActivePicker = seat.seatId == state.activePickerSeatId,
                                            chosenColor = chosenColor,
                                            previewTurnOrder = expectedTurn,
                                            isPersian = isPersian,
                                            compact = false,
                                        )
                                    }
                                }

                                PreparationPhase.ORDER_REVEAL -> {
                                    items(state.seatsInFinalTurnOrder(), key = { it.seatId }) { seat ->
                                        PrepFinalTurnOrderCard(
                                            seat = seat,
                                            totalPlayers = state.seats.size,
                                            chosenColor = state.colorOptionFor(seat.chosenColorIndex),
                                            isSelf = seat.seatId == localSeatId,
                                            isPersian = isPersian,
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Bar — guaranteed clearance above Android 3-button & gesture nav bars
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                            shadowElevation = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prep_bottom_bar"),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 620.dp)
                                        .guildNavBarSafePadding()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                when (phase) {
                                    PreparationPhase.DICE_ROLL_OFF -> {
                                        val pendingHumans = state.seats.count { !it.isBot && state.canSeatRoll(it.seatId) }
                                        if (isPassAndPlay && onRollAllRemaining != null && pendingHumans > 0) {
                                            BeveledLacquerCtaButton(
                                                onClick = {
                                                    haptics.cardTap()
                                                    onRollAllRemaining()
                                                },
                                                enabled = !isBusy,
                                                cornerRadius = 14.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 50.dp)
                                                    .testTag("prep_roll_all_btn"),
                                            ) {
                                                Icon(Icons.Default.Casino, contentDescription = null, tint = IvoryCardSurface)
                                                Text(
                                                    text = if (isPersian) "تاس ریختن همگانی" else "Roll All Remaining",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = IvoryCardSurface,
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = if (isPersian) {
                                                    "هر بازیکن منتظر باید تاس خود را بیندازد تا ترتیب انتخاب رنگ مشخص شود."
                                                } else {
                                                    "Each waiting player must roll their die to set the color pick order."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    PreparationPhase.COLOR_DRAFT -> {
                                        val picker = state.seatById(state.activePickerSeatId ?: "")
                                        Text(
                                            text = if (isPersian) {
                                                "در انتظار انتخاب رنگ توسط ${picker?.name ?: "..."} — نفر آخرِ انتخاب، نفر اول بازی است."
                                            } else {
                                                "Waiting for ${picker?.name ?: "..."} to pick a color — last picker starts Turn #1."
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    PreparationPhase.ORDER_REVEAL -> {
                                        if (isHostOrLocal) {
                                            BeveledLacquerCtaButton(
                                                onClick = {
                                                    haptics.cardTap()
                                                    onLaunchMatch()
                                                },
                                                enabled = !isBusy,
                                                cornerRadius = 14.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 54.dp)
                                                    .testTag("prep_launch_match_btn"),
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = IvoryCardSurface)
                                                Text(
                                                    text = if (isPersian) "شروع بازی با همین ترتیب" else "Start Match",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = IvoryCardSurface,
                                                )
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = ImperialJade.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, ImperialJade),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("prep_waiting_host_banner"),
                                            ) {
                                                Text(
                                                    text = if (isPersian) {
                                                        "ترتیب بازی مشخص شد! منتظر تایید میزبان برای شروع بازی..."
                                                    } else {
                                                        "Turn order locked! Waiting for host to launch the match..."
                                                    },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = ImperialJade,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
            }
        }
    }
}

/**
 * Risk map-first preparation dock: keeps the live match board visible on the left while the
 * dice roll-off and color draft run in a docked panel on the right. Because it lives in the match
 * route (not a full-screen dialog), players can study the real map before making any choice.
 */
@Composable
fun GamePreparationMapDock(
    state: GamePreparationState,
    localSeatId: String?,
    isPassAndPlay: Boolean,
    isHostOrLocal: Boolean,
    isPersian: Boolean,
    isBusy: Boolean = false,
    allowCancel: Boolean = true,
    onRollDie: (seatId: String) -> Unit,
    onRollAllRemaining: (() -> Unit)? = null,
    onPickColor: (seatId: String, colorIndex: Int) -> Unit,
    onLaunchMatch: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val phase = state.phaseEnum()
    val isDark = LocalIsDarkTheme.current
    val listState = rememberLazyListState()
    LaunchedEffect(phase) { listState.scrollToItem(0) }

    var isCollapsed by rememberSaveable { mutableStateOf(false) }
    val activePicker = state.seatById(state.activePickerSeatId ?: "")
    val canActNow = when (phase) {
        PreparationPhase.DICE_ROLL_OFF -> state.seats.any { seat ->
            !seat.isBot && state.canSeatRoll(seat.seatId) && (isPassAndPlay || seat.seatId == localSeatId)
        }
        PreparationPhase.COLOR_DRAFT -> activePicker?.let { picker ->
            !picker.isBot && (isPassAndPlay || picker.seatId == localSeatId)
        } == true
        PreparationPhase.ORDER_REVEAL -> isHostOrLocal
    }
    val collapsedBadge = when (phase) {
        PreparationPhase.DICE_ROLL_OFF -> if (state.roundNumber > 1) {
            "R${state.roundNumber}"
        } else {
            state.seats.count { !it.isBot && state.canSeatRoll(it.seatId) }.toString()
        }
        PreparationPhase.COLOR_DRAFT -> activePicker?.resolvedPickRank?.let { "#$it" }
        PreparationPhase.ORDER_REVEAL -> if (isHostOrLocal) "GO" else null
    }
    val turnPulseTransition = rememberInfiniteTransition(label = "prepTurnPulse")
    val turnPulse by turnPulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "prepTurnPulseAlpha",
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (isCollapsed) 0f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "prepScrimAlpha",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("prep_overlay"),
    ) {
        val panelWidth = (maxWidth * 0.48f)
            .coerceIn(320.dp, 520.dp)
            .coerceAtMost(maxWidth)
        // Soft gradient scrim only while the panel is open; collapsing restores a clean map view.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.38f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.20f * scrimAlpha),
                        1f to Color.Black.copy(alpha = 0.38f * scrimAlpha),
                    ),
                ),
        )
        AnimatedVisibility(
            visible = !isCollapsed,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                border = BorderStroke(
                    width = if (canActNow) 1.6.dp else 1.2.dp,
                    color = if (canActNow) {
                        BurnishedGoldBright.copy(alpha = 0.55f + 0.45f * turnPulse)
                    } else {
                        BurnishedGold.copy(alpha = 0.72f)
                    },
                ),
                shadowElevation = if (canActNow) 26.dp else 18.dp,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(panelWidth)
                    .testTag("prep_map_dock_panel")
                    .pointerInput(Unit) {
                        // Keep map gestures from firing underneath the docked panel.
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Final).changes.forEach { it.consume() }
                            }
                        }
                    },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    HubPalette.Mahogany_FF281512,
                                    MahoganyInk,
                                    HubPalette.Mahogany_FF22110E,
                                ),
                            ),
                        )
                        .border(1.dp, BurnishedGold.copy(alpha = 0.6f))
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(BurnishedGold.copy(alpha = 0.18f))
                                .border(1.dp, BurnishedGoldBright, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Map,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPersian) "آماده‌سازی روی نقشه زنده" else "Live Map Preparation",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isPersian) {
                                    "نقشه واقعی پشت این پنل است — اول ببینید."
                                } else {
                                    "Real board behind this panel — study it first."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = BurnishedGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (canActNow) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = BurnishedGoldBright.copy(alpha = 0.12f + 0.10f * turnPulse),
                                border = BorderStroke(
                                    1.dp,
                                    BurnishedGoldBright.copy(alpha = 0.45f + 0.55f * turnPulse),
                                ),
                            ) {
                                Text(
                                    text = if (isPersian) "نوبت شما" else "YOUR TURN",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp,
                                    ),
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                isCollapsed = true
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("prep_map_dock_collapse_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = if (isPersian) {
                                    "جمع کردن پنل آماده‌سازی"
                                } else {
                                    "Collapse preparation panel"
                                },
                                tint = IvoryCardSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (allowCancel && isHostOrLocal) {
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onCancel()
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("prep_close_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isPersian) "انصراف" else "Cancel",
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                PreparationStepProgressBar(
                    phase = phase,
                    isPersian = isPersian,
                    compact = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                )

                PrepEventBannerSurface(
                    state = state,
                    phase = phase,
                    isDark = isDark,
                    isPersian = isPersian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("prep_overlay_list"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    when (phase) {
                        PreparationPhase.DICE_ROLL_OFF -> {
                            items(state.seats, key = { it.seatId }) { seat ->
                                val isWaitingToRoll = state.canSeatRoll(seat.seatId)
                                val canTapRoll = !isBusy && isWaitingToRoll && !seat.isBot &&
                                    (isPassAndPlay || seat.seatId == localSeatId)
                                val activeBracket = state.activeBrackets.firstOrNull { seat.seatId in it.seatIds }
                                PrepDiceRollSeatCard(
                                    seat = seat,
                                    isSelf = seat.seatId == localSeatId,
                                    canRoll = canTapRoll,
                                    isTiedBracket = activeBracket != null && activeBracket.seatIds.size > 1 && state.roundNumber > 1,
                                    tieRangeLabel = activeBracket?.let { "#${it.startRank}–#${it.endRank}" },
                                    isPersian = isPersian,
                                    onRoll = {
                                        haptics.cardTap()
                                        onRollDie(seat.seatId)
                                    },
                                    useRisk3DDice = true,
                                )
                            }
                        }

                        PreparationPhase.COLOR_DRAFT -> {
                            item {
                                val picker = state.seatById(state.activePickerSeatId ?: "")
                                val canLocalPick = !isBusy && picker != null && !picker.isBot &&
                                    (isPassAndPlay || picker.seatId == localSeatId)
                                PrepColorPickerBoard(
                                    state = state,
                                    activePicker = picker,
                                    canPick = canLocalPick,
                                    isPersian = isPersian,
                                    compactLandscape = true,
                                    onPickColor = { colorIndex ->
                                        val pickerId = picker?.seatId ?: return@PrepColorPickerBoard
                                        haptics.cardTap()
                                        onPickColor(pickerId, colorIndex)
                                    },
                                )
                            }
                            items(state.seatsInPickOrder(), key = { it.seatId }) { seat ->
                                val total = state.seats.size
                                val expectedTurn = seat.resolvedPickRank?.let { (total - it) + 1 }
                                PrepPickLadderCard(
                                    seat = seat,
                                    isActivePicker = seat.seatId == state.activePickerSeatId,
                                    chosenColor = state.colorOptionFor(seat.chosenColorIndex),
                                    previewTurnOrder = expectedTurn,
                                    isPersian = isPersian,
                                    compact = true,
                                )
                            }
                        }

                        PreparationPhase.ORDER_REVEAL -> {
                            items(state.seatsInFinalTurnOrder(), key = { it.seatId }) { seat ->
                                PrepFinalTurnOrderCard(
                                    seat = seat,
                                    totalPlayers = state.seats.size,
                                    chosenColor = state.colorOptionFor(seat.chosenColorIndex),
                                    isSelf = seat.seatId == localSeatId,
                                    isPersian = isPersian,
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (phase) {
                            PreparationPhase.DICE_ROLL_OFF -> {
                                val pendingHumans = state.seats.count { !it.isBot && state.canSeatRoll(it.seatId) }
                                if (isPassAndPlay && onRollAllRemaining != null && pendingHumans > 0) {
                                    BeveledLacquerCtaButton(
                                        onClick = {
                                            haptics.cardTap()
                                            onRollAllRemaining()
                                        },
                                        enabled = !isBusy,
                                        cornerRadius = 14.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 46.dp)
                                            .testTag("prep_roll_all_btn"),
                                    ) {
                                        Icon(Icons.Default.Casino, contentDescription = null, tint = IvoryCardSurface)
                                        Text(
                                            text = if (isPersian) "تاس ریختن همگانی" else "Roll All Remaining",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = IvoryCardSurface,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = if (isPersian) {
                                            "هر بازیکن منتظر باید تاس خود را بیندازد تا ترتیب انتخاب رنگ مشخص شود."
                                        } else {
                                            "Each waiting player must roll their die to set the color pick order."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            PreparationPhase.COLOR_DRAFT -> {
                                val picker = state.seatById(state.activePickerSeatId ?: "")
                                Text(
                                    text = if (isPersian) {
                                        "در انتظار انتخاب رنگ توسط ${picker?.name ?: "..."} — نفر آخرِ انتخاب، نفر اول بازی است."
                                    } else {
                                        "Waiting for ${picker?.name ?: "..."} to pick a color — last picker starts Turn #1."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            PreparationPhase.ORDER_REVEAL -> {
                                if (isHostOrLocal) {
                                    BeveledLacquerCtaButton(
                                        onClick = {
                                            haptics.cardTap()
                                            onLaunchMatch()
                                        },
                                        enabled = !isBusy,
                                        cornerRadius = 14.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("prep_launch_match_btn"),
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = IvoryCardSurface)
                                        Text(
                                            text = if (isPersian) "شروع بازی با همین ترتیب" else "Start Match",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = IvoryCardSurface,
                                        )
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ImperialJade.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, ImperialJade),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("prep_waiting_host_banner"),
                                    ) {
                                        Text(
                                            text = if (isPersian) {
                                                "ترتیب بازی مشخص شد! منتظر تایید میزبان برای شروع بازی..."
                                            } else {
                                                "Turn order locked! Waiting for host to launch the match..."
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ImperialJade,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                    }

                // Polished edge accent for the docked panel.
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(3.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    BurnishedGoldBright.copy(alpha = 0.95f),
                                    BurnishedGold.copy(alpha = 0.25f),
                                    BurnishedGoldBright.copy(alpha = 0.95f),
                                ),
                            ),
                        ),
                )
                    }
                }
            }

            AnimatedVisibility(
                visible = isCollapsed,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                PrepCollapsedMapDock(
                    phase = phase,
                    badgeText = collapsedBadge,
                    canActNow = canActNow,
                    pulseAlpha = turnPulse,
                    isPersian = isPersian,
                    onExpand = {
                        haptics.cardTap()
                        isCollapsed = false
                    },
                )
            }
        }
    }

@Composable
private fun PrepCollapsedMapDock(
    phase: PreparationPhase,
    badgeText: String?,
    canActNow: Boolean,
    pulseAlpha: Float,
    isPersian: Boolean,
    onExpand: () -> Unit,
) {
    val phaseIcon = when (phase) {
        PreparationPhase.DICE_ROLL_OFF -> Icons.Default.Casino
        PreparationPhase.COLOR_DRAFT -> Icons.Default.Palette
        PreparationPhase.ORDER_REVEAL -> Icons.Default.PlayArrow
    }
    val phaseLabel = when (phase) {
        PreparationPhase.DICE_ROLL_OFF -> if (isPersian) "تاس" else "ROLL"
        PreparationPhase.COLOR_DRAFT -> if (isPersian) "رنگ" else "COLOR"
        PreparationPhase.ORDER_REVEAL -> if (isPersian) "ترتیب" else "ORDER"
    }
    val accent = if (canActNow) BurnishedGoldBright else BurnishedGold
    Surface(
        onClick = onExpand,
        shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(
            width = if (canActNow) 1.6.dp else 1.1.dp,
            color = if (canActNow) {
                BurnishedGoldBright.copy(alpha = 0.50f + 0.50f * pulseAlpha)
            } else {
                BurnishedGold.copy(alpha = 0.70f)
            },
        ),
        shadowElevation = if (canActNow) 22.dp else 12.dp,
        modifier = Modifier
            .width(54.dp)
            .heightIn(min = 200.dp, max = 300.dp)
            .testTag("prep_map_dock_collapsed"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = if (isPersian) {
                    "باز کردن پنل آماده‌سازی"
                } else {
                    "Expand preparation panel"
                },
                tint = BurnishedGoldBright,
                modifier = Modifier
                    .size(20.dp)
                    .testTag("prep_map_dock_expand_btn"),
            )
            if (canActNow) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(BurnishedGoldBright.copy(alpha = 0.30f + 0.70f * pulseAlpha)),
                )
            }
            Icon(
                imageVector = phaseIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            if (badgeText != null) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accent),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = accent,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = if (isPersian) "آماده‌سازی" else "PREP",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PrepEventBannerSurface(
    state: GamePreparationState,
    phase: PreparationPhase,
    isDark: Boolean,
    isPersian: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (phase == PreparationPhase.DICE_ROLL_OFF && state.roundNumber > 1) {
            LacquerRed.copy(alpha = if (isDark) 0.24f else 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = BorderStroke(
            1.dp,
            if (phase == PreparationPhase.DICE_ROLL_OFF && state.roundNumber > 1) LacquerRed else BurnishedGold.copy(alpha = 0.7f),
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (phase == PreparationPhase.DICE_ROLL_OFF) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (state.roundNumber > 1) LacquerRed else BurnishedGold,
                ) {
                    Text(
                        text = if (isPersian) "دور ${state.roundNumber}" else "Round ${state.roundNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = state.lastEvent(isPersian),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PreparationStepProgressBar(
    phase: PreparationPhase,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val steps = listOf(
        PreparationPhase.DICE_ROLL_OFF to (if (isPersian) "۱. تاس" else "1. Roll Dice"),
        PreparationPhase.COLOR_DRAFT to (if (isPersian) "۲. رنگ" else "2. Pick Colors"),
        PreparationPhase.ORDER_REVEAL to (if (isPersian) "۳. ترتیب نوبت" else "3. Turn Order"),
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        steps.forEachIndexed { idx, (stepPhase, label) ->
            val currentIdx = phase.ordinal
            val isActive = idx == currentIdx
            val isDone = idx < currentIdx
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    isActive -> BurnishedGold.copy(alpha = 0.24f)
                    isDone -> ImperialJade.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    width = if (isActive) 1.4.dp else 0.9.dp,
                    color = when {
                        isActive -> BurnishedGoldBright
                        isDone -> ImperialJade
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    },
                ),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(
                        horizontal = if (compact) 4.dp else 6.dp,
                        vertical = if (compact) 4.dp else 6.dp,
                    ),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = when {
                            isActive -> MaterialTheme.colorScheme.onSurface
                            isDone -> ImperialJade
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrepDiceRollSeatCard(
    seat: PreparationSeatState,
    isSelf: Boolean,
    canRoll: Boolean,
    isTiedBracket: Boolean,
    tieRangeLabel: String?,
    isPersian: Boolean,
    onRoll: () -> Unit,
    useRisk3DDice: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (canRoll) 1.5.dp else 1.dp,
            color = when {
                seat.resolvedPickRank != null -> ImperialJade
                isTiedBracket -> LacquerRed
                canRoll -> BurnishedGoldBright
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = seat.avatarId,
                ringColor = if (isSelf) BurnishedGoldBright else MaterialTheme.colorScheme.outline,
                size = 38.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = seat.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (seat.isBot) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = if (isPersian) "ربات هوشمند" else "Smart Bot",
                            tint = BurnishedGold,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    when {
                        seat.resolvedPickRank != null -> PrepBadgePill(
                            text = if (isPersian) "انتخاب #${seat.resolvedPickRank}" else "Pick #${seat.resolvedPickRank}",
                            accent = ImperialJade,
                        )
                        isTiedBracket -> PrepBadgePill(
                            text = if (isPersian) {
                                "مساوی (${tieRangeLabel ?: ""})"
                            } else {
                                "Tied ${tieRangeLabel ?: ""}"
                            },
                            accent = LacquerRed,
                        )
                    }
                }
                if (seat.rollHistory.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        seat.rollHistory.forEachIndexed { rIdx, dieVal ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = if (isPersian) "دور${rIdx + 1}: $dieVal" else "R${rIdx + 1}: $dieVal",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (useRisk3DDice) {
                PrepAnimatedRiskDie(seat = seat)
            } else {
                DicePipFace(
                    value = seat.currentRoundRoll,
                    size = 42.dp,
                )
            }

            if (canRoll) {
                Button(
                    onClick = onRoll,
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("prep_roll_btn_${seat.seatId}"),
                ) {
                    Text(
                        text = if (isPersian) "تاس" else "Roll",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrepColorPickerBoard(
    state: GamePreparationState,
    activePicker: PreparationSeatState?,
    canPick: Boolean,
    isPersian: Boolean,
    compactLandscape: Boolean = false,
    onPickColor: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.4.dp, BurnishedGoldBright),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(if (compactLandscape) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isPersian) {
                        "انتخاب رنگ برای ${activePicker?.name ?: "..."} (رتبه #${activePicker?.resolvedPickRank ?: "-"})"
                    } else {
                        "Color Pick for ${activePicker?.name ?: "..."} (Rank #${activePicker?.resolvedPickRank ?: "-"})"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (isPersian) {
                    "یادتان باشد: کسی که اول رنگ انتخاب می‌کند، نفر آخر بازی می‌شود و آخرین انتخاب‌کننده نفر اول!"
                } else {
                    "Remember: 1st color picker plays LAST in turn order; last color picker starts 1st!"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    compactLandscape && maxWidth >= 360.dp -> 3
                    else -> 2
                }
                val rows = state.colorPalette.chunked(columns)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rows.forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowOptions.forEach { opt ->
                                val owner = state.seats.firstOrNull { it.chosenColorIndex == opt.colorIndex }
                                val isTaken = owner != null
                                val swatchColor = Color(opt.colorHex)
                                val clickable = canPick && !isTaken
                                Surface(
                                    onClick = { onPickColor(opt.colorIndex) },
                                    enabled = clickable,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isTaken) swatchColor.copy(alpha = 0.25f) else swatchColor.copy(alpha = 0.92f),
                                    border = BorderStroke(
                                        width = if (clickable) 1.5.dp else 1.dp,
                                        color = if (isTaken) swatchColor.copy(alpha = 0.5f) else IvoryCardSurface.copy(alpha = 0.85f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("prep_color_option_${opt.colorIndex}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (compactLandscape) 9.dp else 12.dp,
                                            vertical = if (compactLandscape) 7.dp else 9.dp,
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(1.dp, IvoryCardSurface, CircleShape),
                                        )
                                        Text(
                                            text = if (owner != null) {
                                                "${opt.name(isPersian)} · ${owner.name}"
                                            } else {
                                                opt.name(isPersian)
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isTaken) MaterialTheme.colorScheme.onSurfaceVariant else IvoryCardSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (isTaken) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = ImperialJade,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(columns - rowOptions.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrepPickLadderCard(
    seat: PreparationSeatState,
    isActivePicker: Boolean,
    chosenColor: PreparationColorOption?,
    previewTurnOrder: Int?,
    isPersian: Boolean,
    compact: Boolean = false,
) {
    val accent = chosenColor?.let { Color(it.colorHex) } ?: BurnishedGold
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActivePicker) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActivePicker) 1.5.dp else 1.dp,
            color = if (isActivePicker) BurnishedGoldBright else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrepBadgePill(
                text = "#${seat.resolvedPickRank ?: "-"}",
                accent = if (isActivePicker) BurnishedGold else accent,
            )
            PixelAvatarMedallion(avatarId = seat.avatarId, ringColor = accent, size = if (compact) 26.dp else 30.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = seat.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        if (isPersian) append("تاس: ${seat.rollHistory.lastOrNull() ?: "-"}")
                        else append("Die: ${seat.rollHistory.lastOrNull() ?: "-"}")
                        if (previewTurnOrder != null) {
                            append(if (isPersian) " · نوبت بازی #$previewTurnOrder" else " · Play Turn #$previewTurnOrder")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (chosenColor != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(chosenColor.colorHex),
                ) {
                    Text(
                        text = chosenColor.name(isPersian),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            } else {
                Text(
                    text = if (isActivePicker) {
                        if (isPersian) "در حال انتخاب..." else "Picking..."
                    } else {
                        if (isPersian) "در انتظار" else "Waiting"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActivePicker) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PrepFinalTurnOrderCard(
    seat: PreparationSeatState,
    totalPlayers: Int,
    chosenColor: PreparationColorOption?,
    isSelf: Boolean,
    isPersian: Boolean,
) {
    val turnOrder = seat.finalTurnOrder ?: 1
    val isFirst = turnOrder == 1
    val swatchColor = chosenColor?.let { Color(it.colorHex) } ?: BurnishedGold
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isFirst) 1.8.dp else 1.1.dp,
            color = if (isFirst) ImperialJade else swatchColor.copy(alpha = 0.7f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prep_turn_order_row_${turnOrder}_${seat.seatId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (isFirst) ImperialJade else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.2.dp, if (isFirst) BurnishedGoldBright else swatchColor),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$turnOrder",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = if (isFirst) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            PixelAvatarMedallion(
                avatarId = seat.avatarId,
                ringColor = swatchColor,
                size = 36.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = seat.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isSelf) {
                        PrepBadgePill(
                            text = if (isPersian) "شما" else "You",
                            accent = BurnishedGold,
                        )
                    }
                    if (isFirst) {
                        PrepBadgePill(
                            text = if (isPersian) "شروع‌کننده" else "STARTS 1ST",
                            accent = ImperialJade,
                        )
                    } else if (turnOrder == totalPlayers) {
                        PrepBadgePill(
                            text = if (isPersian) "نوبت آخر" else "PLAYS LAST",
                            accent = LacquerRed,
                        )
                    }
                }
                Text(
                    text = if (isPersian) {
                        "انتخاب رنگ #${seat.resolvedPickRank ?: "-"} ← نوبت بازی #$turnOrder"
                    } else {
                        "Picked Color #${seat.resolvedPickRank ?: "-"} -> Turn #$turnOrder"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (chosenColor != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = swatchColor,
                ) {
                    Text(
                        text = chosenColor.name(isPersian),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrepBadgePill(
    text: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(0.9.dp, accent),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * Risk preparation dice use the exact same 3D tumbling die as attack rolls. A roll is animated
 * when a new result arrives (human or bot); re-composed cards with an old result rest landed.
 */
@Composable
private fun PrepAnimatedRiskDie(
    seat: PreparationSeatState,
    size: Dp = 38.dp,
) {
    val rollCount = seat.rollHistory.size
    val currentRoll = seat.currentRoundRoll
    var lastAnimatedRollCount by remember(seat.seatId) { mutableStateOf(rollCount) }
    var tumbleProgress by remember(seat.seatId) {
        mutableStateOf(if (currentRoll != null) 1f else 0f)
    }
    var isLanded by remember(seat.seatId) {
        mutableStateOf(currentRoll != null)
    }

    LaunchedEffect(seat.seatId, rollCount, currentRoll) {
        if (currentRoll == null) {
            tumbleProgress = 0f
            isLanded = false
            return@LaunchedEffect
        }
        if (rollCount > lastAnimatedRollCount) {
            lastAnimatedRollCount = rollCount
            tumbleProgress = 0f
            isLanded = false
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            ) { value, _ -> tumbleProgress = value }
            tumbleProgress = 1f
            isLanded = true
        } else {
            tumbleProgress = 1f
            isLanded = true
        }
    }

    if (currentRoll == null) {
        DicePipFace(value = null, size = size + 4.dp)
    } else {
        Risk3DTumblingDie(
            value = currentRoll,
            isAttacker = true,
            dieIndex = 0,
            tumbleProgress = tumbleProgress,
            isLanded = isLanded,
            isWinner = false,
            isLoser = false,
            isManualDrop = false,
            size = size,
            outerPad = 4.dp,
        )
    }
}

@Composable
private fun DicePipFace(
    value: Int?,
    size: Dp,
) {
    val bgColor = if (value == null) MaterialTheme.colorScheme.surfaceVariant else IvoryCardSurface
    val borderColor = if (value == null) MaterialTheme.colorScheme.outline else BurnishedGold
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor)
            .border(1.3.dp, borderColor, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (value == null) {
            Text(
                text = "?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val r = this.size.minDimension * 0.11f
                val pipColor = HubPalette.Mahogany_FF1D1412
                val w = this.size.width
                val h = this.size.height
                val left = w * 0.22f
                val midX = w * 0.5f
                val right = w * 0.78f
                val top = h * 0.22f
                val midY = h * 0.5f
                val bottom = h * 0.78f

                val pips = when (value) {
                    1 -> listOf(Offset(midX, midY))
                    2 -> listOf(Offset(left, top), Offset(right, bottom))
                    3 -> listOf(Offset(left, top), Offset(midX, midY), Offset(right, bottom))
                    4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
                    5 -> listOf(Offset(left, top), Offset(right, top), Offset(midX, midY), Offset(left, bottom), Offset(right, bottom))
                    else -> listOf(
                        Offset(left, top), Offset(right, top),
                        Offset(left, midY), Offset(right, midY),
                        Offset(left, bottom), Offset(right, bottom),
                    )
                }
                pips.forEach { pos ->
                    drawCircle(color = pipColor, radius = r, center = pos)
                }
            }
        }
    }
}
