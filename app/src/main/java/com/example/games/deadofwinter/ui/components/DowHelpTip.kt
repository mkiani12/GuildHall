package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Tiny thumb-friendly "?" affordance that opens a manual, dismissible parchment popover.
 * The helper stays inside a fixed 32dp circle so it never competes with a lobby, board or footer
 * primary action; the explanation floats above the tabletop and closes on outside tap or the X.
 */
@Composable
fun DowHelpTip(
    textEn: String,
    textFa: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    testTag: String = "dow_help_tip",
    titleEn: String = "How this works",
    titleFa: String = "این بخش چطور کار می‌کند",
    /** Compact footprint for dense rows (chips, buttons); roomy rows keep the full target. */
    compact: Boolean = false,
) {
    val haptics = rememberBoardHaptics()
    var expanded by remember { mutableStateOf(false) }
    // Entrance animates on the first open only; later opens are instant, so repeat use feels fast.
    var hasShownOnce by remember { mutableStateOf(false) }
    // Keep the tiny manual popover fully on-screen near any edge or corner.
    val positionProvider = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = anchorBounds.left
                    .coerceAtMost(windowSize.width - popupContentSize.width)
                    .coerceAtLeast(0)
                val below = anchorBounds.bottom + 8
                val y = if (below + popupContentSize.height <= windowSize.height) {
                    below
                } else {
                    (anchorBounds.top - popupContentSize.height - 8).coerceAtLeast(0)
                }
                return IntOffset(x, y)
            }
        }
    }

    val outerSize = 48.dp
    val visualSize = if (compact) 26.dp else 32.dp
    val iconSize = if (compact) 15.dp else 17.dp

    Box(modifier = modifier.size(outerSize), contentAlignment = Alignment.Center) {
        // The touch target wraps the visual and stays inside the row's footprint.
        Box(
            modifier = Modifier
                .size(outerSize)
                .clickable {
                    haptics.cardTap()
                    expanded = !expanded
                }
                .testTag(testTag),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(visualSize),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f),
                border = BorderStroke(1.1.dp, BurnishedGold.copy(alpha = 0.75f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = strings.t("Help", "راهنما"),
                        tint = BurnishedGold,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }

        if (expanded) {
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                var appeared by remember { mutableStateOf(false) }
                val animateEntrance = remember { !hasShownOnce }
                LaunchedEffect(Unit) {
                    appeared = true
                    hasShownOnce = true
                }
                AnimatedVisibility(
                    visible = appeared,
                    enter = if (animateEntrance) {
                        fadeIn(tween(durationMillis = 160)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = tween(durationMillis = 160),
                            )
                    } else {
                        EnterTransition.None
                    },
                    exit = ExitTransition.None,
                ) {
                Surface(
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 290.dp)
                        .testTag("${testTag}_popover"),
                    shape = RoundedCornerShape(14.dp),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    border = BorderStroke(1.4.dp, BurnishedGold),
                    shadowElevation = 10.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(DeadOfWinterPalette.CrossroadsHeaderAmber, CircleShape)
                                    .border(1.dp, BurnishedGold, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = null,
                                    tint = DeadOfWinterPalette.SnowdriftPaper,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = strings.t(titleEn, titleFa),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                                ),
                                color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { expanded = false }
                                    .testTag("${testTag}_close"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    modifier = Modifier.size(28.dp),
                                    shape = CircleShape,
                                    color = DeadOfWinterPalette.SnowdriftPaperEdge,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.close,
                                            tint = DeadOfWinterPalette.WeatheredInkMuted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = strings.t(textEn, textFa),
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                            color = DeadOfWinterPalette.WeatheredInk,
                            textAlign = TextAlign.Start,
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = strings.t("Tap outside to close.", "برای بستن بیرون را لمس کنید."),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                }
                }
            }
        }
    }
}
