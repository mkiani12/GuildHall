package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowPanicDeck
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Weathered-parchment Panic Deck UI Overlay triggered when the Colony's aggregate noise level
 * reaches or exceeds [DowPanicDeck.NOISE_THRESHOLD]. Supports drawing a facedown Panic card
 * and resolving its printed consequence directly onto the authoritative game state.
 */
@Composable
fun DowPanicOverlay(
    state: DowGameState,
    strings: DowStrings,
    onDrawPanic: () -> Unit,
    onResolvePanic: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val activePanic = state.activePanic
    val totalNoise = DowPanicDeck.totalNoise(state)
    val threshold = DowPanicDeck.NOISE_THRESHOLD
    val thresholdExceeded = totalNoise >= threshold || activePanic != null
    val drawnCard = activePanic?.takeIf { it.drawn }?.cardId?.let(DowPanicDeck::cardById)
    val canDismiss = activePanic == null

    GuildEdgeToEdgeDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        dismissOnBackPress = canDismiss,
        dismissOnClickOutside = canDismiss,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .fillMaxHeight(0.92f)
                .shadow(14.dp, RoundedCornerShape(20.dp))
                .testTag("dow_panic_overlay"),
            shape = RoundedCornerShape(20.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(2.2.dp, DeadOfWinterPalette.CrisisHeaderCrimson),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                PanicParchmentDistressCanvas(modifier = Modifier.matchParentSize())

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                ) {
                    // Crimson Parchment Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DeadOfWinterPalette.CrisisHeaderCrimson)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(DeadOfWinterPalette.BiohazardDark)
                                .border(1.4.dp, BurnishedGoldBright, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = strings.t("Panic", "وحشت"),
                                tint = DeadOfWinterPalette.ExposureDieGold,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.t("COLONY PANIC DECK", "دسته کارت‌های وحشت کلنی"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                ),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                            )
                            Text(
                                text = if (thresholdExceeded) {
                                    strings.t(
                                        "Noise threshold breached — resolve Panic!",
                                        "آستانه سر و صدا شکسته شد — وحشت را حل کنید!",
                                    )
                                } else {
                                    strings.t(
                                        "Triggers when Colony noise reaches ${strings.digit(threshold)}",
                                        "هنگام رسیدن سر و صدا به ${strings.digit(threshold)} فعال می‌شود",
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = DeadOfWinterPalette.ExposureDieGold,
                            )
                        }
                        if (canDismiss) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dow_panic_close_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.close,
                                    tint = DeadOfWinterPalette.SnowdriftPaper,
                                )
                            }
                        }
                    }

                    // Body Content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Noise Threshold Meter & Deck Status Strip
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.7f),
                            border = BorderStroke(
                                width = 1.2.dp,
                                color = if (thresholdExceeded) {
                                    DeadOfWinterPalette.BiohazardCrimson
                                } else {
                                    BurnishedGold.copy(alpha = 0.6f)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_panic_noise_meter"),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${strings.t("NOISE LEVEL", "سطح سر و صدا")}: ${strings.ratio(totalNoise, threshold)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = if (thresholdExceeded) {
                                            DeadOfWinterPalette.BiohazardCrimson
                                        } else {
                                            DeadOfWinterPalette.WeatheredInk
                                        },
                                    )
                                    Text(
                                        text = "${strings.deck}: ${strings.digit(state.panicDeck.size.coerceAtLeast(if (state.panicDiscard.isEmpty()) DowPanicDeck.cards.size else 0))} · ${strings.discard}: ${strings.digit(state.panicDiscard.size)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = DeadOfWinterPalette.WeatheredInkMuted,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    for (step in 1..threshold) {
                                        val filled = totalNoise >= step || (activePanic != null && activePanic.triggeredAtNoise >= step)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    when {
                                                        filled && step >= threshold -> DeadOfWinterPalette.BiohazardCrimson
                                                        filled -> DeadOfWinterPalette.NoiseAmber
                                                        else -> DeadOfWinterPalette.SnowdriftPaper
                                                    },
                                                )
                                                .border(
                                                    width = 0.9.dp,
                                                    color = DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.4f),
                                                    shape = RoundedCornerShape(4.dp),
                                                ),
                                        )
                                    }
                                }
                            }
                        }

                        // Animated Switch between Facedown Panic Deck and Revealed Panic Card
                        AnimatedContent(
                            targetState = drawnCard,
                            transitionSpec = {
                                (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                                    fadeOut(tween(180))
                            },
                            label = "dow_panic_card_reveal",
                        ) { revealed ->
                            if (revealed == null) {
                                // STAGE 1: FACEDOWN PANIC DECK READY TO DRAW
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = DeadOfWinterPalette.WeatheredCardDark,
                                    border = BorderStroke(2.dp, BurnishedGold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dow_panic_deck_card"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .background(DeadOfWinterPalette.CrisisHeaderCrimson)
                                                .border(2.dp, BurnishedGoldBright, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = DeadOfWinterPalette.ExposureDieGold,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        }
                                        Text(
                                            text = if (thresholdExceeded) {
                                                strings.t(
                                                    "NOISE HAS ALERTED THE DEAD",
                                                    "سر و صدا مردگان را خبردار کرده است",
                                                )
                                            } else {
                                                strings.t(
                                                    "THE COLONY HOLDS ITS BREATH",
                                                    "کلنی نفس در سینه حبس کرده است",
                                                )
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                                            ),
                                            color = DeadOfWinterPalette.SnowdriftPaper,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = if (thresholdExceeded) {
                                                strings.t(
                                                    "Draw the top card from the Panic Deck and resolve its consequence immediately.",
                                                    "کارت بالای دسته وحشت را بکشید و پیامد آن را فوراً اجرا کنید.",
                                                )
                                            } else {
                                                strings.t(
                                                    "Keep noise below ${strings.digit(threshold)} across the Colony and Outskirts to avoid triggering a Panic card.",
                                                    "سر و صدا را زیر ${strings.digit(threshold)} نگه دارید تا کارت وحشت فعال نشود.",
                                                )
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                            color = DeadOfWinterPalette.GlacierIce,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Button(
                                            onClick = {
                                                haptics.milestoneConfirm()
                                                onDrawPanic()
                                            },
                                            enabled = thresholdExceeded,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = DeadOfWinterPalette.BiohazardCrimson,
                                                contentColor = DeadOfWinterPalette.SnowdriftPaper,
                                            ),
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("dow_panic_draw_btn"),
                                        ) {
                                            Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = strings.t("Draw Panic Card", "کشیدن کارت وحشت"),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                            )
                                        }
                                    }
                                }
                            } else {
                                // STAGE 2: REVEALED PARCHMENT PANIC CARD & CONSEQUENCE CHOICES
                                val cardTitle = if (strings.isPersian) revealed.titleFa else revealed.titleEn
                                val cardStory = if (strings.isPersian) revealed.storyFa else revealed.storyEn
                                val severityTag = if (strings.isPersian) revealed.severityTagFa else revealed.severityTagEn

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                    border = BorderStroke(1.8.dp, DeadOfWinterPalette.BiohazardCrimson),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dow_panic_revealed_card"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = DeadOfWinterPalette.BiohazardCrimson,
                                            ) {
                                                Text(
                                                    text = severityTag,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Black,
                                                        letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                                                    ),
                                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                            Text(
                                                text = strings.t("PANIC CONSEQUENCE", "پیامد وحشت"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = DeadOfWinterPalette.WeatheredInkMuted,
                                            )
                                        }

                                        Text(
                                            text = cardTitle,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                            color = DeadOfWinterPalette.WeatheredInk,
                                        )

                                        DowFramedCardArtBanner(
                                            artRes = DowCardArtCatalog.panicArtworkRes(),
                                            contentDescription = cardTitle,
                                            height = 104.dp,
                                            cornerRadius = 10.dp,
                                            borderColor = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.72f),
                                            tintGlaze = DeadOfWinterPalette.BiohazardCrimson,
                                            scrimAlpha = 0.56f,
                                            testTag = "dow_panic_card_art",
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.65f),
                                            border = BorderStroke(1.dp, DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = cardStory,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontStyle = FontStyle.Italic,
                                                    lineHeight = 20.sp,
                                                ),
                                                color = DeadOfWinterPalette.WeatheredInk,
                                                modifier = Modifier.padding(10.dp),
                                            )
                                        }

                                        // Consequence resolution buttons
                                        revealed.options.forEachIndexed { idx, opt ->
                                            val optLabel = if (strings.isPersian) opt.labelFa else opt.labelEn
                                            val optConsequence = if (strings.isPersian) opt.consequenceFa else opt.consequenceEn
                                            Button(
                                                onClick = {
                                                    haptics.milestoneConfirm()
                                                    onResolvePanic(idx)
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (idx == 0) {
                                                        DeadOfWinterPalette.CrisisHeaderCrimson
                                                    } else {
                                                        DeadOfWinterPalette.CrossroadsHeaderAmber
                                                    },
                                                    contentColor = DeadOfWinterPalette.SnowdriftPaper,
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 52.dp)
                                                    .testTag("dow_panic_resolve_opt_$idx"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Gavel,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = optLabel,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                    )
                                                    Text(
                                                        text = optConsequence,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DeadOfWinterPalette.ExposureDieGold,
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = strings.t(
                                                "Resolving Panic calms ${strings.digit(DowPanicDeck.NOISE_CLEARED_ON_RESOLVE)} noise tokens across the board.",
                                                "حل کردن وحشت ${strings.digit(DowPanicDeck.NOISE_CLEARED_ON_RESOLVE)} نشانه سر و صدا را آرام می‌کند.",
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeadOfWinterPalette.WeatheredInkMuted,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        if (canDismiss) {
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text(
                                    text = strings.close,
                                    color = DeadOfWinterPalette.WeatheredInk,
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
private fun PanicParchmentDistressCanvas(modifier: Modifier = Modifier) {
    val crimson = DeadOfWinterPalette.BiohazardCrimson
    val edge = DeadOfWinterPalette.SnowdriftPaperEdge
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(crimson.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width, 0f),
                radius = size.maxDimension * 0.65f,
            ),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, edge.copy(alpha = 0.45f)),
            ),
        )
    }
}
