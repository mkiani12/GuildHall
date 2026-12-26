package com.example.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings

/**
 * Returns `0.sp` in Persian (RTL) so Arabic/Persian cursive glyphs never disconnect,
 * and [ltr] in English/LTR.
 */
@Composable
fun localizedLetterSpacing(ltr: TextUnit): TextUnit =
    if (LocalAppStrings.current.isPersian) 0.sp else ltr

/**
 * Mirrors directional progression icons (such as `SkipNext` on End Turn / Skip Step buttons)
 * horizontally when the active layout direction is RTL.
 */
@Composable
fun Modifier.mirrorForRtl(): Modifier =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        this.graphicsLayer { scaleX = -1f }
    } else {
        this
    }
