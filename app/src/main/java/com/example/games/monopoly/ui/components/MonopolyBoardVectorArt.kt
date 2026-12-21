package com.example.games.monopoly.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.games.monopoly.model.MonopolySpaceSpec
import com.example.games.monopoly.model.MonopolySpaceType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bespoke heirloom parlor vector artwork helpers for the Monopoly Classic board Canvas.
 * All pigments are sourced exclusively from [MonopolyPalette] and core theme tokens.
 */
internal object MonopolyBoardVectorArt {

    fun DrawScope.drawBrassCornerBrackets(
        width: Float,
        height: Float,
        armLen: Float,
        thickness: Float,
    ) {
        val corners = listOf(
            Triple(0f, 0f, 0f),
            Triple(width, 0f, 90f),
            Triple(width, height, 180f),
            Triple(0f, height, 270f),
        )
        for ((cx, cy, deg) in corners) {
            rotate(degrees = deg, pivot = Offset(cx, cy)) {
                val path = Path().apply {
                    moveTo(cx, cy)
                    lineTo(cx + armLen, cy)
                    lineTo(cx + armLen - thickness * 0.45f, cy + thickness)
                    lineTo(cx + thickness, cy + thickness)
                    lineTo(cx + thickness, cy + armLen - thickness * 0.45f)
                    lineTo(cx, cy + armLen)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MonopolyPalette.BrassHighlight,
                            MonopolyPalette.BrassMid,
                            MonopolyPalette.BrassDark,
                        ),
                        start = Offset(cx, cy),
                        end = Offset(cx + armLen, cy + armLen),
                    ),
                )
                drawPath(
                    path = path,
                    color = MonopolyPalette.BoardWoodOuter.copy(alpha = 0.65f),
                    style = Stroke(width = 1f),
                )
                // Tiny brass rivets
                val rivetR = (thickness * 0.24f).coerceAtLeast(1.4f)
                drawCircle(
                    color = MonopolyPalette.BrassDark,
                    radius = rivetR,
                    center = Offset(cx + armLen * 0.72f, cy + thickness * 0.5f),
                )
                drawCircle(
                    color = MonopolyPalette.BrassDark,
                    radius = rivetR,
                    center = Offset(cx + thickness * 0.5f, cy + armLen * 0.72f),
                )
            }
        }
    }

    fun DrawScope.drawParlorCenterBackdrop(centerRect: Rect) {
        val cx = centerRect.center.x
        val cy = centerRect.center.y
        val cw = centerRect.width
        val ch = centerRect.height

        // 1. Rich emerald velvet radial spotlight
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    MonopolyPalette.BoardCenterFeltLight,
                    MonopolyPalette.BoardCenterFelt,
                    MonopolyPalette.BoardCenterFeltDeep,
                    MonopolyPalette.BoardFeltVignette,
                ),
                center = Offset(cx, cy),
                radius = maxOf(cw, ch) * 0.72f,
            ),
            topLeft = centerRect.topLeft,
            size = centerRect.size,
        )

        // 2. Subtle Art Deco geometric sunburst rays behind the emblem
        val rayCount = 24
        val rayInner = minOf(cw, ch) * 0.14f
        val rayOuter = minOf(cw, ch) * 0.46f
        for (i in 0 until rayCount) {
            val angle = (i * 2.0 * PI / rayCount)
            val p1 = Offset(cx + (cos(angle) * rayInner).toFloat(), cy + (sin(angle) * rayInner).toFloat())
            val p2 = Offset(cx + (cos(angle) * rayOuter).toFloat(), cy + (sin(angle) * rayOuter).toFloat())
            drawLine(
                color = MonopolyPalette.BoardFiligreeGold.copy(alpha = if (i % 2 == 0) 0.12f else 0.055f),
                start = p1,
                end = p2,
                strokeWidth = if (i % 2 == 0) 1.5f else 0.9f,
            )
        }

        // 3. Recessed inner border shadow (gives tiles physical height above the felt)
        drawRect(
            color = MonopolyPalette.TokenShadowInk.copy(alpha = 0.42f),
            topLeft = centerRect.topLeft,
            size = centerRect.size,
            style = Stroke(width = 5f),
        )

        // 4. Double gilded filigree frame + Art Deco corner diamonds
        val inset1 = 7f
        val inset2 = 13f
        drawRect(
            color = MonopolyPalette.BoardFiligreeGold.copy(alpha = 0.78f),
            topLeft = Offset(centerRect.left + inset1, centerRect.top + inset1),
            size = Size(cw - inset1 * 2f, ch - inset1 * 2f),
            style = Stroke(width = 1.9f),
        )
        drawRect(
            color = MonopolyPalette.BoardFiligreeGold.copy(alpha = 0.34f),
            topLeft = Offset(centerRect.left + inset2, centerRect.top + inset2),
            size = Size(cw - inset2 * 2f, ch - inset2 * 2f),
            style = Stroke(width = 1f),
        )

        val dSize = 5.5f
        val cornerPts = listOf(
            Offset(centerRect.left + inset2, centerRect.top + inset2),
            Offset(centerRect.right - inset2, centerRect.top + inset2),
            Offset(centerRect.right - inset2, centerRect.bottom - inset2),
            Offset(centerRect.left + inset2, centerRect.bottom - inset2),
        )
        for (pt in cornerPts) {
            val diamond = Path().apply {
                moveTo(pt.x, pt.y - dSize)
                lineTo(pt.x + dSize, pt.y)
                lineTo(pt.x, pt.y + dSize)
                lineTo(pt.x - dSize, pt.y)
                close()
            }
            drawPath(diamond, color = MonopolyPalette.BoardFiligreeGold.copy(alpha = 0.72f))
        }

        // 5. Physical 3D angled Community Chest deck (top-left of felt) & Chance deck (bottom-right of felt)
        val deckW = cw * 0.24f
        val deckH = ch * 0.18f
        drawAngledCardDeck(
            center = Offset(centerRect.left + cw * 0.21f, centerRect.top + ch * 0.22f),
            deckSize = Size(deckW, deckH),
            angleDeg = -28f,
            topColor = MonopolyPalette.CardDeckChestTop,
            edgeColor = MonopolyPalette.CardDeckChestEdge,
            accentColor = MonopolyPalette.BrassHighlight,
            isChest = true,
        )
        drawAngledCardDeck(
            center = Offset(centerRect.right - cw * 0.21f, centerRect.bottom - ch * 0.22f),
            deckSize = Size(deckW, deckH),
            angleDeg = -28f,
            topColor = MonopolyPalette.CardDeckChanceTop,
            edgeColor = MonopolyPalette.CardDeckChanceEdge,
            accentColor = MonopolyPalette.BrassHighlight,
            isChest = false,
        )

        // 6. Iconic Diagonal Lacquer Crest Medallion Ring behind center title
        val ringR = minOf(cw, ch) * 0.28f
        drawCircle(
            color = MonopolyPalette.BoardFiligreeGold.copy(alpha = 0.22f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4f),
        )
        drawCircle(
            color = MonopolyPalette.BoardFiligreeGold.copy(alpha = 0.12f),
            radius = ringR * 1.12f,
            center = Offset(cx, cy),
            style = Stroke(width = 0.9f),
        )
    }

    private fun DrawScope.drawAngledCardDeck(
        center: Offset,
        deckSize: Size,
        angleDeg: Float,
        topColor: Color,
        edgeColor: Color,
        accentColor: Color,
        isChest: Boolean,
    ) {
        val left = center.x - deckSize.width / 2f
        val top = center.y - deckSize.height / 2f
        val cr = CornerRadius(5f, 5f)
        rotate(degrees = angleDeg, pivot = center) {
            // Soft cast shadow on felt
            drawRoundRect(
                color = MonopolyPalette.TokenShadowInk.copy(alpha = 0.45f),
                topLeft = Offset(left + 4f, top + 5f),
                size = deckSize,
                cornerRadius = cr,
            )
            // Stacked card edges (3 layers)
            for (layer in 3 downTo 1) {
                drawRoundRect(
                    color = if (layer % 2 == 0) MonopolyPalette.BoardTileParchmentEdge else edgeColor,
                    topLeft = Offset(left + layer * 1.2f, top + layer * 1.4f),
                    size = deckSize,
                    cornerRadius = cr,
                )
            }
            // Top card face
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(topColor, edgeColor),
                    start = Offset(left, top),
                    end = Offset(left + deckSize.width, top + deckSize.height),
                ),
                topLeft = Offset(left, top),
                size = deckSize,
                cornerRadius = cr,
            )
            // Inner gold filigree border
            drawRoundRect(
                color = accentColor.copy(alpha = 0.85f),
                topLeft = Offset(left + 3f, top + 3f),
                size = Size(deckSize.width - 6f, deckSize.height - 6f),
                cornerRadius = CornerRadius(3.5f, 3.5f),
                style = Stroke(width = 1.2f),
            )
            // Emblem glyph on deck back
            val iconRect = Rect(
                left = center.x - deckSize.height * 0.34f,
                top = center.y - deckSize.height * 0.34f,
                right = center.x + deckSize.height * 0.34f,
                bottom = center.y + deckSize.height * 0.34f,
            )
            if (isChest) {
                drawTreasureChestVector(iconRect, accentColor, edgeColor)
            } else {
                drawQuestionMarkVector(iconRect, accentColor)
            }
        }
    }

    fun DrawScope.drawBeveledColorBand(bandRect: Rect, baseColor: Color, side: Int) {
        val isHorizontal = side == 0 || side == 2
        val brush = if (isHorizontal) {
            Brush.verticalGradient(
                colors = listOf(
                    baseColor.copy(alpha = 0.88f),
                    baseColor,
                    MonopolyPalette.TokenShadowInk.copy(alpha = 0.25f).compositeOver(baseColor),
                ),
                startY = bandRect.top,
                endY = bandRect.bottom,
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(
                    baseColor.copy(alpha = 0.88f),
                    baseColor,
                    MonopolyPalette.TokenShadowInk.copy(alpha = 0.25f).compositeOver(baseColor),
                ),
                startX = bandRect.left,
                endX = bandRect.right,
            )
        }
        drawRect(brush = brush, topLeft = bandRect.topLeft, size = bandRect.size)

        // Subtle sunlit enamel sheen line on inner edge
        val sheenColor = MonopolyPalette.TokenSpecularWhite.copy(alpha = 0.28f)
        when (side) {
            0 -> drawLine(sheenColor, Offset(bandRect.left, bandRect.top + 1f), Offset(bandRect.right, bandRect.top + 1f), strokeWidth = 1.1f)
            2 -> drawLine(sheenColor, Offset(bandRect.left, bandRect.bottom - 1f), Offset(bandRect.right, bandRect.bottom - 1f), strokeWidth = 1.1f)
            1 -> drawLine(sheenColor, Offset(bandRect.right - 1f, bandRect.top), Offset(bandRect.right - 1f, bandRect.bottom), strokeWidth = 1.1f)
            3 -> drawLine(sheenColor, Offset(bandRect.left + 1f, bandRect.top), Offset(bandRect.left + 1f, bandRect.bottom), strokeWidth = 1.1f)
        }

        // Crisp dark ink rule separating color band from parchment body
        val ink = MonopolyPalette.BoardGridInk.copy(alpha = 0.72f)
        when (side) {
            0 -> drawLine(ink, Offset(bandRect.left, bandRect.bottom), Offset(bandRect.right, bandRect.bottom), strokeWidth = 1f)
            2 -> drawLine(ink, Offset(bandRect.left, bandRect.top), Offset(bandRect.right, bandRect.top), strokeWidth = 1f)
            1 -> drawLine(ink, Offset(bandRect.left, bandRect.top), Offset(bandRect.left, bandRect.bottom), strokeWidth = 1f)
            3 -> drawLine(ink, Offset(bandRect.right, bandRect.top), Offset(bandRect.right, bandRect.bottom), strokeWidth = 1f)
        }
    }

    fun DrawScope.drawMiniatureHousesOrHotel(
        bandRect: Rect,
        buildingLevel: Int,
        side: Int,
    ) {
        if (buildingLevel <= 0) return
        val isHorizontal = side == 0 || side == 2
        if (buildingLevel in 1..4) {
            val slotSpan = if (isHorizontal) bandRect.width / buildingLevel.coerceAtLeast(4) else bandRect.height / buildingLevel.coerceAtLeast(4)
            val houseDim = (minOf(bandRect.width, bandRect.height) * 0.76f).coerceIn(4.5f, slotSpan * 0.92f)
            for (i in 0 until buildingLevel) {
                val cx = if (isHorizontal) {
                    bandRect.left + (i + 0.5f) * (bandRect.width / buildingLevel)
                } else {
                    bandRect.center.x
                }
                val cy = if (isHorizontal) {
                    bandRect.center.y
                } else {
                    bandRect.top + (i + 0.5f) * (bandRect.height / buildingLevel)
                }
                drawPitchedBuilding(
                    center = Offset(cx, cy),
                    w = houseDim,
                    h = houseDim * 0.92f,
                    roofColor = MonopolyPalette.HouseRoofHighlight,
                    wallColor = MonopolyPalette.HouseEmerald,
                    trimColor = WarmIvoryText.copy(alpha = 0.85f),
                    isHotel = false,
                )
            }
        } else if (buildingLevel == 5) {
            val dim = (minOf(bandRect.width, bandRect.height) * 0.86f).coerceAtLeast(7f)
            drawPitchedBuilding(
                center = bandRect.center,
                w = if (isHorizontal) dim * 1.6f else dim * 1.15f,
                h = if (isHorizontal) dim * 0.96f else dim * 1.35f,
                roofColor = MonopolyPalette.HotelRoofHighlight,
                wallColor = MonopolyPalette.HotelCrimson,
                trimColor = BurnishedGoldBright,
                isHotel = true,
            )
        }
    }

    private fun DrawScope.drawPitchedBuilding(
        center: Offset,
        w: Float,
        h: Float,
        roofColor: Color,
        wallColor: Color,
        trimColor: Color,
        isHotel: Boolean,
    ) {
        val left = center.x - w / 2f
        val top = center.y - h / 2f
        val roofBottom = top + h * 0.44f

        // Ground shadow
        drawRoundRect(
            color = MonopolyPalette.TokenShadowInk.copy(alpha = 0.48f),
            topLeft = Offset(left + 1.1f, top + 1.6f),
            size = Size(w, h),
            cornerRadius = CornerRadius(1.5f, 1.5f),
        )
        // Wall base
        drawRect(
            color = wallColor,
            topLeft = Offset(left + w * 0.08f, roofBottom - 0.5f),
            size = Size(w * 0.84f, h * 0.56f),
        )
        // Gabled pitched roof
        val roofPath = Path().apply {
            moveTo(center.x, top)
            lineTo(left + w, roofBottom)
            lineTo(left, roofBottom)
            close()
        }
        drawPath(roofPath, color = roofColor)
        drawPath(roofPath, color = trimColor, style = Stroke(width = 0.85f, join = StrokeJoin.Round))

        // Tiny gold hotel windows
        if (isHotel) {
            val winW = (w * 0.16f).coerceAtLeast(1.4f)
            val winH = (h * 0.2f).coerceAtLeast(1.4f)
            drawRect(
                color = BurnishedGoldBright,
                topLeft = Offset(center.x - winW * 1.4f, roofBottom + h * 0.14f),
                size = Size(winW, winH),
            )
            drawRect(
                color = BurnishedGoldBright,
                topLeft = Offset(center.x + winW * 0.4f, roofBottom + h * 0.14f),
                size = Size(winW, winH),
            )
        }
    }

    /**
     * Draws bespoke vector emblems for special & corner spaces (replacing raw emojis).
     */
    fun DrawScope.drawSpecialSpaceArt(
        spec: MonopolySpaceSpec,
        tileRect: Rect,
        side: Int,
    ) {
        when (spec.type) {
            MonopolySpaceType.GO -> drawGoCornerArt(tileRect)
            MonopolySpaceType.JAIL -> drawJailCornerArt(tileRect)
            MonopolySpaceType.FREE_PARKING -> drawFreeParkingCornerArt(tileRect)
            MonopolySpaceType.GO_TO_JAIL -> drawGoToJailCornerArt(tileRect)
            MonopolySpaceType.RAILROAD -> {
                val box = iconSubRect(tileRect, side, scale = 0.52f)
                drawLocomotiveVector(box)
            }
            MonopolySpaceType.UTILITY -> {
                val box = iconSubRect(tileRect, side, scale = 0.48f)
                if (spec.index == 12) drawElectricBulbVector(box) else drawWaterFaucetVector(box)
            }
            MonopolySpaceType.CHANCE -> {
                val box = iconSubRect(tileRect, side, scale = 0.54f)
                drawQuestionMarkVector(box, MonopolyPalette.ChanceAmber)
            }
            MonopolySpaceType.COMMUNITY_CHEST -> {
                val box = iconSubRect(tileRect, side, scale = 0.50f)
                drawTreasureChestVector(box, MonopolyPalette.BrassMid, MonopolyPalette.CommunityChestTeal)
            }
            MonopolySpaceType.INCOME_TAX -> {
                val box = iconSubRect(tileRect, side, scale = 0.46f)
                drawTaxCoinsVector(box)
            }
            MonopolySpaceType.LUXURY_TAX -> {
                val box = iconSubRect(tileRect, side, scale = 0.48f)
                drawLuxuryDiamondVector(box)
            }
            MonopolySpaceType.PROPERTY -> Unit
        }
    }

    private fun iconSubRect(tileRect: Rect, side: Int, scale: Float): Rect {
        val dim = minOf(tileRect.width, tileRect.height) * scale
        // Offset icon cleanly toward the inner/upper side so bottom/side text never collides
        val cx = when (side) {
            1 -> tileRect.right - dim * 0.65f
            3 -> tileRect.left + dim * 0.65f
            else -> tileRect.center.x
        }
        val cy = when (side) {
            0 -> tileRect.top + tileRect.height * 0.30f
            2 -> tileRect.bottom - tileRect.height * 0.30f
            else -> tileRect.center.y
        }
        return Rect(cx - dim / 2f, cy - dim / 2f, cx + dim / 2f, cy + dim / 2f)
    }

    private fun DrawScope.drawGoCornerArt(r: Rect) {
        // Subtle green-gold inner corner accent
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(MonopolyPalette.GoEmerald.copy(alpha = 0.16f), Color.Transparent),
                center = r.center,
                radius = r.minDimension * 0.65f,
            ),
            topLeft = r.topLeft,
            size = r.size,
        )
        // Iconic bold crimson & gold leftward arrow at bottom of GO corner
        val y = r.bottom - r.height * 0.19f
        val leftX = r.left + r.width * 0.14f
        val rightX = r.right - r.width * 0.14f
        val head = r.height * 0.10f
        val arrowPath = Path().apply {
            moveTo(leftX, y)
            lineTo(leftX + head * 1.25f, y - head)
            lineTo(leftX + head * 1.25f, y - head * 0.42f)
            lineTo(rightX, y - head * 0.42f)
            lineTo(rightX, y + head * 0.42f)
            lineTo(leftX + head * 1.25f, y + head * 0.42f)
            lineTo(leftX + head * 1.25f, y + head)
            close()
        }
        drawPath(arrowPath, color = MonopolyPalette.TaxCrimson)
        drawPath(arrowPath, color = MonopolyPalette.BrassMid, style = Stroke(width = 0.9f))
    }

    private fun DrawScope.drawJailCornerArt(r: Rect) {
        // Authentic Monopoly Jail: Inner orange/copper square in top-right of corner, "Just Visiting" L-corridor along bottom & left
        val cellW = r.width * 0.64f
        val cellH = r.height * 0.64f
        val cellRect = Rect(
            left = r.right - cellW,
            top = r.top,
            right = r.right,
            bottom = r.top + cellH,
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(MonopolyPalette.JailCellCopperLight, MonopolyPalette.JailCellCopper),
                start = cellRect.topLeft,
                end = cellRect.bottomRight,
            ),
            topLeft = cellRect.topLeft,
            size = cellRect.size,
        )
        drawRect(
            color = MonopolyPalette.BoardGridInk,
            topLeft = cellRect.topLeft,
            size = cellRect.size,
            style = Stroke(width = 1.2f),
        )
        // Inner diamond prison bars
        val pad = cellRect.minDimension * 0.18f
        val inner = Rect(cellRect.left + pad, cellRect.top + pad, cellRect.right - pad, cellRect.bottom - pad)
        rotate(degrees = 45f, pivot = cellRect.center) {
            drawRect(
                color = MonopolyPalette.BoardTileParchmentLight.copy(alpha = 0.92f),
                topLeft = inner.topLeft,
                size = inner.size,
            )
            drawRect(
                color = MonopolyPalette.JailIron,
                topLeft = inner.topLeft,
                size = inner.size,
                style = Stroke(width = 1.3f),
            )
            for (i in 1..3) {
                val bx = inner.left + inner.width * (i / 4f)
                drawLine(
                    color = MonopolyPalette.JailIron,
                    start = Offset(bx, inner.top),
                    end = Offset(bx, inner.bottom),
                    strokeWidth = 1.4f,
                )
            }
        }
    }

    private fun DrawScope.drawFreeParkingCornerArt(r: Rect) {
        // Subtle warm golden aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(MonopolyPalette.FreeParkingGold.copy(alpha = 0.22f), Color.Transparent),
                center = r.center,
                radius = r.minDimension * 0.55f,
            ),
            radius = r.minDimension * 0.55f,
            center = r.center,
        )
        // Vintage roadster car silhouette
        val w = r.width * 0.56f
        val h = r.height * 0.28f
        val left = r.center.x - w / 2f
        val top = r.top + r.height * 0.16f
        val body = Path().apply {
            moveTo(left + w * 0.08f, top + h * 0.85f)
            lineTo(left + w * 0.08f, top + h * 0.45f)
            lineTo(left + w * 0.28f, top + h * 0.45f)
            lineTo(left + w * 0.38f, top + h * 0.12f)
            lineTo(left + w * 0.72f, top + h * 0.12f)
            lineTo(left + w * 0.84f, top + h * 0.45f)
            lineTo(left + w * 0.94f, top + h * 0.50f)
            lineTo(left + w * 0.94f, top + h * 0.85f)
            close()
        }
        drawPath(body, color = MonopolyPalette.TaxCrimson)
        drawPath(body, color = MonopolyPalette.BrassMid, style = Stroke(width = 0.9f))
        val wheelR = (h * 0.24f).coerceAtLeast(2.2f)
        drawCircle(MonopolyPalette.BoardGridInk, wheelR, Offset(left + w * 0.26f, top + h * 0.86f))
        drawCircle(MonopolyPalette.BrassHighlight, wheelR * 0.45f, Offset(left + w * 0.26f, top + h * 0.86f))
        drawCircle(MonopolyPalette.BoardGridInk, wheelR, Offset(left + w * 0.75f, top + h * 0.86f))
        drawCircle(MonopolyPalette.BrassHighlight, wheelR * 0.45f, Offset(left + w * 0.75f, top + h * 0.86f))
    }

    private fun DrawScope.drawGoToJailCornerArt(r: Rect) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(MonopolyPalette.TaxCrimson.copy(alpha = 0.16f), Color.Transparent),
                center = r.center,
                radius = r.minDimension * 0.6f,
            ),
            topLeft = r.topLeft,
            size = r.size,
        )
        // Brass constable shield badge at top center
        val bw = r.width * 0.34f
        val bh = r.height * 0.34f
        val cx = r.center.x
        val top = r.top + r.height * 0.13f
        val shield = Path().apply {
            moveTo(cx, top)
            lineTo(cx + bw / 2f, top + bh * 0.25f)
            lineTo(cx + bw * 0.42f, top + bh * 0.75f)
            lineTo(cx, top + bh)
            lineTo(cx - bw * 0.42f, top + bh * 0.75f)
            lineTo(cx - bw / 2f, top + bh * 0.25f)
            close()
        }
        drawPath(
            shield,
            brush = Brush.linearGradient(
                listOf(MonopolyPalette.BrassHighlight, MonopolyPalette.BrassMid, MonopolyPalette.BrassDark),
                start = Offset(cx - bw / 2f, top),
                end = Offset(cx + bw / 2f, top + bh),
            ),
        )
        drawPath(shield, color = MonopolyPalette.BoardGridInk, style = Stroke(width = 1f))
        drawCircle(
            color = MonopolyPalette.TaxCrimson,
            radius = bw * 0.16f,
            center = Offset(cx, top + bh * 0.48f),
        )
    }

    private fun DrawScope.drawLocomotiveVector(r: Rect) {
        val w = r.width
        val h = r.height
        val ink = MonopolyPalette.RailroadSlate
        // Boiler + cab
        drawRoundRect(
            color = ink,
            topLeft = Offset(r.left + w * 0.18f, r.top + h * 0.32f),
            size = Size(w * 0.62f, h * 0.38f),
            cornerRadius = CornerRadius(2f, 2f),
        )
        drawRect(
            color = ink,
            topLeft = Offset(r.left + w * 0.56f, r.top + h * 0.18f),
            size = Size(w * 0.28f, h * 0.52f),
        )
        // Smokestack
        drawRect(
            color = ink,
            topLeft = Offset(r.left + w * 0.24f, r.top + h * 0.14f),
            size = Size(w * 0.14f, h * 0.20f),
        )
        // Brass headlight trim
        drawCircle(
            color = MonopolyPalette.BrassHighlight,
            radius = (h * 0.08f).coerceAtLeast(1.2f),
            center = Offset(r.left + w * 0.18f, r.top + h * 0.46f),
        )
        // Cowcatcher
        val catcher = Path().apply {
            moveTo(r.left + w * 0.18f, r.top + h * 0.56f)
            lineTo(r.left + w * 0.05f, r.top + h * 0.78f)
            lineTo(r.left + w * 0.20f, r.top + h * 0.78f)
            close()
        }
        drawPath(catcher, color = ink)
        // 3 wheels
        val wr = (h * 0.14f).coerceAtLeast(1.8f)
        for (fx in listOf(0.28f, 0.52f, 0.74f)) {
            drawCircle(ink, wr, Offset(r.left + w * fx, r.top + h * 0.78f))
            drawCircle(MonopolyPalette.BrassMid, wr * 0.45f, Offset(r.left + w * fx, r.top + h * 0.78f))
        }
    }

    private fun DrawScope.drawElectricBulbVector(r: Rect) {
        val cx = r.center.x
        val cy = r.top + r.height * 0.42f
        val bulbR = r.minDimension * 0.30f
        // Warm glow halo
        drawCircle(
            color = MonopolyPalette.ElectricBulbGold.copy(alpha = 0.28f),
            radius = bulbR * 1.45f,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = MonopolyPalette.ElectricBulbGold,
            radius = bulbR,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = MonopolyPalette.BoardGridInk,
            radius = bulbR,
            center = Offset(cx, cy),
            style = Stroke(width = 1f),
        )
        // Brass base screw
        drawRect(
            color = MonopolyPalette.UtilityBrass,
            topLeft = Offset(cx - bulbR * 0.48f, cy + bulbR * 0.85f),
            size = Size(bulbR * 0.96f, bulbR * 0.55f),
        )
    }

    private fun DrawScope.drawWaterFaucetVector(r: Rect) {
        val cx = r.center.x
        // Water droplet
        val drop = Path().apply {
            moveTo(cx, r.top + r.height * 0.12f)
            quadraticTo(r.right - r.width * 0.14f, r.top + r.height * 0.62f, cx, r.bottom - r.height * 0.10f)
            quadraticTo(r.left + r.width * 0.14f, r.top + r.height * 0.62f, cx, r.top + r.height * 0.12f)
            close()
        }
        drawPath(drop, color = MonopolyPalette.WaterDropletTeal)
        drawPath(drop, color = MonopolyPalette.BoardGridInk.copy(alpha = 0.7f), style = Stroke(width = 0.9f))
        drawCircle(
            color = MonopolyPalette.TokenSpecularWhite.copy(alpha = 0.65f),
            radius = (r.minDimension * 0.08f).coerceAtLeast(1.2f),
            center = Offset(cx - r.width * 0.10f, r.center.y + r.height * 0.05f),
        )
    }

    private fun DrawScope.drawQuestionMarkVector(r: Rect, tint: Color) {
        val strokeW = (r.minDimension * 0.18f).coerceAtLeast(1.8f)
        val path = Path().apply {
            moveTo(r.left + r.width * 0.28f, r.top + r.height * 0.30f)
            cubicTo(
                r.left + r.width * 0.28f, r.top + r.height * 0.06f,
                r.right - r.width * 0.22f, r.top + r.height * 0.06f,
                r.right - r.width * 0.22f, r.top + r.height * 0.30f,
            )
            cubicTo(
                r.right - r.width * 0.22f, r.top + r.height * 0.48f,
                r.center.x, r.top + r.height * 0.48f,
                r.center.x, r.top + r.height * 0.64f,
            )
        }
        drawPath(path, color = tint, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        drawCircle(
            color = tint,
            radius = (strokeW * 0.62f).coerceAtLeast(1.4f),
            center = Offset(r.center.x, r.bottom - r.height * 0.14f),
        )
    }

    private fun DrawScope.drawTreasureChestVector(r: Rect, gold: Color, bodyColor: Color) {
        val left = r.left + r.width * 0.10f
        val w = r.width * 0.80f
        val top = r.top + r.height * 0.20f
        val h = r.height * 0.64f
        // Chest body
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(3f, 3f),
        )
        // Lid split line & brass trim straps
        drawLine(gold, Offset(left, top + h * 0.42f), Offset(left + w, top + h * 0.42f), strokeWidth = 1.5f)
        drawLine(gold, Offset(left + w * 0.24f, top), Offset(left + w * 0.24f, top + h), strokeWidth = 1.2f)
        drawLine(gold, Offset(left + w * 0.76f, top), Offset(left + w * 0.76f, top + h), strokeWidth = 1.2f)
        drawRoundRect(
            color = gold,
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(3f, 3f),
            style = Stroke(width = 1.2f),
        )
        // Center clasp lock
        drawRect(
            color = MonopolyPalette.BrassHighlight,
            topLeft = Offset(r.center.x - w * 0.10f, top + h * 0.30f),
            size = Size(w * 0.20f, h * 0.26f),
        )
    }

    private fun DrawScope.drawTaxCoinsVector(r: Rect) {
        val coinR = r.minDimension * 0.28f
        drawCircle(MonopolyPalette.BrassDark, coinR, Offset(r.center.x + coinR * 0.35f, r.center.y + coinR * 0.22f))
        drawCircle(MonopolyPalette.BrassMid, coinR, Offset(r.center.x - coinR * 0.22f, r.center.y - coinR * 0.14f))
        drawCircle(MonopolyPalette.BrassHighlight, coinR * 0.72f, Offset(r.center.x - coinR * 0.22f, r.center.y - coinR * 0.14f), style = Stroke(width = 1f))
    }

    private fun DrawScope.drawLuxuryDiamondVector(r: Rect) {
        val cx = r.center.x
        val topY = r.top + r.height * 0.16f
        val midY = r.top + r.height * 0.42f
        val botY = r.bottom - r.height * 0.12f
        val outer = Path().apply {
            moveTo(r.left + r.width * 0.24f, topY)
            lineTo(r.right - r.width * 0.24f, topY)
            lineTo(r.right - r.width * 0.08f, midY)
            lineTo(cx, botY)
            lineTo(r.left + r.width * 0.08f, midY)
            close()
        }
        drawPath(
            outer,
            brush = Brush.linearGradient(
                colors = listOf(MonopolyPalette.DiamondFacetLight, MonopolyPalette.DiamondFacetDeep),
                start = Offset(cx, topY),
                end = Offset(cx, botY),
            ),
        )
        drawPath(outer, color = MonopolyPalette.BoardGridInk.copy(alpha = 0.75f), style = Stroke(width = 1f))
        drawLine(MonopolyPalette.TokenSpecularWhite.copy(alpha = 0.7f), Offset(r.left + r.width * 0.08f, midY), Offset(r.right - r.width * 0.08f, midY), strokeWidth = 0.9f)
    }

    fun DrawScope.drawMortgagedWatermark(r: Rect) {
        // Vintage subtle crimson diagonal cross-hatch + centered wax ring
        drawLine(
            color = MonopolyPalette.MortgagedStampRed.copy(alpha = 0.38f),
            start = Offset(r.left + 3f, r.bottom - 3f),
            end = Offset(r.right - 3f, r.top + 3f),
            strokeWidth = 1.6f,
        )
        val sealR = (r.minDimension * 0.22f).coerceIn(4f, 9f)
        drawCircle(
            color = MonopolyPalette.MortgagedStampRed.copy(alpha = 0.26f),
            radius = sealR,
            center = r.center,
        )
        drawCircle(
            color = MonopolyPalette.MortgagedStampRed.copy(alpha = 0.75f),
            radius = sealR,
            center = r.center,
            style = Stroke(width = 1.1f),
        )
    }

    private fun Color.compositeOver(background: Color): Color {
        val a = this.alpha
        val inv = 1f - a
        return Color(
            red = this.red * a + background.red * inv,
            green = this.green * a + background.green * inv,
            blue = this.blue * a + background.blue * inv,
            alpha = 1f,
        )
    }
}
