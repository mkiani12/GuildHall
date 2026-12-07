package com.example.games.deadofwinter.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * One coherent art direction for the whole game: a frozen 1950s town printed on aged paper,
 * laid on a dark table, with rust, blood and hazard-yellow only as accents.
 */
object DowTokens {
    // Table and paper
    val Table = Color(0xFF120F0C)
    val TableWood = Color(0xFF241A13)
    val TableEdge = Color(0xFF080706)
    val Ink = Color(0xFF1B1917)
    val InkSoft = Color(0xFF39332C)
    val Charcoal = Color(0xFF24221F)
    val Parchment = Color(0xFFD8C9A6)
    val ParchmentLight = Color(0xFFEDE4CE)
    val ParchmentWarm = Color(0xFFCBB88E)
    val ParchmentDark = Color(0xFFA8926A)
    val PaperShadow = Color(0xFF6E5C3F)
    val Bone = Color(0xFFF4EEDC)

    // Printed accents (use sparingly)
    val Oxblood = Color(0xFF6F1D27)
    val Crimson = Color(0xFF9B2340)
    val Blood = Color(0xFF4A1118)
    val Rust = Color(0xFF8A4B2A)
    val Hazard = Color(0xFFC9A227)
    val Brass = Color(0xFFB08A4A)
    val Gold = Color(0xFFC9A227)
    val Moss = Color(0xFF4F6B4E)
    val Frost = Color(0xFF8EA3B0)
    val Steel = Color(0xFF5B6B72)
    val Navy = Color(0xFF1F2B38)
    val NavyLight = Color(0xFF2C3D4D)
    val Snow = Color(0xFFDCE6EA)
    val Purple = Color(0xFF5B4565)
    // Backwards-compatible semantic aliases used by older components.
    val Green = Moss
    val ColonyNavy = Navy
    val ColonyNavyLight = NavyLight

    val PlayerColors = listOf(
        Color(0xFFA83232),
        Color(0xFF2E5F86),
        Color(0xFF4C6B4C),
        Color(0xFFB08A2E),
        Color(0xFF684A72),
    )

    fun playerColor(index: Int): Color = PlayerColors[index.coerceIn(0, PlayerColors.lastIndex)]

    // Spacing scale
    val Xxs = 2.dp
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp

    // Shape/line
    val CardRadius = 6.dp
    val CardCorner = CardRadius
    val PanelRadius = 10.dp
    val Hairline = 1.dp
    val StrongLine = 2.dp
}
