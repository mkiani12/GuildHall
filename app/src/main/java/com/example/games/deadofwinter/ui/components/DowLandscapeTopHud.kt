package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.GuildChangePopBox
import com.example.core.ui.GuildTopHudMenuButton
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay

/**
 * Slim single-row fullscreen landscape telemetry bar modeled on Risk's benchmark Top War HUD.
 * Keeps every global survival vital visible in < 48dp height without stealing map vertical space:
 * - Left: Back + Active Player Turn & Round badge
 * - Center: Morale Heart Meter (with delta pop), Crisis Chip, Food/Upkeep, Waste/10, Panic/Noise
 * - Right: Crossroads Deck, Rivals, Secret Betrayer Vault (gated), Morale Ledger, Chat, Sound, Menu
 */
@Composable
fun DowLandscapeTopHud(
    state: DowGameState,
    strings: DowStrings,
    soundEnabled: Boolean,
    canAccessBetrayer: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    onBackPressed: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenCrisis: () -> Unit,
    onOpenCrisisLog: () -> Unit,
    onOpenPanic: () -> Unit,
    onOpenCrossroads: () -> Unit,
    onOpenRivals: () -> Unit,
    onOpenBetrayer: () -> Unit,
    onOpenMatchMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val snapshot = remember(state) { evaluateColonyMoraleMeter(state) }
    val activePlayer = state.activePlayer()
    val foodNeeded = DowEngine.requiredFood(state)
    val starvingRisk = state.colony.food < foodNeeded
    val wasteDanger = state.colony.waste.size >= 8
    val ledgerCount = state.crisisHistory.size + state.moraleHistory.size
    val crisis = state.currentCrisis()

    // Track morale delta so a crisp floating +1 / -2 badge appears whenever morale shifts
    var previousMorale by remember { mutableIntStateOf(snapshot.currentMorale) }
    var lastMoraleDelta by remember { mutableIntStateOf(0) }
    var showMoraleDelta by remember { mutableStateOf(false) }
    LaunchedEffect(snapshot.currentMorale) {
        val diff = snapshot.currentMorale - previousMorale
        previousMorale = snapshot.currentMorale
        if (diff != 0) {
            lastMoraleDelta = diff
            showMoraleDelta = true
            delay(2_800L)
            showMoraleDelta = false
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "dow_top_hud_pulse")
    val dangerScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dow_top_hud_danger_scale",
    )

    val phaseText = when (state.phaseEnum()) {
        DowPhase.PLAYER_TURNS -> activePlayer?.name ?: strings.turn
        DowPhase.COLONY_PHASE -> strings.colonyPhase
        DowPhase.GAME_OVER -> strings.gameOver
    }
    val activeDotColor = when (state.phaseEnum()) {
        DowPhase.PLAYER_TURNS -> activePlayer?.let { p.standeeColor(it.colorIndex) } ?: BurnishedGold
        DowPhase.COLONY_PHASE -> BurnishedGoldBright
        DowPhase.GAME_OVER -> p.BiohazardCrimson
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dow_landscape_top_hud"),
        color = p.FrostTableNight.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(horizontal = 6.dp, vertical = 2.dp)
                .height(46.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 1. Back / Leave
            IconButton(
                onClick = onBackPressed,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("dow_hud_back_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.back,
                    tint = p.SnowdriftPaper,
                    modifier = Modifier.size(19.dp),
                )
            }

            // 2. Active Player Turn + Round Pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = p.FrostTableSlate.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, activeDotColor.copy(alpha = 0.75f)),
                modifier = Modifier
                    .widthIn(min = 68.dp, max = 156.dp)
                    .testTag("dow_hud_turn_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(activeDotColor),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = phaseText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = p.SnowdriftPaper,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${strings.round} ${strings.ratio(state.round, state.maxRounds)}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = BurnishedGoldBright,
                            maxLines = 1,
                        )
                    }
                }
            }

            // 3. Center Survival Vitals Strip (Horizontally scrollable on narrow screens)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            ) {
                // Morale Heart Meter (tap -> Crisis & Morale Ledger)
                val moraleColor = when {
                    snapshot.isCriticalMorale -> p.BiohazardCrimson
                    snapshot.isWarningMorale -> p.NoiseAmber
                    else -> p.MoraleSafeJade
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = moraleColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.2.dp, moraleColor.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .graphicsLayer {
                            val s = if (snapshot.isCriticalMorale) dangerScale else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenCrisisLog)
                        .testTag("dow_hud_morale_meter"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = strings.morale,
                            tint = p.MoraleHeart,
                            modifier = Modifier.size(14.dp),
                        )
                        GuildChangePopBox(triggerKey = snapshot.currentMorale, peakScale = 1.18f) {
                            Text(
                                text = "${strings.digit(snapshot.currentMorale)}/${strings.digit(snapshot.maxMorale)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                color = p.SnowdriftPaper,
                                modifier = Modifier.testTag("dow_hud_morale_value"),
                            )
                        }
                        AnimatedVisibility(
                            visible = showMoraleDelta && lastMoraleDelta != 0,
                            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
                            exit = fadeOut(tween(150)) + scaleOut(tween(150)),
                        ) {
                            val deltaBg = if (lastMoraleDelta > 0) p.MoraleSafeJade else p.BiohazardCrimson
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = deltaBg,
                                modifier = Modifier.testTag("dow_hud_morale_delta_badge"),
                            ) {
                                Text(
                                    text = if (lastMoraleDelta > 0) "+$lastMoraleDelta" else "$lastMoraleDelta",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = IvoryCardSurface,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }

                // Active Crisis Chip (tap -> Crisis Board Overlay)
                if (crisis != null) {
                    val primarySymbol = crisis.preventSymbols.firstOrNull()
                    val met = snapshot.crisisScore >= snapshot.crisisNeeded
                    val bonus = snapshot.crisisScore >= snapshot.crisisNeeded + 2
                    val crisisAccent = when {
                        bonus -> p.MoraleSafeJade
                        met -> BurnishedGoldBright
                        else -> p.CrisisHeaderCrimson
                    }
                    DowHudVitalChip(
                        icon = primarySymbol?.let(::dowSymbolIcon) ?: Icons.Default.Warning,
                        label = strings.crisis,
                        value = strings.ratio(snapshot.crisisScore, snapshot.crisisNeeded),
                        accent = crisisAccent,
                        highlighted = !met,
                        onClick = onOpenCrisis,
                        testTag = "dow_hud_crisis_chip",
                    )
                }

                // Food vs Upkeep Chip
                DowHudVitalChip(
                    icon = Icons.Default.Restaurant,
                    label = strings.food,
                    value = "${strings.digit(state.colony.food)}/${strings.digit(foodNeeded)}",
                    accent = if (starvingRisk) p.StarvationRust else p.SymbolFood,
                    highlighted = starvingRisk,
                    onClick = onOpenCrisisLog,
                    testTag = "dow_hud_food_chip",
                )

                // Waste Pile Chip (x/10)
                DowHudVitalChip(
                    icon = Icons.Default.DeleteOutline,
                    label = strings.waste,
                    value = "${strings.digit(state.colony.waste.size)}/10",
                    accent = if (wasteDanger) p.BiohazardCrimson else p.WasteMoss,
                    highlighted = wasteDanger,
                    scaleModifier = Modifier.graphicsLayer {
                        val s = if (wasteDanger) dangerScale else 1f
                        scaleX = s
                        scaleY = s
                    },
                    onClick = onOpenCrisisLog,
                    testTag = "dow_hud_waste_chip",
                )

                // Colony Noise / Panic Chip
                val panicActive = state.activePanic != null || state.colony.noise > 0
                DowHudVitalChip(
                    icon = Icons.Default.Warning,
                    label = strings.t("Panic", "وحشت"),
                    value = strings.digit(state.colony.noise),
                    accent = if (state.activePanic != null) p.BiohazardCrimson else p.NoiseAmber,
                    highlighted = panicActive,
                    onClick = onOpenPanic,
                    testTag = "dow_hud_panic_chip",
                )
            }

            // 4. Right Quick Utility Icons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                // Crossroads Watch Deck button with remaining deck badge
                IconButton(
                    onClick = onOpenCrossroads,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("dow_hud_crossroads_btn"),
                ) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = if (state.activeCrossroads != null) p.BiohazardCrimson else p.CrossroadsHeaderAmber,
                                contentColor = IvoryCardSurface,
                            ) {
                                Text(strings.digit(state.crossroadsDeck.size.coerceAtMost(99)), fontSize = 8.sp)
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = strings.crossroads,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Rivals Dossier button
                IconButton(
                    onClick = onOpenRivals,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("dow_rivals_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = strings.rivals,
                        tint = p.GlacierIce,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // Secret Betrayer Vault (strictly gated)
                if (canAccessBetrayer) {
                    IconButton(
                        onClick = onOpenBetrayer,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("dow_betrayer_secret_panel_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = strings.betrayer,
                            tint = p.BetrayerCrimson,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Crisis & Morale Resolution Ledger
                IconButton(
                    onClick = onOpenCrisisLog,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("dow_hud_crisis_log_btn"),
                ) {
                    BadgedBox(
                        badge = {
                            if (ledgerCount > 0) {
                                Badge(
                                    containerColor = p.CrisisHeaderCrimson,
                                    contentColor = IvoryCardSurface,
                                ) {
                                    Text(strings.digit(ledgerCount.coerceAtMost(99)), fontSize = 8.sp)
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = strings.t("Crisis Resolution Log", "دفترچه بحران و روحیه"),
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Online Room Chat
                if (showChatButton) {
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("dow_hud_chat_btn"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadChatCount > 0) {
                                    Badge(
                                        containerColor = BurnishedGold,
                                        contentColor = p.WeatheredInk,
                                    ) {
                                        Text(strings.digit(unreadChatCount.coerceAtMost(99)), fontSize = 8.sp)
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = strings.t("Room Chat", "گفت‌وگو"),
                                tint = if (unreadChatCount > 0) BurnishedGoldBright else p.SnowdriftPaper,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Sound Toggle
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("dow_hud_sound_btn"),
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = strings.soundAndHaptics,
                        tint = if (soundEnabled) p.SnowdriftPaper else p.GlacierIce.copy(alpha = 0.45f),
                        modifier = Modifier.size(17.dp),
                    )
                }

                // Standardized GuildHall Match Menu Button
                GuildTopHudMenuButton(
                    onClick = onOpenMatchMenu,
                    badgeCount = if (showChatButton) unreadChatCount else 0,
                    testTag = "guild_match_menu_btn",
                )
            }
        }
    }
}

@Composable
private fun DowHudVitalChip(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String,
    scaleModifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) accent.copy(alpha = 0.24f) else p.FrostTableSlate.copy(alpha = 0.9f),
        border = BorderStroke(if (highlighted) 1.2.dp else 0.9.dp, accent.copy(alpha = if (highlighted) 0.95f else 0.55f)),
        modifier = scaleModifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = label,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.GlacierIce,
                    maxLines = 1,
                )
                Text(
                    text = value,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = p.SnowdriftPaper,
                    maxLines = 1,
                )
            }
        }
    }
}
