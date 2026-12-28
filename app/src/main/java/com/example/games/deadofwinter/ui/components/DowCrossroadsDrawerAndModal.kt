package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.ui.guildNavBarSafePadding
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowCrossroadsEngine
import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Tactile wax-sealed parchment button placed on the Colony Hub & HUD to open the
 * interactive Crossroads Deck Drawer. Pulses gently whenever a Crossroads event is active.
 */
@Composable
fun DowCrossroadsDeckDockButton(
    state: DowGameState,
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val hasActiveEvent = state.activeCrossroads != null
    val hasWatchCard = state.drawnCrossroadsId != null
    val deckCount = state.crossroadsDeck.size

    val pulseTransition = rememberInfiniteTransition(label = "dow_crossroads_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dow_crossroads_alpha",
    )

    val containerColor = when {
        hasActiveEvent -> DeadOfWinterPalette.BiohazardCrimson
        hasWatchCard -> DeadOfWinterPalette.CrossroadsHeaderAmber
        else -> DeadOfWinterPalette.FrostTableSlate
    }
    val borderColor = when {
        hasActiveEvent -> BurnishedGoldBright.copy(alpha = pulseAlpha)
        hasWatchCard -> BurnishedGold
        else -> DeadOfWinterPalette.FrostTableBorder
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .shadow(if (hasActiveEvent) 8.dp else 3.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                haptics.cardTap()
                onClick()
            }
            .testTag("dow_crossroads_drawer_btn"),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (hasActiveEvent) 2.dp else 1.2.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.16f))
                    .border(1.dp, BurnishedGoldBright.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (hasActiveEvent) Icons.Default.Warning else Icons.Default.Explore,
                    contentDescription = strings.crossroads,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(16.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = when {
                        hasActiveEvent -> strings.t("CROSSROADS TRIGGERED!", "چهارراه فعال شد!")
                        hasWatchCard -> strings.t("CROSSROADS WATCH", "نگهبان چهارراه")
                        else -> strings.crossroads.uppercase()
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                    ),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.deck}: ${strings.digit(deckCount)} · ${strings.t("Resolved", "حل‌شده")}: ${strings.digit(state.crossroadsDiscard.size)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = BurnishedGoldBright.copy(alpha = 0.92f),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Crossroads Watch Card privacy rule: the armed trigger criteria belong to the *waiting* human
 * player whose turn it is not. The active player must never inspect the armed trigger.
 */
fun dowCanInspectArmedWatchCard(viewer: com.example.games.deadofwinter.model.DowPlayerState?, activePlayerId: String?): Boolean =
    viewer != null && !viewer.isBot && activePlayerId != null && activePlayerId != viewer.id

/**
 * Interactive Parchment Crossroads Deck Drawer:
 * - Renders the physical stacked Crossroads deck (`img_dow_cardback.jpg`) with remaining count.
 * - Shows the currently armed turn Watch Card with an interactive 3D flip toggle for waiting
 *   human players only, and a live criteria checklist. The active player sees a sealed card
 *   with no trigger text or criteria.
 * - Has no manual Draw CTA: the ViewModel auto-draws at turn start and re-evaluates criteria after
 *   every action, auto-unfolding the parchment Event Modal when DowCrossroadsEngine matches.
 * - Keeps an aged-parchment chronicle of Crossroads resolved during this match for review.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowCrossroadsDeckDrawer(
    state: DowGameState,
    selectedSurvivorId: String?,
    canReadWatchCard: Boolean,
    strings: DowStrings,
    onOpenTriggeredModal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val density = LocalDensity.current.density
    var peekRevealed by rememberSaveable(state.drawnCrossroadsId, canReadWatchCard) { mutableStateOf(false) }
    val activePlayerName = state.activePlayer()?.name ?: strings.t("the active player", "بازیکن فعال")

    val armedCard = remember(state.drawnCrossroadsId) {
        DowContent.crossroadsById(state.drawnCrossroadsId)
    }
    val liveEval = remember(state, armedCard, selectedSurvivorId) {
        armedCard?.let { DowCrossroadsEngine.evaluateLiveBoardWatch(state, it, selectedSurvivorId) }
    }
    val hasActiveEvent = state.activeCrossroads != null
    val flipRotation by animateFloatAsState(
        targetValue = if (peekRevealed) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "dow_watch_card_flip",
    )

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = false,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .clickable(enabled = false) {}
                    .testTag("dow_crossroads_deck_drawer"),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .guildNavBarSafePadding(),
                ) {
                    // Aged parchment canvas grain & double sepia framing
                    ParchmentGrainBackdrop(modifier = Modifier.matchParentSize())

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        // Drawer Drag Handle + Wax-Sealed Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            DeadOfWinterPalette.CrossroadsHeaderAmber,
                                            DeadOfWinterPalette.BiohazardDark,
                                            DeadOfWinterPalette.CrossroadsHeaderAmber,
                                        ),
                                    ),
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .width(44.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(BurnishedGoldBright.copy(alpha = 0.75f)),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(DeadOfWinterPalette.BiohazardCrimson)
                                            .border(1.5.dp, BurnishedGoldBright, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoStories,
                                            contentDescription = strings.crossroads,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.t("CROSSROADS DECK DRAWER", "کشوی دسته کارت‌های چهارراه"),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                            ),
                                            color = DeadOfWinterPalette.SnowdriftPaper,
                                        )
                                        Text(
                                            text = strings.t(
                                                "Secret Watch · Triggers Event Modal When Criteria Match",
                                                "نگهبانی پنهان · هنگام تحقق شرط، رویداد چهارراه باز می‌شود",
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BurnishedGoldBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("dow_crossroads_drawer_close"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.close,
                                            tint = DeadOfWinterPalette.SnowdriftPaper,
                                        )
                                    }
                                }
                            }
                        }

                        // Scrollable Parchment Body
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // 1. Physical Stacked Deck + Watch Card Side-by-Side
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                // Layered Physical Card Deck Stack
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(108.dp)
                                            .height(148.dp)
                                            .semantics(mergeDescendants = true) {
                                                contentDescription = strings.t(
                                                    "Crossroads deck, ${state.crossroadsDeck.size} cards",
                                                    "دسته چهارراه، ${strings.digit(state.crossroadsDeck.size)} کارت",
                                                )
                                            }
                                            .testTag("dow_crossroads_deck_stack"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        // 3 stacked card shadows to evoke physical cardboard deck thickness
                                        if (state.crossroadsDeck.size > 4) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .offset(x = 5.dp, y = 5.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.55f))
                                                    .border(1.dp, DeadOfWinterPalette.WeatheredInk, RoundedCornerShape(12.dp)),
                                            )
                                        }
                                        if (state.crossroadsDeck.size > 1) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .offset(x = 2.5.dp, y = 2.5.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(DeadOfWinterPalette.SnowdriftPaperEdge)
                                                    .border(1.dp, BurnishedGold, RoundedCornerShape(12.dp)),
                                            )
                                        }
                                        Surface(
                                            modifier = Modifier.fillMaxSize(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = DeadOfWinterPalette.FrostTableSlate,
                                            border = BorderStroke(1.6.dp, BurnishedGoldBright),
                                            shadowElevation = 6.dp,
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                com.example.core.ui.AsyncDrawableImage(
                                                    resId = R.drawable.img_dow_cardback,
                                                    contentDescription = strings.crossroads,
                                                    contentScale = ContentScale.Crop,
                                                    placeholderColor = DeadOfWinterPalette.FrostTableSlate,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.verticalGradient(
                                                                colors = listOf(
                                                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.25f),
                                                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f),
                                                                ),
                                                            ),
                                                        ),
                                                )
                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .padding(8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Text(
                                                        text = strings.digit(state.crossroadsDeck.size),
                                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                                        color = BurnishedGoldBright,
                                                    )
                                                    Text(
                                                        text = strings.t("IN DECK", "در دسته"),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                        ),
                                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = strings.t("Auto-drawn each turn", "هر نوبت خودکار کشیده می‌شود"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeadOfWinterPalette.WeatheredInkMuted,
                                    )
                                }

                                // Right Column: Armed Watch Card with 3D Flip + Live Criteria Status
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = strings.t("CURRENT TURN WATCH CARD", "کارت نگهبان این نوبت"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                        ),
                                        color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                    )

                                    if (!state.settings.crossroadsEnabled) {
                                        ParchmentNoticeBox(
                                            text = strings.t(
                                                "Crossroads cards are disabled in this match's setup.",
                                                "کارت‌های چهارراه در تنظیمات این بازی غیرفعال هستند.",
                                            ),
                                        )
                                    } else if (armedCard == null) {
                                        ParchmentNoticeBox(
                                            text = strings.t(
                                                "No watch card is armed right now. The Colony draws one automatically when the next turn begins and evaluates it after every action.",
                                                "اکنون کارت نگهبانی مسلح نیست. کلنی در شروع نوبت بعدی یکی را خودکار می‌کشد و پس از هر اقدام آن را بررسی می‌کند.",
                                            ),
                                        )
                                    } else {
                                        // 3D Flippable Watch Card
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    rotationY = flipRotation
                                                    cameraDistance = 12f * density
                                                }
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(enabled = canReadWatchCard) {
                                                    haptics.cardTap()
                                                    peekRevealed = !peekRevealed
                                                }
                                                .testTag("dow_crossroads_watch_card"),
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (flipRotation <= 90f) {
                                                DeadOfWinterPalette.CrossroadsHeaderAmber
                                            } else {
                                                DeadOfWinterPalette.SnowdriftPaperEdge
                                            },
                                            border = BorderStroke(
                                                width = if (liveEval?.matched == true || hasActiveEvent) 2.dp else 1.4.dp,
                                                color = if (liveEval?.matched == true || hasActiveEvent) {
                                                    DeadOfWinterPalette.BiohazardCrimson
                                                } else {
                                                    BurnishedGold
                                                },
                                            ),
                                            shadowElevation = 5.dp,
                                        ) {
                                            if (!canReadWatchCard || flipRotation <= 90f) {
                                                // Face-down / sealed Watch Card Front: private-read gated.
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.VisibilityOff,
                                                            contentDescription = strings.hidden,
                                                            tint = BurnishedGoldBright,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Text(
                                                            text = strings.t("SEALED WATCH CARD", "کارت نگهبان مهروموم‌شده"),
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = DeadOfWinterPalette.SnowdriftPaper,
                                                        )
                                                    }
                                                    Text(
                                                        text = if (canReadWatchCard) {
                                                            strings.t(
                                                                "You are watching $activePlayerName's turn. Tap only when you want to read the armed trigger.",
                                                                "شما ناظر نوبت $activePlayerName هستید. فقط هنگام لزوم برای خواندن شرط فعال‌سازی ضربه بزنید.",
                                                            )
                                                        } else {
                                                            strings.t(
                                                                "Sealed for $activePlayerName's turn. The armed trigger stays hidden from the active player.",
                                                                "برای نوبت $activePlayerName مهروموم شده است. شرط فعال‌سازی از بازیکن فعال پنهان می‌ماند.",
                                                            )
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.9f),
                                                    )
                                                    Surface(
                                                        modifier = Modifier.testTag(
                                                            if (canReadWatchCard) "dow_crossroads_watch_badge"
                                                            else "dow_crossroads_sealed_badge",
                                                        ),
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.5f),
                                                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = if (canReadWatchCard) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                                contentDescription = null,
                                                                tint = BurnishedGoldBright,
                                                                modifier = Modifier.size(14.dp),
                                                            )
                                                            Text(
                                                                text = if (canReadWatchCard) {
                                                                    strings.t("Tap to Peek (Watcher)", "لمس برای مشاهده شرط")
                                                                } else {
                                                                    strings.t("Sealed — Hidden from Active Player", "مهروموم — پنهان از بازیکن فعال")
                                                                },
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = BurnishedGoldBright,
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                // Face-up Watch Card (mirrored back upright via rotationY = 180f)
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .graphicsLayer { rotationY = 180f }
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = if (strings.isPersian) armedCard.titleFa else armedCard.titleEn,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = DeadOfWinterPalette.BiohazardCrimson,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.Visibility,
                                                            contentDescription = strings.reveal,
                                                            tint = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = if (strings.isPersian) armedCard.triggerFa else armedCard.triggerEn,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontStyle = FontStyle.Italic,
                                                            fontWeight = FontWeight.SemiBold,
                                                        ),
                                                        color = DeadOfWinterPalette.WeatheredInk,
                                                    )
                                                    // Live Criteria Checklist Pills
                                                    if (liveEval != null) {
                                                        FlowRow(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            liveEval.checks.forEach { check ->
                                                                CriteriaStatusChip(
                                                                    label = if (strings.isPersian) check.labelFa else check.labelEn,
                                                                    met = check.met,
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

                            // 2. Primary Interactive Action Row (Trigger Modal / Draw Watch Card)
                            when {
                                hasActiveEvent -> {
                                    val activeCard = state.activeCrossroadsCard()
                                    val voteNote = if (state.activeCrossroads?.let { state.crossroadsIsVote(it) } == true) {
                                        strings.t(" (Table Vote)", " (رأی‌گیری میز)")
                                    } else ""
                                    BeveledLacquerCtaButton(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onDismiss()
                                            onOpenTriggeredModal()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("dow_crossroads_open_active_btn"),
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (activeCard != null) {
                                                strings.t(
                                                    "View Crossroads: ${activeCard.titleEn}$voteNote",
                                                    "مشاهده چهارراه: ${activeCard.titleFa}$voteNote",
                                                )
                                            } else {
                                                strings.t("View Triggered Crossroads Event", "مشاهده رویداد فعال چهارراه")
                                            },
                                            color = IvoryCardSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                armedCard == null -> {
                                    ParchmentNoticeBox(
                                        text = strings.t(
                                            "The deck is watched automatically. A new card is drawn at turn start and checked after every action; no manual draw is needed.",
                                            "دسته به‌صورت خودکار پایش می‌شود. کارت تازه در شروع نوبت کشیده و پس از هر اقدام بررسی می‌شود؛ نیازی به کشیدن دستی نیست.",
                                        ),
                                    )
                                }
                                canReadWatchCard -> {
                                    OutlinedButton(
                                        onClick = {
                                            haptics.cardTap()
                                            peekRevealed = !peekRevealed
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("dow_crossroads_toggle_peek_btn"),
                                        border = BorderStroke(1.2.dp, DeadOfWinterPalette.CrossroadsHeaderAmber),
                                    ) {
                                        Icon(
                                            imageVector = if (peekRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null,
                                            tint = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (peekRevealed) {
                                                strings.t("Hide Watch Card Face-Down", "پنهان کردن کارت نگهبان")
                                            } else {
                                                strings.t("Inspect Armed Trigger Criteria", "بررسی شرط فعال‌سازی")
                                            },
                                            color = DeadOfWinterPalette.WeatheredInk,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                else -> {
                                    ParchmentNoticeBox(
                                        text = strings.t(
                                            "This watch card is sealed for $activePlayerName. It will unfold automatically if its hidden criteria match.",
                                            "این کارت برای $activePlayerName مهروموم است. در صورت تحقق شرط پنهان، خودکار باز می‌شود.",
                                        ),
                                    )
                                }
                            }

                            BrassOrnamentDivider()

                            // 3. Resolved Crossroads Chronicle Ledger
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HistoryEdu,
                                        contentDescription = null,
                                        tint = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "${strings.t("RESOLVED CHRONICLE", "تاریخچه چهارراه‌های حل‌شده")} (${strings.digit(state.crossroadsDiscard.size)})",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                                        ),
                                        color = DeadOfWinterPalette.WeatheredInk,
                                    )
                                }

                                if (state.crossroadsHistory.isEmpty() && state.crossroadsDiscard.isEmpty()) {
                                    Text(
                                        text = strings.t(
                                            "No Crossroads stories have interrupted the Colony yet. Take actions like Moving, Searching, or Cleaning Waste to risk triggering the armed card.",
                                            "هنوز هیچ داستان چهارراهی کلنی را متوقف نکرده است. با حرکت، جست‌وجو یا پاک‌سازی زباله ممکن است کارت فعال شود.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DeadOfWinterPalette.WeatheredInkMuted,
                                    )
                                } else if (state.crossroadsHistory.isNotEmpty()) {
                                    state.crossroadsHistory.takeLast(8).reversed().forEach { record ->
                                        val def = DowContent.crossroadsById(record.cardId)
                                        val title = if (strings.isPersian) def?.titleFa ?: record.cardId else def?.titleEn ?: record.cardId
                                        val optionLetter = if (record.optionIndex == 0) "A" else "B"
                                        val optionLabel = if (strings.isPersian) record.optionLabelFa else record.optionLabelEn
                                        val resultText = if (strings.isPersian) record.resultFa else record.resultEn
                                        val voteLine = if (record.viaVote) {
                                            record.votes.entries.joinToString(" · ") { (voterId, choice) ->
                                                val voterName = record.voterNames[voterId] ?: voterId
                                                "$voterName: ${if (choice == 0) "A" else "B"}"
                                            }
                                        } else {
                                            ""
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.8f),
                                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                                            modifier = Modifier.testTag("dow_crossroads_history_${record.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = ImperialJade,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = title,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = DeadOfWinterPalette.WeatheredInk,
                                                    )
                                                    Text(
                                                        text = if (record.viaVote) {
                                                            strings.t(
                                                                "Table vote · Option $optionLetter ($optionLabel) won · $record.actorName",
                                                                "رأی میز · گزینه $optionLetter ($optionLabel) برنده شد · ${record.actorName}",
                                                            )
                                                        } else {
                                                            strings.t(
                                                                "${record.actorName} chose Option $optionLetter ($optionLabel)",
                                                                "${record.actorName} گزینه $optionLetter ($optionLabel) را انتخاب کرد",
                                                            )
                                                        },
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = DeadOfWinterPalette.BiohazardCrimson,
                                                    )
                                                    if (resultText.isNotBlank()) {
                                                        Text(
                                                            text = resultText,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = DeadOfWinterPalette.WeatheredInkMuted,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    if (voteLine.isNotBlank()) {
                                                        Text(
                                                            text = strings.t("Votes: $voteLine", "آراء: $voteLine"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = DeadOfWinterPalette.WeatheredInkMuted,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    state.crossroadsDiscard.takeLast(6).reversed().forEach { resolvedId ->
                                        val def = DowContent.crossroadsById(resolvedId)
                                        if (def != null) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.8f),
                                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = ImperialJade,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = if (strings.isPersian) def.titleFa else def.titleEn,
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                            color = DeadOfWinterPalette.WeatheredInk,
                                                        )
                                                        Text(
                                                            text = if (strings.isPersian) def.triggerFa else def.triggerEn,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = DeadOfWinterPalette.WeatheredInkMuted,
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
                    }
                }
            }
        }
    }
}

/**
 * Authentic weathered-parchment Crossroads Event Modal triggered when game criteria are met.
 * Features custom parchment texture grain, double sepia frame, crimson wax seal header,
 * verified trigger criteria badges, narrative story block, and mechanical effect preview chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowCrossroadsEventModal(
    card: DowCrossroadsDef,
    triggeredByAction: String,
    strings: DowStrings,
    onChooseOption: (Int) -> Unit,
    canAct: Boolean = true,
    isVote: Boolean = card.vote,
    hasVoted: Boolean = false,
    viewerVoteOption: Int? = null,
    votes: Map<String, Int> = emptyMap(),
    waitingFor: List<String> = emptyList(),
    players: List<DowPlayerState> = emptyList(),
    chooserName: String? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val haptics = rememberBoardHaptics()
    var revealed by remember(card.id) { mutableStateOf(false) }
    LaunchedEffect(card.id) {
        revealed = true
    }

    val title = if (strings.isPersian) card.titleFa else card.titleEn
    val trigger = if (strings.isPersian) card.triggerFa else card.triggerEn
    val narrative = if (strings.isPersian) card.narrativeFa else card.narrativeEn
    val canClickOptions = canAct && (!isVote || !hasVoted)
    val waitingNames = waitingFor.mapNotNull { id -> players.firstOrNull { it.id == id }?.name }
    val votedNames = votes.keys.mapNotNull { id -> players.firstOrNull { it.id == id }?.name }

    GuildEdgeToEdgeDialog(
        onDismissRequest = { onDismiss?.invoke() },
        dismissOnBackPress = onDismiss != null,
        dismissOnClickOutside = onDismiss != null,
    ) {
        AnimatedVisibility(
            visible = revealed,
            // One timing family: a calm 230ms ease-out settle. A bouncy spring next to a
            // 220ms fade made the card read as out of sync with itself.
            enter = fadeIn(
                tween(
                    durationMillis = 230,
                    easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f),
                ),
            ) +
                scaleIn(
                    initialScale = 0.96f,
                    animationSpec = tween(
                        durationMillis = 230,
                        easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f),
                    ),
                ),
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.9f)
                    .shadow(20.dp, RoundedCornerShape(22.dp))
                    .testTag("dow_crossroads_dialog"),
                shape = RoundedCornerShape(22.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.4.dp, DeadOfWinterPalette.BiohazardCrimson),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ParchmentGrainBackdrop(modifier = Modifier.matchParentSize())

                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                        // Top Crimson & Gold Wax-Seal Crossroads Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            DeadOfWinterPalette.BiohazardDark,
                                            DeadOfWinterPalette.BiohazardCrimson,
                                            DeadOfWinterPalette.BiohazardDark,
                                        ),
                                    ),
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Wax Seal Medallion
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .shadow(4.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(DeadOfWinterPalette.CrossroadsHeaderAmber)
                                        .border(2.dp, BurnishedGoldBright, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Explore,
                                        contentDescription = strings.crossroads,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = strings.crossroads.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = if (strings.isPersian) 0.sp else 1.1.sp,
                                            ),
                                            color = BurnishedGoldBright,
                                        )
                                        if (card.vote) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = BurnishedGoldBright.copy(alpha = 0.22f),
                                                border = BorderStroke(0.8.dp, BurnishedGoldBright),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Icon(Icons.Default.Gavel, null, tint = BurnishedGoldBright, modifier = Modifier.size(10.dp))
                                                    Text(
                                                        text = strings.storyVote.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                                        color = BurnishedGoldBright,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                }
                            }
                        }

                        // Parchment Narrative & Decision Body
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DowFramedCardArtBanner(
                                artRes = DowCardArtCatalog.crossroadsArtworkRes(card),
                                contentDescription = title,
                                height = 108.dp,
                                cornerRadius = 12.dp,
                                borderColor = DeadOfWinterPalette.CrossroadsHeaderAmber.copy(alpha = 0.78f),
                                tintGlaze = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                scrimAlpha = 0.56f,
                                testTag = "dow_crossroads_modal_art",
                            )

                            // Verified Trigger Condition Ribbon
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DeadOfWinterPalette.SnowdriftPaperEdge,
                                border = BorderStroke(1.2.dp, DeadOfWinterPalette.CrossroadsHeaderAmber.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = ImperialJade,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${strings.t("TRIGGER MET", "شرط فعال شد")} · $triggeredByAction",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                            ),
                                            color = ImperialJade,
                                        )
                                        Text(
                                            text = trigger,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontStyle = FontStyle.Italic,
                                            ),
                                            color = DeadOfWinterPalette.WeatheredInk,
                                        )
                                    }
                                }
                            }

                            // Story Narrative Box
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = narrative,
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                                    color = DeadOfWinterPalette.WeatheredInk,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }

                            BrassOrnamentDivider()

                            if (isVote) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (hasVoted) {
                                        ImperialJade.copy(alpha = 0.14f)
                                    } else {
                                        DeadOfWinterPalette.CrossroadsHeaderAmber.copy(alpha = 0.16f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (hasVoted) ImperialJade else DeadOfWinterPalette.CrossroadsHeaderAmber,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dow_crossroads_vote_status"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = when {
                                                hasVoted -> strings.t(
                                                    "Your vote is sealed${viewerVoteOption?.let { " — Option ${if (it == 0) "A" else "B"}" } ?: ""}.",
                                                    "رأی شما ثبت شد${viewerVoteOption?.let { " — گزینه ${if (it == 0) "A" else "B"}" } ?: ""}.",
                                                )
                                                canAct -> strings.t(
                                                    "Table vote in progress — every player casts one ballot. Choose an option below to vote.",
                                                    "رأی‌گیری میز در جریان است — هر بازیکن یک رأی می‌دهد. برای رأی دادن یکی از گزینه‌های زیر را انتخاب کنید.",
                                                )
                                                else -> strings.t(
                                                    "The table is voting on this Crossroads. You can watch the card and its options; only eligible players cast ballots.",
                                                    "میز درباره این چهارراه رأی می‌دهد. می‌توانید کارت و گزینه‌هایش را ببینید؛ فقط بازیکنان واجد شرایط رأی می‌دهند.",
                                                )
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = DeadOfWinterPalette.WeatheredInk,
                                        )
                                        if (votedNames.isNotEmpty() || waitingNames.isNotEmpty()) {
                                            Text(
                                                text = strings.t(
                                                    "Voted: ${votedNames.joinToString(", ").ifBlank { "—" }} · Waiting: ${waitingNames.joinToString(", ").ifBlank { "—" }}",
                                                    "رأی داده‌اند: ${votedNames.joinToString("، ").ifBlank { "—" }} · در انتظار: ${waitingNames.joinToString("، ").ifBlank { "—" }}",
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeadOfWinterPalette.WeatheredInkMuted,
                                            )
                                        }
                                    }
                                }
                            } else if (!canAct) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dow_crossroads_readonly_notice"),
                                ) {
                                    Text(
                                        text = strings.t(
                                            "Only ${chooserName ?: "the active player"} chooses the path. You can view the card, options, and resolved decision anytime.",
                                            "فقط ${chooserName ?: "بازیکن فعال"} مسیر را انتخاب می‌کند. می‌توانید کارت، گزینه‌ها و تصمیم نهایی را هر زمان ببینید.",
                                        ),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = DeadOfWinterPalette.WeatheredInk,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }

                            Text(
                                text = when {
                                    isVote && canAct && !hasVoted -> strings.t("CAST YOUR VOTE", "رأی خود را ثبت کنید")
                                    isVote -> strings.t("TABLE VOTE OPTIONS", "گزینه‌های رأی‌گیری")
                                    canAct -> strings.t("CHOOSE YOUR PATH", "مسیر خود را انتخاب کنید")
                                    else -> strings.t("EVENT OPTIONS", "گزینه‌های رویداد")
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                ),
                                color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            )

                            // Parchment Decision Cards with Mechanical Effect Badges
                            card.options.forEachIndexed { index, option ->
                                val label = if (strings.isPersian) option.labelFa else option.labelEn
                                val result = if (strings.isPersian) option.resultFa else option.resultEn
                                val optionLetter = if (index == 0) "A" else "B"
                                val isMyVote = viewerVoteOption == index
                                val voteCount = votes.values.count { it == index }

                                Surface(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onChooseOption(index)
                                    },
                                    enabled = canClickOptions,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 64.dp)
                                        .testTag("dow_crossroads_option_$index"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isMyVote) {
                                        ImperialJade.copy(alpha = 0.16f)
                                    } else {
                                        DeadOfWinterPalette.SnowdriftPaperEdge
                                    },
                                    border = BorderStroke(
                                        if (isMyVote) 2.2.dp else 1.6.dp,
                                        if (isMyVote) ImperialJade else BurnishedGold,
                                    ),
                                    shadowElevation = 3.dp,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(DeadOfWinterPalette.BiohazardCrimson),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = optionLetter,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                                )
                                            }
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = DeadOfWinterPalette.BiohazardCrimson,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (isVote && voteCount > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = ImperialJade.copy(alpha = 0.16f),
                                                    border = BorderStroke(0.8.dp, ImperialJade),
                                                ) {
                                                    Text(
                                                        text = strings.t("$voteCount vote${if (voteCount == 1) "" else "s"}", "${strings.digit(voteCount)} رأی"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = ImperialJade,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            if (isMyVote) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = ImperialJade.copy(alpha = 0.18f),
                                                    border = BorderStroke(0.8.dp, ImperialJade),
                                                ) {
                                                    Text(
                                                        text = strings.t("YOUR VOTE", "رأی شما"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                        color = ImperialJade,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = result,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DeadOfWinterPalette.WeatheredInk,
                                        )

                                        if (option.effects.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                option.effects.forEach { effect ->
                                                    val negative = DowCrossroadsEngine.isNegativeEffect(effect)
                                                    val chipTint = if (negative) {
                                                        DeadOfWinterPalette.BiohazardCrimson
                                                    } else {
                                                        ImperialJade
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = chipTint.copy(alpha = 0.14f),
                                                        border = BorderStroke(1.dp, chipTint.copy(alpha = 0.55f)),
                                                    ) {
                                                        Text(
                                                            text = DowCrossroadsEngine.effectChipLabel(effect, strings.isPersian),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 10.sp,
                                                            ),
                                                            color = chipTint,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
}

@Composable
private fun CriteriaStatusChip(
    label: String,
    met: Boolean,
) {
    val tint = if (met) ImperialJade else DeadOfWinterPalette.CrossroadsHeaderAmber
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = DeadOfWinterPalette.WeatheredInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ParchmentNoticeBox(text: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = DeadOfWinterPalette.WeatheredInk,
            modifier = Modifier.padding(10.dp),
        )
    }
}

/**
 * Draws subtle aged parchment fiber grain, warm vignette edge shading, and a double sepia ink rule.
 */
@Composable
private fun ParchmentGrainBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val edgeTint = DeadOfWinterPalette.SnowdriftPaperEdge
        val inkLine = DeadOfWinterPalette.CrossroadsHeaderAmber.copy(alpha = 0.22f)
        val fiberColor = DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.055f)

        // Subtle horizontal parchment paper fibers
        val step = 14.dp.toPx()
        var y = step
        var idx = 0
        while (y < size.height) {
            val inset = if (idx % 2 == 0) 12.dp.toPx() else 28.dp.toPx()
            drawLine(
                color = fiberColor,
                start = Offset(inset, y),
                end = Offset(size.width - inset, y + 1.5f),
                strokeWidth = 1f,
            )
            y += step
            idx++
        }

        // Warm weathered parchment corner/edge vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, edgeTint.copy(alpha = 0.42f)),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = size.maxDimension * 0.72f,
            ),
        )

        // Double aged ink frame inset
        val insetOuter = 7.dp.toPx()
        val radius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        drawRoundRect(
            color = inkLine,
            topLeft = Offset(insetOuter, insetOuter),
            size = Size(size.width - insetOuter * 2, size.height - insetOuter * 2),
            cornerRadius = radius,
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}
