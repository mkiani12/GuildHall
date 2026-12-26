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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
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
 * Tappable status chip wrapper: keeps the visible chip exactly where it was, guarantees a 40dp
 * touch target, and opens a parchment popover that explains the status mechanically and in the
 * current situation. The popover is a separate [Popup], so opening it never shifts the board.
 *
 * Mirrors the [DowHelpTip] popover pattern (outside-tap/back dismiss, 160ms fade + scale on first
 * open, no layout movement) but wraps arbitrary chip content instead of drawing its own "?".
 */
@Composable
fun DowStatusHint(
    titleEn: String,
    titleFa: String,
    bodyEn: String,
    bodyFa: String,
    strings: DowStrings,
    testTag: String,
    modifier: Modifier = Modifier,
    popoverTestTag: String = dowStatusHintPopoverTag(testTag),
    content: @Composable () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var expanded by remember { mutableStateOf(false) }
    var hasShownOnce by remember { mutableStateOf(false) }

    // Keep the parchment card on-screen near any board edge or corner.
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
                val below = anchorBounds.bottom + 6
                val y = if (below + popupContentSize.height <= windowSize.height) {
                    below
                } else {
                    (anchorBounds.top - popupContentSize.height - 6).coerceAtLeast(0)
                }
                return IntOffset(x, y)
            }
        }
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable {
                haptics.cardTap()
                expanded = !expanded
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        content()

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
                            .testTag(popoverTestTag),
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
                                modifier = Modifier,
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
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = DeadOfWinterPalette.SnowdriftPaper,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                                Text(
                                    text = strings.t(titleEn, titleFa),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.3.sp,
                                    ),
                                    color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable { expanded = false }
                                        .testTag("${popoverTestTag}_close"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.close,
                                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            Text(
                                text = strings.t(bodyEn, bodyFa),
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

/**
 * `dow_status_hint_bandit` -> `dow_status_hint_popover_bandit`, so every call site keeps the
 * required `dow_status_hint_popover_<name>` convention without repeating the string.
 */
fun dowStatusHintPopoverTag(testTag: String): String =
    if (testTag.startsWith("dow_status_hint_")) {
        "dow_status_hint_popover_" + testTag.removePrefix("dow_status_hint_")
    } else {
        "${testTag}_popover"
    }
