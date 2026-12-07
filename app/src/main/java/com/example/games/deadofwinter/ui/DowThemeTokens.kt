package com.example.games.deadofwinter.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Visual language taken from the physical Persian edition: aged parchment, rust and blood
 * splatter, sepia photographs, charcoal hazard panels, deep colony navy and a crimson exposure die.
 */
object DowTokens {
    val Ink = Color(0xFF1B1917)
    val Charcoal = Color(0xFF24221F)
    val Parchment = Color(0xFFD8C9A6)
    val ParchmentLight = Color(0xFFE9E2CF)
    val ParchmentDark = Color(0xFFB9A77F)
    val Bone = Color(0xFFF2ECD9)
    val ColonyNavy = Color(0xFF27313F)
    val ColonyNavyLight = Color(0xFF344556)
    val Oxblood = Color(0xFF7A1F2B)
    val Crimson = Color(0xFF9B2340)
    val Hazard = Color(0xFFC9A227)
    val Moss = Color(0xFF5E6248)
    val Rust = Color(0xFF8A4B2A)
    val Frost = Color(0xFF8EA3B0)
    val Snow = Color(0xFFDCE6EA)
    val Gold = Color(0xFFC9A227)
    val Green = Color(0xFF4F7A58)
    val Purple = Color(0xFF6A4A78)

    val CardCorner = 14.dp
    val CardBorder = 1.5.dp

    val PlayerColors = listOf(
        Color(0xFFB23A3A),
        Color(0xFF2F6690),
        Color(0xFF4F7A58),
        Color(0xFFC9A227),
        Color(0xFF6A4A78),
    )

    fun playerColor(index: Int): Color = PlayerColors[index.coerceIn(0, PlayerColors.lastIndex)]
}
