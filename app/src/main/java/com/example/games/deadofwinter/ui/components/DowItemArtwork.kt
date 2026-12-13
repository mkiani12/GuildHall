package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import kotlin.random.Random

/**
 * Original painted-style card art for every Dead of Winter item.
 *
 * These are hand-drawn vectors (no third-party art): each item kind gets its own
 * winter scene and a readable object silhouette, so a hand of cards can be told
 * apart at a glance instead of reading labels. The grain is seeded from the item
 * id, so a given card always looks identical across draws.
 */
@Composable
fun DowItemArtwork(item: DowItemDef, modifier: Modifier = Modifier) {
    val scene = sceneFor(item.kind)
    val seed = item.id.hashCode()
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(scene.skyTop, scene.skyBottom),
                startY = 0f,
                endY = size.height,
            ),
        )
        // Low winter sun behind the subject.
        drawCircle(
            color = scene.glow.copy(alpha = 0.35f),
            radius = size.minDimension * 0.42f,
            center = Offset(size.width * 0.78f, size.height * 0.22f),
        )
        // Snow drift along the bottom third.
        val drift = Path().apply {
            moveTo(0f, size.height * 0.78f)
            cubicTo(
                size.width * 0.25f, size.height * 0.66f,
                size.width * 0.55f, size.height * 0.92f,
                size.width, size.height * 0.72f,
            )
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(drift, DeadOfWinterPalette.ItemSnowDrift.copy(alpha = 0.92f))
        drawPath(drift, scene.ink.copy(alpha = 0.18f), style = Stroke(width = 1.2f))

        when (item.kind) {
            DowItemKind.FOOD -> drawCan(scene)
            DowItemKind.FUEL -> drawJerrycan(scene)
            DowItemKind.MEDICINE -> drawBottle(scene)
            DowItemKind.WEAPON -> drawRifle(scene)
            DowItemKind.TOOL -> drawWrench(scene)
            DowItemKind.BULLET -> drawCasings(scene)
            DowItemKind.SURVIVOR -> drawFigures(scene)
            DowItemKind.EXPERIMENT -> drawVial(scene)
            DowItemKind.JUNK -> drawScrap(scene)
        }

        // Deterministic grain and snow flecks.
        val random = Random(seed)
        repeat(26) {
            val x = random.nextFloat() * size.width
            val y = random.nextFloat() * size.height
            val r = 0.6f + random.nextFloat() * 1.4f
            drawCircle(
                color = if (it % 3 == 0) {
                    Color.White.copy(alpha = 0.35f)
                } else {
                    scene.ink.copy(alpha = 0.08f)
                },
                radius = r,
                center = Offset(x, y),
            )
        }
        // Frozen vignette keeps the illustration seated inside the card.
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, scene.ink.copy(alpha = 0.28f)),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.maxDimension * 0.72f,
            ),
        )
    }
}

private data class ItemScene(
    val skyTop: Color,
    val skyBottom: Color,
    val ink: Color,
    val body: Color,
    val highlight: Color,
    val glow: Color,
)

private fun sceneFor(kind: DowItemKind): ItemScene = when (kind) {
    DowItemKind.FOOD -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemFoodSkyTop,
        skyBottom = DeadOfWinterPalette.ItemFoodSkyBottom,
        ink = DeadOfWinterPalette.WeatheredInk,
        body = DeadOfWinterPalette.ItemFoodBody,
        highlight = DeadOfWinterPalette.ItemFoodHighlight,
        glow = DeadOfWinterPalette.SymbolFood,
    )
    DowItemKind.FUEL -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemFuelSkyTop,
        skyBottom = DeadOfWinterPalette.ItemFuelSkyBottom,
        ink = DeadOfWinterPalette.WeatheredInk,
        body = DeadOfWinterPalette.ItemFuelBody,
        highlight = DeadOfWinterPalette.ItemFuelHighlight,
        glow = DeadOfWinterPalette.StarvationRust,
    )
    DowItemKind.MEDICINE -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemMedicineSkyTop,
        skyBottom = DeadOfWinterPalette.ItemMedicineSkyBottom,
        ink = DeadOfWinterPalette.WeatheredInk,
        body = DeadOfWinterPalette.ItemMedicineBody,
        highlight = DeadOfWinterPalette.ItemMedicineHighlight,
        glow = DeadOfWinterPalette.GlacierIce,
    )
    DowItemKind.WEAPON -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemWeaponSkyTop,
        skyBottom = DeadOfWinterPalette.ItemWeaponSkyBottom,
        ink = DeadOfWinterPalette.ItemWeaponInk,
        body = DeadOfWinterPalette.ItemWeaponBody,
        highlight = DeadOfWinterPalette.ItemWeaponHighlight,
        glow = DeadOfWinterPalette.BiohazardCrimson,
    )
    DowItemKind.TOOL -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemToolSkyTop,
        skyBottom = DeadOfWinterPalette.ItemToolSkyBottom,
        ink = DeadOfWinterPalette.WeatheredInk,
        body = DeadOfWinterPalette.ItemToolBody,
        highlight = DeadOfWinterPalette.ItemToolHighlight,
        glow = DeadOfWinterPalette.MoraleSafeJade,
    )
    DowItemKind.BULLET -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemBulletSkyTop,
        skyBottom = DeadOfWinterPalette.ItemBulletSkyBottom,
        ink = DeadOfWinterPalette.WeatheredInk,
        body = DeadOfWinterPalette.ItemBulletBody,
        highlight = DeadOfWinterPalette.ItemBulletHighlight,
        glow = DeadOfWinterPalette.ItemBulletGlow,
    )
    DowItemKind.SURVIVOR -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemSurvivorSkyTop,
        skyBottom = DeadOfWinterPalette.ItemSurvivorSkyBottom,
        ink = DeadOfWinterPalette.WeatheredInk,
        body = DeadOfWinterPalette.ItemSurvivorBody,
        highlight = DeadOfWinterPalette.ItemSurvivorHighlight,
        glow = DeadOfWinterPalette.GlacierIce,
    )
    DowItemKind.EXPERIMENT -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemExperimentSkyTop,
        skyBottom = DeadOfWinterPalette.ItemExperimentSkyBottom,
        ink = DeadOfWinterPalette.WeatheredInk,
        body = DeadOfWinterPalette.ItemExperimentBody,
        highlight = DeadOfWinterPalette.ItemExperimentHighlight,
        glow = DeadOfWinterPalette.DespairViolet,
    )
    DowItemKind.JUNK -> ItemScene(
        skyTop = DeadOfWinterPalette.ItemJunkSkyTop,
        skyBottom = DeadOfWinterPalette.ItemJunkSkyBottom,
        ink = DeadOfWinterPalette.WeatheredInk,
        body = DeadOfWinterPalette.ItemJunkBody,
        highlight = DeadOfWinterPalette.ItemJunkHighlight,
        glow = DeadOfWinterPalette.SymbolJunk,
    )
}

private fun DrawScope.drawCan(scene: ItemScene) {
    val w = size.width * 0.34f
    val h = size.height * 0.46f
    val left = size.width * 0.14f
    val top = size.height * 0.30f
    drawRoundRect(
        color = scene.body,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawOval(
        color = scene.highlight,
        topLeft = Offset(left, top),
        size = Size(w, h * 0.22f),
    )
    drawRect(
        color = scene.ink.copy(alpha = 0.55f),
        topLeft = Offset(left, top + h * 0.36f),
        size = Size(w, h * 0.22f),
    )
    drawRoundRect(
        color = scene.highlight.copy(alpha = 0.85f),
        topLeft = Offset(left + w * 0.16f, top + h * 0.44f),
        size = Size(w * 0.68f, h * 0.07f),
        cornerRadius = CornerRadius(2f, 2f),
    )
    drawLine(
        color = scene.ink.copy(alpha = 0.35f),
        start = Offset(left + w * 0.18f, top + h * 0.64f),
        end = Offset(left + w * 0.82f, top + h * 0.64f),
        strokeWidth = 1.6f,
    )
}

private fun DrawScope.drawJerrycan(scene: ItemScene) {
    val w = size.width * 0.36f
    val h = size.height * 0.48f
    val left = size.width * 0.13f
    val top = size.height * 0.28f
    drawRoundRect(
        color = scene.body,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(7f, 7f),
    )
    drawRoundRect(
        color = scene.highlight.copy(alpha = 0.7f),
        topLeft = Offset(left + w * 0.12f, top + h * 0.14f),
        size = Size(w * 0.76f, h * 0.10f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    // Handle + spout.
    drawRoundRect(
        color = scene.ink.copy(alpha = 0.75f),
        topLeft = Offset(left + w * 0.24f, top - h * 0.10f),
        size = Size(w * 0.42f, h * 0.14f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 3f),
    )
    drawLine(
        color = scene.ink.copy(alpha = 0.8f),
        start = Offset(left + w * 0.86f, top + h * 0.06f),
        end = Offset(left + w * 1.06f, top - h * 0.06f),
        strokeWidth = 4f,
    )
    // Embossed X on the flank.
    drawLine(
        color = scene.ink.copy(alpha = 0.45f),
        start = Offset(left + w * 0.20f, top + h * 0.42f),
        end = Offset(left + w * 0.80f, top + h * 0.78f),
        strokeWidth = 3f,
    )
    drawLine(
        color = scene.ink.copy(alpha = 0.45f),
        start = Offset(left + w * 0.80f, top + h * 0.42f),
        end = Offset(left + w * 0.20f, top + h * 0.78f),
        strokeWidth = 3f,
    )
}

private fun DrawScope.drawBottle(scene: ItemScene) {
    val w = size.width * 0.24f
    val h = size.height * 0.34f
    val left = size.width * 0.18f
    val top = size.height * 0.40f
    drawRoundRect(
        color = scene.body,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(5f, 5f),
    )
    drawRoundRect(
        color = scene.ink.copy(alpha = 0.65f),
        topLeft = Offset(left + w * 0.28f, top - h * 0.22f),
        size = Size(w * 0.44f, h * 0.24f),
        cornerRadius = CornerRadius(2f, 2f),
    )
    // Cross.
    val cx = left + w * 0.5f
    val cy = top + h * 0.55f
    drawRect(
        color = DeadOfWinterPalette.BiohazardCrimson,
        topLeft = Offset(cx - w * 0.10f, cy - h * 0.20f),
        size = Size(w * 0.20f, h * 0.40f),
    )
    drawRect(
        color = DeadOfWinterPalette.BiohazardCrimson,
        topLeft = Offset(cx - w * 0.24f, cy - h * 0.07f),
        size = Size(w * 0.48f, h * 0.14f),
    )
}

private fun DrawScope.drawRifle(scene: ItemScene) {
    val baseY = size.height * 0.60f
    val left = size.width * 0.10f
    val right = size.width * 0.82f
    // Stock.
    drawPath(
        path = Path().apply {
            moveTo(left, baseY)
            lineTo(left + size.width * 0.16f, baseY - size.height * 0.12f)
            lineTo(left + size.width * 0.24f, baseY - size.height * 0.04f)
            lineTo(left + size.width * 0.14f, baseY + size.height * 0.08f)
            close()
        },
        color = scene.body,
    )
    drawRect(
        color = scene.body,
        topLeft = Offset(left + size.width * 0.22f, baseY - size.height * 0.06f),
        size = Size(right - left - size.width * 0.22f, size.height * 0.07f),
    )
    drawRect(
        color = scene.highlight,
        topLeft = Offset(left + size.width * 0.22f, baseY - size.height * 0.06f),
        size = Size(right - left - size.width * 0.22f, size.height * 0.02f),
    )
    // Magazine + sight.
    drawRoundRect(
        color = scene.ink.copy(alpha = 0.8f),
        topLeft = Offset(left + size.width * 0.42f, baseY),
        size = Size(size.width * 0.08f, size.height * 0.14f),
        cornerRadius = CornerRadius(2f, 2f),
    )
    drawRect(
        color = scene.ink.copy(alpha = 0.85f),
        topLeft = Offset(left + size.width * 0.36f, baseY - size.height * 0.11f),
        size = Size(size.width * 0.12f, size.height * 0.04f),
    )
}

private fun DrawScope.drawWrench(scene: ItemScene) {
    rotate(degrees = -32f, pivot = Offset(size.width * 0.32f, size.height * 0.58f)) {
        drawRoundRect(
            color = scene.body,
            topLeft = Offset(size.width * 0.24f, size.height * 0.52f),
            size = Size(size.width * 0.30f, size.height * 0.09f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawCircle(
            color = scene.body,
            radius = size.height * 0.10f,
            center = Offset(size.width * 0.24f, size.height * 0.565f),
            style = Stroke(width = size.height * 0.055f),
        )
        drawCircle(
            color = scene.body,
            radius = size.height * 0.075f,
            center = Offset(size.width * 0.56f, size.height * 0.565f),
            style = Stroke(width = size.height * 0.05f),
        )
    }
    // Glint.
    drawLine(
        color = scene.highlight.copy(alpha = 0.8f),
        start = Offset(size.width * 0.30f, size.height * 0.50f),
        end = Offset(size.width * 0.52f, size.height * 0.36f),
        strokeWidth = 2f,
    )
}

private fun DrawScope.drawCasings(scene: ItemScene) {
    val baseY = size.height * 0.66f
    listOf(0.16f, 0.30f, 0.44f).forEachIndexed { index, fx ->
        val x = size.width * fx
        val h = size.height * (0.26f + index * 0.03f)
        drawRoundRect(
            color = scene.body,
            topLeft = Offset(x, baseY - h),
            size = Size(size.width * 0.075f, h),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = scene.highlight,
            topLeft = Offset(x, baseY - h),
            size = Size(size.width * 0.075f, h * 0.22f),
            cornerRadius = CornerRadius(3f, 3f),
        )
    }
}

private fun DrawScope.drawFigures(scene: ItemScene) {
    val baseY = size.height * 0.74f
    listOf(0.20f, 0.34f).forEach { fx ->
        val cx = size.width * fx
        drawCircle(
            color = scene.body,
            radius = size.height * 0.065f,
            center = Offset(cx, baseY - size.height * 0.26f),
        )
        drawRoundRect(
            color = scene.body,
            topLeft = Offset(cx - size.width * 0.05f, baseY - size.height * 0.19f),
            size = Size(size.width * 0.10f, size.height * 0.19f),
            cornerRadius = CornerRadius(size.width * 0.04f, size.width * 0.04f),
        )
    }
}

private fun DrawScope.drawVial(scene: ItemScene) {
    val w = size.width * 0.16f
    val h = size.height * 0.34f
    val left = size.width * 0.22f
    val top = size.height * 0.36f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.25f),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(w / 2f, w / 2f),
        style = Stroke(width = 2f),
    )
    drawRoundRect(
        color = scene.body.copy(alpha = 0.9f),
        topLeft = Offset(left + 1.5f, top + h * 0.42f),
        size = Size(w - 3f, h * 0.56f),
        cornerRadius = CornerRadius(w / 2f, w / 2f),
    )
    drawRect(
        color = scene.ink.copy(alpha = 0.7f),
        topLeft = Offset(left, top - size.height * 0.04f),
        size = Size(w, size.height * 0.05f),
    )
    listOf(0.30f, 0.55f, 0.78f).forEach { fy ->
        drawCircle(
            color = scene.highlight.copy(alpha = 0.7f),
            radius = w * 0.16f,
            center = Offset(left + w * 0.5f, top + h * fy),
        )
    }
}

private fun DrawScope.drawScrap(scene: ItemScene) {
    drawRoundRect(
        color = scene.body,
        topLeft = Offset(size.width * 0.16f, size.height * 0.52f),
        size = Size(size.width * 0.26f, size.height * 0.08f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawCircle(
        color = scene.body,
        radius = size.height * 0.055f,
        center = Offset(size.width * 0.30f, size.height * 0.50f),
        style = Stroke(width = 3f),
    )
    drawRoundRect(
        color = scene.highlight.copy(alpha = 0.85f),
        topLeft = Offset(size.width * 0.46f, size.height * 0.44f),
        size = Size(size.width * 0.05f, size.height * 0.22f),
        cornerRadius = CornerRadius(2f, 2f),
    )
    drawCircle(
        color = scene.body,
        radius = size.height * 0.04f,
        center = Offset(size.width * 0.58f, size.height * 0.58f),
    )
    drawRect(
        color = scene.body.copy(alpha = 0.8f),
        topLeft = Offset(size.width * 0.62f, size.height * 0.52f),
        size = Size(size.width * 0.16f, size.height * 0.07f),
    )
}
