package com.example.games.deadofwinter.ui.components

import com.example.core.theme.DeadOfWinterArtPalette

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.GuildChangePopBox
import com.example.core.ui.GuildTopHudDivider
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay

/**
 * Slim single-row fullscreen landscape telemetry bar modeled on Risk's benchmark Top War HUD.
 * Keeps every global survival vital and tool crisp, aligned, and unclipped across landscape phones & tablets:
 * - Left: Framed Back button + Active Player Turn & Round pill
 * - Center (scrollable): Morale Heart Meter (with delta pop), Crisis Chip, Food/Upkeep, Waste/10, Panic/Noise
 * - Right: Unified tactile frost-slate tool dock (Crossroads, Rivals, Betrayer Vault, Morale Ledger, Chat, Sound) + Menu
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
    onOpenSnowLog: () -> Unit = {},
    onOpenPanic: () -> Unit,
    onOpenCrossroads: () -> Unit,
    onOpenRivals: () -> Unit,
    onOpenBetrayer: () -> Unit,
    onOpenRules: () -> Unit = {},
    onOpenMatchMenu: () -> Unit,
    onOpenStory: () -> Unit = {},
    viewingPlayer: com.example.games.deadofwinter.model.DowPlayerState? = null,
    onOpenSecretObjective: () -> Unit = {},
    showDebugButton: Boolean = false,
    onOpenDebug: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val haptics = rememberBoardHaptics()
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
        targetValue = 1.06f,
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
        color = p.FrostTableNight,
        shadowElevation = 6.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            p.FrostTableSlate.copy(alpha = 0.96f),
                            p.FrostTableNight,
                        ),
                    ),
                )
                .statusBarsPadding()
                .displayCutoutPadding(),
        ) {
            val compactWidth = maxWidth < 600.dp
            val vitalsContent: @Composable (Modifier) -> Unit = { stripModifier ->
                Row(
                    modifier = stripModifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                ) {
                    // Morale Heart Meter (tap -> Crisis & Morale Ledger)
                    val moraleColor = when {
                        snapshot.isCriticalMorale -> p.BiohazardCrimson
                        snapshot.isWarningMorale -> p.NoiseAmber
                        else -> p.MoraleSafeJade
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                role = androidx.compose.ui.semantics.Role.Button,
                                onClickLabel = strings.morale,
                            ) {
                                haptics.cardTap()
                                onOpenCrisisLog()
                            }
                            .testTag("dow_hud_morale_meter"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = moraleColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.2.dp, moraleColor.copy(alpha = 0.88f)),
                            modifier = Modifier
                                .height(34.dp)
                                .graphicsLayer {
                                    val s = if (snapshot.isCriticalMorale) dangerScale else 1f
                                    scaleX = s
                                    scaleY = s
                                },
                        ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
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
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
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
                                        style = TextStyle(
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = IvoryCardSurface,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                    // Shared Main Story / Main Objective chip (tap -> top-left story overlay)
                    val mainStoryEval = remember(state.mainObjectiveId, state.round, state.players.map { it.stats.zombiesKilled }, state.colony.morale, state.colony.food) {
                        runCatching { DowEngine.evaluateMainObjective(state) }.getOrNull()
                    }
                    DowHudVitalChip(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = strings.t("Story", "داستان"),
                        value = mainStoryEval?.let { strings.ratio(it.progress, it.target) } ?: "—",
                        accent = if (mainStoryEval?.complete == true) DeadOfWinterPalette.MoraleSafeJade else BurnishedGoldBright,
                        highlighted = mainStoryEval?.complete == true,
                        onClick = {
                            haptics.cardTap()
                            onOpenStory()
                        },
                        testTag = "dow_hud_story_chip",
                    )

                    // Local player's Secret Mission chip (visible alongside the public story).
                    val secretEval = remember(state, viewingPlayer?.id) {
                        viewingPlayer?.let { runCatching { DowEngine.evaluateSecretObjective(state, it.id) }.getOrNull() }
                    }
                    val secretObjective = remember(secretEval?.objective?.id, viewingPlayer?.secretObjectiveId, viewingPlayer?.exileObjectiveId, viewingPlayer?.isExiled) {
                        secretEval?.objective
                    }
                    DowHudVitalChip(
                        icon = Icons.Default.Lock,
                        label = strings.t("Secret", "پنهان"),
                        value = when {
                            viewingPlayer == null -> "—"
                            secretObjective == null -> "—"
                            secretEval != null -> strings.ratio(secretEval.progress, secretEval.target)
                            else -> "?"
                        },
                        accent = when {
                            secretObjective?.isBetrayal == true -> p.BetrayerCrimson
                            secretObjective?.exiled == true || viewingPlayer?.isExiled == true -> p.ExilePurple
                            secretEval?.complete == true -> p.MoraleSafeJade
                            else -> p.GlacierIce
                        },
                        highlighted = secretEval?.complete == true,
                        onClick = {
                            haptics.cardTap()
                            onOpenSecretObjective()
                        },
                        testTag = "dow_hud_secret_chip",
                    )

                    // Active Crisis Chip (tap -> Crisis Board Overlay)
                    if (crisis != null) {
                        val primarySymbol = crisis.preventSymbols.firstOrNull()
                        val hidden = snapshot.crisisHidden
                        val met = !hidden && snapshot.crisisScore >= snapshot.crisisNeeded
                        val bonus = !hidden && snapshot.crisisScore >= snapshot.crisisNeeded + 2
                        val crisisAccent = when {
                            hidden -> p.GlacierIce
                            bonus -> p.MoraleSafeJade
                            met -> BurnishedGoldBright
                            else -> p.CrisisHeaderCrimson
                        }
                        val sealedCardCount = state.crisisContributions.sumOf { it.itemIds.size }
                        val crisisValue = if (hidden) {
                            strings.t(
                                "Sealed (${strings.digit(sealedCardCount)})",
                                "مهر (${strings.digit(sealedCardCount)})",
                            )
                        } else {
                            strings.ratio(snapshot.crisisScore, snapshot.crisisNeeded)
                        }
                        DowHudVitalChip(
                            icon = primarySymbol?.let(::dowSymbolIcon) ?: Icons.Default.Warning,
                            label = strings.crisis,
                            value = crisisValue,
                            accent = crisisAccent,
                            highlighted = !hidden && !met,
                            onClick = {
                                haptics.cardTap()
                                onOpenCrisis()
                            },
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
                        onClick = {
                            haptics.cardTap()
                            onOpenCrisisLog()
                        },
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
                        onClick = {
                            haptics.cardTap()
                            onOpenCrisisLog()
                        },
                        testTag = "dow_hud_waste_chip",
                    )

                    // Colony Noise / Panic chip is shown only when the optional Panic variant is enabled.
                    if (state.settings.hasVariant(DowVariant.PANIC)) {
                        val panicActive = state.activePanic != null || state.colony.noise > 0
                        DowHudVitalChip(
                            icon = Icons.Default.Warning,
                            label = strings.t("Panic", "وحشت"),
                            value = strings.digit(state.colony.noise),
                            accent = if (state.activePanic != null) p.BiohazardCrimson else p.NoiseAmber,
                            highlighted = panicActive,
                            onClick = {
                                haptics.cardTap()
                                onOpenPanic()
                            },
                            testTag = "dow_hud_panic_chip",
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // 1. Framed Back / Leave button matching Chinatown Top HUD standard
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        iconTint = BurnishedGoldBright,
                        containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                        borderColor = BurnishedGold.copy(alpha = 0.55f),
                        badgeBorderColor = p.FrostTableNight,
                        onClick = onBackPressed,
                        testTag = "dow_hud_back_btn",
                    )

                    // 2. Active Player Turn + Round Pill
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = p.FrostTableSlate.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, activeDotColor.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .widthIn(min = 68.dp, max = 144.dp)
                            .testTag("dow_hud_turn_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(activeDotColor),
                            )
                            Column(verticalArrangement = Arrangement.Center) {
                                Text(
                                    text = phaseText,
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = p.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${strings.round} ${strings.ratio(state.round, state.maxRounds)}",
                                    style = TextStyle(
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // 3. Center Survival Vitals Strip (inline on wide landscape, dedicated row on compact width)
                    if (!compactWidth) {
                        vitalsContent(Modifier.weight(1f))
                        GuildTopHudDivider()
                    }

                    // 4. Right Quick Utility Tools (48dp touch targets around 34dp visual pills)
                    Row(
                        modifier = if (compactWidth) {
                            Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                        } else {
                            Modifier
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp, Alignment.End),
                    ) {
                    // Crossroads Watch Deck button with remaining deck badge
                    GuildTopHudIconButton(
                        icon = Icons.Default.Explore,
                        contentDescription = strings.crossroads,
                        iconTint = BurnishedGoldBright,
                        containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                        borderColor = if (state.activeCrossroads != null) p.BiohazardCrimson else BurnishedGold.copy(alpha = 0.55f),
                        badgeText = strings.digit(state.crossroadsDeck.size.coerceAtMost(99)),
                        badgeColor = if (state.activeCrossroads != null) p.BiohazardCrimson else p.CrossroadsHeaderAmber,
                        badgeBorderColor = p.FrostTableNight,
                        onClick = onOpenCrossroads,
                        testTag = "dow_hud_crossroads_btn",
                    )

                    // Rivals Dossier button
                    GuildTopHudIconButton(
                        icon = Icons.Default.Groups,
                        contentDescription = strings.rivals,
                        iconTint = p.GlacierIce,
                        containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                        borderColor = BurnishedGold.copy(alpha = 0.55f),
                        badgeBorderColor = p.FrostTableNight,
                        onClick = onOpenRivals,
                        testTag = "dow_rivals_btn",
                    )

                    // Secret Betrayer Vault (strictly gated)
                    if (canAccessBetrayer) {
                        GuildTopHudIconButton(
                            icon = Icons.Default.VisibilityOff,
                            contentDescription = strings.betrayer,
                            iconTint = p.BetrayerCrimson,
                            containerColor = p.BetrayerCrimson.copy(alpha = 0.2f),
                            borderColor = p.BetrayerCrimson.copy(alpha = 0.8f),
                            badgeBorderColor = p.FrostTableNight,
                            onClick = onOpenBetrayer,
                            testTag = "dow_betrayer_secret_panel_btn",
                        )
                    }

                    // Online Room Chat
                    if (showChatButton) {
                        GuildTopHudIconButton(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = strings.t("Room Chat", "گفت‌وگو"),
                            iconTint = BurnishedGoldBright,
                            containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                            borderColor = if (unreadChatCount > 0) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.55f),
                            badgeText = if (unreadChatCount > 0) strings.digit(unreadChatCount.coerceAtMost(99)) else null,
                            badgeBorderColor = p.FrostTableNight,
                            onClick = onOpenChat,
                            testTag = "dow_hud_chat_btn",
                        )
                    }

                    // Crisis & Morale Resolution Ledger
                    GuildTopHudIconButton(
                        icon = Icons.Default.History,
                        contentDescription = strings.t("Crisis Resolution Log", "دفترچه بحران و روحیه"),
                        iconTint = BurnishedGoldBright,
                        containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                        borderColor = BurnishedGold.copy(alpha = 0.55f),
                        badgeText = if (ledgerCount > 0) strings.digit(ledgerCount.coerceAtMost(99)) else null,
                        badgeColor = p.CrisisHeaderCrimson,
                        badgeBorderColor = p.FrostTableNight,
                        onClick = onOpenCrisisLog,
                        testTag = "dow_hud_crisis_log_btn",
                    )

                    // Snow Log (Risk-style war log with category/player filters)
                    GuildTopHudIconButton(
                        icon = Icons.Default.HistoryEdu,
                        contentDescription = strings.t("Snow Log", "دفتر برف"),
                        iconTint = BurnishedGoldBright,
                        containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                        borderColor = BurnishedGold.copy(alpha = 0.55f),
                        badgeText = state.log.size.takeIf { it > 0 }?.let { strings.digit(it.coerceAtMost(99)) },
                        badgeColor = p.GlacierIceDeep,
                        badgeBorderColor = p.FrostTableNight,
                        onClick = onOpenSnowLog,
                        testTag = "dow_hud_snow_log_btn",
                    )

                    // Rules / Survival Archive button matching Chinatown Top HUD
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = strings.t("Survival Codex", "قوانین بازی"),
                        iconTint = BurnishedGoldBright,
                        containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                        borderColor = BurnishedGold.copy(alpha = 0.55f),
                        badgeBorderColor = p.FrostTableNight,
                        onClick = onOpenRules,
                        testTag = "dow_hud_rules_btn",
                    )

                    if (showDebugButton) {
                        GuildTopHudIconButton(
                            icon = Icons.Default.BugReport,
                            contentDescription = "Open debug panel",
                            iconTint = BurnishedGoldBright,
                            containerColor = DeadOfWinterArtPalette.C_FF3A1420,
                            borderColor = DeadOfWinterPalette.BiohazardCrimson,
                            badgeBorderColor = p.FrostTableNight,
                            onClick = onOpenDebug,
                            testTag = "dow_debug_fab",
                        )
                    }

                    // Sound Toggle
                    GuildTopHudIconButton(
                        icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = strings.soundAndHaptics,
                        iconTint = if (soundEnabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                        containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                        borderColor = BurnishedGold.copy(alpha = 0.55f),
                        badgeBorderColor = p.FrostTableNight,
                        onClick = onToggleSound,
                        testTag = "dow_hud_sound_btn",
                    )

                    // Standardized GuildHall Match Menu Button (matching Chinatown 34dp framed square)
                    GuildTopHudMenuButton(
                        onClick = onOpenMatchMenu,
                        size = 34.dp,
                        badgeCount = if (showChatButton) unreadChatCount else 0,
                        tint = BurnishedGoldBright,
                        containerColor = p.FrostTableSlate.copy(alpha = 0.94f),
                        badgeBorderColor = p.FrostTableNight,
                        testTag = "guild_match_menu_btn",
                    )
                }
            }

                if (compactWidth) {
                    vitalsContent(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, bottom = 4.dp),
                    )
                }

                // Bottom burnished gold accent hairline matching Chinatown Top HUD
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(BurnishedGold.copy(alpha = 0.62f)),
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
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                role = androidx.compose.ui.semantics.Role.Button,
                onClickLabel = label,
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = if (highlighted) accent.copy(alpha = 0.24f) else p.FrostTableSlate.copy(alpha = 0.92f),
            border = BorderStroke(if (highlighted) 1.2.dp else 0.9.dp, accent.copy(alpha = if (highlighted) 0.95f else 0.55f)),
            modifier = scaleModifier.height(34.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(14.dp),
                )
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = label,
                        style = TextStyle(
                            fontSize = 7.5.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = p.GlacierIce,
                        maxLines = 1,
                    )
                    Text(
                        text = value,
                        style = TextStyle(
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Black,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = p.SnowdriftPaper,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
