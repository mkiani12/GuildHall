package com.example.games.deadofwinter.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Small, shared vector glyphs for the board surface. Every instrument on the table carries one,
 * so morale, food, waste, the round, rooms and doors are recognizable without reading a label
 * (shape + glyph + label, never color alone). All size-relative: pass the glyph center and radius.
 */
object DowBoardGlyphs {

    fun DrawScope.heart(center: Offset, r: Float, color: Color) {
        val path = Path().apply {
            moveTo(center.x, center.y + r * 0.75f)
            cubicTo(
                center.x - r * 1.1f, center.y - r * 0.1f,
                center.x - r * 0.5f, center.y - r * 0.9f,
                center.x, center.y - r * 0.35f,
            )
            cubicTo(
                center.x + r * 0.5f, center.y - r * 0.9f,
                center.x + r * 1.1f, center.y - r * 0.1f,
                center.x, center.y + r * 0.75f,
            )
            close()
        }
        drawPath(path, color)
    }

    fun DrawScope.tin(center: Offset, r: Float, color: Color) {
        drawRect(color, topLeft = Offset(center.x - r * 0.7f, center.y - r * 0.95f), size = Size(r * 1.4f, r * 1.9f))
        drawOval(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(center.x - r * 0.7f, center.y - r * 1.15f),
            size = Size(r * 1.4f, r * 0.45f),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.6f),
            start = Offset(center.x - r * 0.7f, center.y - r * 0.3f),
            end = Offset(center.x + r * 0.7f, center.y - r * 0.3f),
            strokeWidth = 1.6f,
        )
    }

    fun DrawScope.trash(center: Offset, r: Float, color: Color) {
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - r * 0.7f, center.y - r * 0.5f),
            size = Size(r * 1.4f, r * 1.45f),
            cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
        )
        drawRect(color, topLeft = Offset(center.x - r * 0.9f, center.y - r * 0.82f), size = Size(r * 1.8f, r * 0.3f))
        drawLine(Color.White.copy(alpha = 0.5f), Offset(center.x - r * 0.3f, center.y - r * 0.3f), Offset(center.x - r * 0.3f, center.y + r * 0.75f), strokeWidth = 1.4f)
        drawLine(Color.White.copy(alpha = 0.5f), Offset(center.x + r * 0.3f, center.y - r * 0.3f), Offset(center.x + r * 0.3f, center.y + r * 0.75f), strokeWidth = 1.4f)
    }

    fun DrawScope.hourglass(center: Offset, r: Float, color: Color) {
        drawLine(color, Offset(center.x - r * 0.6f, center.y - r * 0.8f), Offset(center.x + r * 0.6f, center.y - r * 0.8f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        drawLine(color, Offset(center.x - r * 0.6f, center.y + r * 0.8f), Offset(center.x + r * 0.6f, center.y + r * 0.8f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        val glass = Path().apply {
            moveTo(center.x - r * 0.45f, center.y - r * 0.7f)
            lineTo(center.x + r * 0.45f, center.y - r * 0.7f)
            lineTo(center.x, center.y)
            lineTo(center.x + r * 0.45f, center.y + r * 0.7f)
            lineTo(center.x - r * 0.45f, center.y + r * 0.7f)
            lineTo(center.x, center.y)
            close()
        }
        drawPath(glass, color, style = Stroke(width = r * 0.16f))
    }

    fun DrawScope.bed(center: Offset, r: Float, color: Color) {
        drawRoundRect(
            color = color.copy(alpha = 0.35f),
            topLeft = Offset(center.x - r * 0.95f, center.y - r * 0.45f),
            size = Size(r * 1.9f, r * 1.1f),
            cornerRadius = CornerRadius(r * 0.14f, r * 0.14f),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - r * 0.95f, center.y - r * 0.15f),
            size = Size(r * 1.9f, r * 0.8f),
            cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
            style = Stroke(width = r * 0.14f),
        )
        drawCircle(color, radius = r * 0.24f, center = Offset(center.x - r * 0.55f, center.y - r * 0.15f))
    }

    fun DrawScope.toolbox(center: Offset, r: Float, color: Color) {
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - r * 0.85f, center.y - r * 0.3f),
            size = Size(r * 1.7f, r * 1.05f),
            cornerRadius = CornerRadius(r * 0.14f, r * 0.14f),
        )
        drawArc(
            color = color,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - r * 0.4f, center.y - r * 0.85f),
            size = Size(r * 0.8f, r * 0.8f),
            style = Stroke(width = r * 0.16f),
        )
        drawLine(Color.White.copy(alpha = 0.55f), Offset(center.x - r * 0.85f, center.y), Offset(center.x + r * 0.85f, center.y), strokeWidth = 1.5f)
    }

    fun DrawScope.cross(center: Offset, r: Float, color: Color) {
        drawRect(color, topLeft = Offset(center.x - r * 0.26f, center.y - r * 0.85f), size = Size(r * 0.52f, r * 1.7f))
        drawRect(color, topLeft = Offset(center.x - r * 0.85f, center.y - r * 0.26f), size = Size(r * 1.7f, r * 0.52f))
    }

    fun DrawScope.radio(center: Offset, r: Float, color: Color) {
        drawCircle(color, radius = r * 0.6f, center = center, style = Stroke(width = r * 0.16f))
        drawCircle(color, radius = r * 0.16f, center = center)
        drawArc(
            color = color,
            startAngle = -50f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(center.x + r * 0.25f, center.y - r * 0.5f),
            size = Size(r * 0.9f, r),
            style = Stroke(width = r * 0.14f),
        )
        drawLine(color, Offset(center.x - r * 0.15f, center.y - r * 0.9f), Offset(center.x + r * 0.15f, center.y - r * 0.55f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    }

    fun DrawScope.book(center: Offset, r: Float, color: Color) {
        val left = Path().apply {
            moveTo(center.x - r * 0.9f, center.y - r * 0.7f)
            lineTo(center.x - r * 0.05f, center.y - r * 0.5f)
            lineTo(center.x - r * 0.05f, center.y + r * 0.8f)
            lineTo(center.x - r * 0.9f, center.y + r * 0.6f)
            close()
        }
        val right = Path().apply {
            moveTo(center.x + r * 0.9f, center.y - r * 0.7f)
            lineTo(center.x + r * 0.05f, center.y - r * 0.5f)
            lineTo(center.x + r * 0.05f, center.y + r * 0.8f)
            lineTo(center.x + r * 0.9f, center.y + r * 0.6f)
            close()
        }
        drawPath(left, color)
        drawPath(right, color.copy(alpha = 0.75f))
    }

    fun DrawScope.flame(center: Offset, r: Float, color: Color) {
        val path = Path().apply {
            moveTo(center.x, center.y - r * 0.9f)
            cubicTo(
                center.x + r * 0.7f, center.y - r * 0.25f,
                center.x + r * 0.55f, center.y + r * 0.8f,
                center.x, center.y + r * 0.85f,
            )
            cubicTo(
                center.x - r * 0.55f, center.y + r * 0.8f,
                center.x - r * 0.7f, center.y - r * 0.25f,
                center.x, center.y - r * 0.9f,
            )
            close()
        }
        drawPath(path, color)
        drawCircle(Color.White.copy(alpha = 0.5f), radius = r * 0.22f, center = Offset(center.x, center.y + r * 0.3f))
    }

    fun DrawScope.shield(center: Offset, r: Float, color: Color) {
        val path = Path().apply {
            moveTo(center.x, center.y - r * 0.95f)
            lineTo(center.x + r * 0.85f, center.y - r * 0.5f)
            lineTo(center.x + r * 0.6f, center.y + r * 0.55f)
            lineTo(center.x, center.y + r * 0.95f)
            lineTo(center.x - r * 0.6f, center.y + r * 0.55f)
            lineTo(center.x - r * 0.85f, center.y - r * 0.5f)
            close()
        }
        drawPath(path, color)
    }
}

/** Composable-friendly draw call: `Canvas { DowBoardGlyphs.run { heart(center, r, tint) } }`. */
fun DrawScope.drawBoardGlyph(
    glyph: DowBoardGlyphKind,
    color: Color,
) {
    val c = center
    val r = size.minDimension * 0.38f
    with(DowBoardGlyphs) {
        when (glyph) {
            DowBoardGlyphKind.HEART -> heart(c, r, color)
            DowBoardGlyphKind.TIN -> tin(c, r, color)
            DowBoardGlyphKind.TRASH -> trash(c, r, color)
            DowBoardGlyphKind.HOURGLASS -> hourglass(c, r, color)
            DowBoardGlyphKind.BED -> bed(c, r, color)
            DowBoardGlyphKind.TOOLBOX -> toolbox(c, r, color)
            DowBoardGlyphKind.CROSS -> cross(c, r, color)
            DowBoardGlyphKind.RADIO -> radio(c, r, color)
            DowBoardGlyphKind.BOOK -> book(c, r, color)
            DowBoardGlyphKind.FLAME -> flame(c, r, color)
            DowBoardGlyphKind.SHIELD -> shield(c, r, color)
        }
    }
}

enum class DowBoardGlyphKind { HEART, TIN, TRASH, HOURGLASS, BED, TOOLBOX, CROSS, RADIO, BOOK, FLAME, SHIELD }