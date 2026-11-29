package com.example.core.profile

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class PixelAvatarSpec(
    val id: Int,
    val titleEn: String,
    val titleFa: String,
    val bgHex: Long,
    val bgBottomHex: Long,
    val sparkleHex: Long,
    val draw: PixelCanvas32.() -> Unit,
)

/**
 * 32x32 pixel-art rasterizer with crisp integer shapes, comic 1px dark silhouette outlining,
 * cute sparkling eyes, rosy blush cheeks, and zero blur.
 */
class PixelCanvas32(
    private val bgTop: Int,
    private val bgBottom: Int,
    private val sparkle: Int,
) {
    companion object {
        const val SIZE = 32
        const val INK = 0xFF1E1418.toInt()
        const val WHITE = 0xFFFFFCF7.toInt()
        const val BLUSH_PINK = 0xFFFF8DA6.toInt()
        const val BLUSH_CORAL = 0xFFFF7A7A.toInt()
        const val GOLD = 0xFFFFCB42.toInt()
        const val GOLD_DARK = 0xFFD9951E.toInt()
        const val RED = 0xFFD92B36.toInt()
        const val RED_DARK = 0xFF9E1B24.toInt()
    }

    private val fg = IntArray(SIZE * SIZE) // 0 = transparent

    fun set(x: Int, y: Int, color: Int) {
        if (x in 0 until SIZE && y in 0 until SIZE) {
            fg[y * SIZE + x] = color
        }
    }

    fun clear(x: Int, y: Int) {
        if (x in 0 until SIZE && y in 0 until SIZE) {
            fg[y * SIZE + x] = 0
        }
    }

    fun fillRect(x: Int, y: Int, w: Int, h: Int, color: Int) {
        for (py in y until (y + h)) {
            for (px in x until (x + w)) {
                set(px, py, color)
            }
        }
    }

    fun fillRoundedRect(x: Int, y: Int, w: Int, h: Int, color: Int) {
        for (py in y until (y + h)) {
            for (px in x until (x + w)) {
                val isCorner = (px == x || px == x + w - 1) && (py == y || py == y + h - 1)
                if (!isCorner) set(px, py, color)
            }
        }
    }

    fun fillEllipse(cx: Float, cy: Float, rx: Float, ry: Float, color: Int) {
        val minX = (cx - rx - 1).toInt().coerceAtLeast(0)
        val maxX = (cx + rx + 1).toInt().coerceAtMost(SIZE - 1)
        val minY = (cy - ry - 1).toInt().coerceAtLeast(0)
        val maxY = (cy + ry + 1).toInt().coerceAtMost(SIZE - 1)
        for (py in minY..maxY) {
            for (px in minX..maxX) {
                val dx = (px + 0.5f - cx) / rx
                val dy = (py + 0.5f - cy) / ry
                if (dx * dx + dy * dy <= 1.0f) {
                    set(px, py, color)
                }
            }
        }
    }

    fun drawTriangle(x0: Int, y0: Int, x1: Int, y1: Int, x2: Int, y2: Int, color: Int) {
        val minX = minOf(x0, x1, x2).coerceAtLeast(0)
        val maxX = maxOf(x0, x1, x2).coerceAtMost(SIZE - 1)
        val minY = minOf(y0, y1, y2).coerceAtLeast(0)
        val maxY = maxOf(y0, y1, y2).coerceAtMost(SIZE - 1)
        fun edge(ax: Int, ay: Int, bx: Int, by: Int, px: Int, py: Int): Int =
            (px - ax) * (by - ay) - (py - ay) * (bx - ax)
        for (py in minY..maxY) {
            for (px in minX..maxX) {
                val e0 = edge(x0, y0, x1, y1, px, py)
                val e1 = edge(x1, y1, x2, y2, px, py)
                val e2 = edge(x2, y2, x0, y0, px, py)
                val hasNeg = (e0 < 0) || (e1 < 0) || (e2 < 0)
                val hasPos = (e0 > 0) || (e1 > 0) || (e2 > 0)
                if (!(hasNeg && hasPos)) set(px, py, color)
            }
        }
    }

    fun drawLine(x0: Int, y0: Int, x1: Int, y1: Int, color: Int) {
        var cx = x0
        var cy = y0
        val dx = abs(x1 - x0)
        val dy = -abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            set(cx, cy, color)
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 >= dy) {
                err += dy
                cx += sx
            }
            if (e2 <= dx) {
                err += dx
                cy += sy
            }
        }
    }

    /** Big kawaii sparkling 3x4 pixel eyes with glossy top-left white highlight. */
    fun drawKawaiiEyes(lx: Int, rx: Int, y: Int, irisTint: Int = 0xFF3A2A40.toInt()) {
        listOf(lx, rx).forEach { ex ->
            fillRect(ex, y, 3, 4, INK)
            set(ex, y, WHITE)
            set(ex + 2, y + 3, irisTint)
        }
    }

    /** Cute blinking / happy smiling arc eyes (^ ^). */
    fun drawHappyArcEyes(lx: Int, rx: Int, y: Int) {
        listOf(lx, rx).forEach { ex ->
            set(ex, y + 1, INK)
            set(ex + 1, y, INK)
            set(ex + 2, y, INK)
            set(ex + 3, y + 1, INK)
        }
    }

    /** Cute cheeky wink: left eye big sparkle, right eye happy wink (>). */
    fun drawWinkEyes(lx: Int, rx: Int, y: Int) {
        fillRect(lx, y, 3, 4, INK)
        set(lx, y, WHITE)
        set(rx, y + 1, INK)
        set(rx + 1, y, INK)
        set(rx + 2, y + 1, INK)
        set(rx + 1, y + 2, INK)
    }

    /** Soft pixel blush ovals beneath eyes. */
    fun drawBlush(lx: Int, rx: Int, y: Int, color: Int = BLUSH_PINK) {
        fillRect(lx, y, 3, 2, color)
        fillRect(rx, y, 3, 2, color)
    }

    /** Cute cat 'w' smile centered at cx. */
    fun drawCatMouth(cx: Int, y: Int) {
        set(cx - 2, y, INK)
        set(cx - 1, y + 1, INK)
        set(cx, y, INK)
        set(cx + 1, y + 1, INK)
        set(cx + 2, y, INK)
    }

    /** Cheerful wide open grin with optional sparkling gold tooth. */
    fun drawWideGrin(cx: Int, y: Int, w: Int = 8, goldToothOffset: Int? = null) {
        val startX = cx - w / 2
        fillRect(startX, y, w, 3, INK)
        fillRect(startX + 1, y, w - 2, 2, WHITE)
        if (goldToothOffset != null) {
            fillRect(startX + goldToothOffset, y, 2, 2, GOLD)
            set(startX + goldToothOffset, y, WHITE)
        }
    }

    /** Silly cute sticking-out pink tongue ('blep'). */
    fun drawBlepMouth(cx: Int, y: Int) {
        fillRect(cx - 2, y, 5, 1, INK)
        fillRect(cx - 1, y + 1, 3, 3, 0xFFFF6E8A.toInt())
        set(cx, y + 1, 0xFFFF9DB0.toInt())
        set(cx - 2, y + 1, INK)
        set(cx + 2, y + 1, INK)
        fillRect(cx - 1, y + 4, 3, 1, INK)
    }

    /** Standard cute shirt/robe shoulders anchored at bottom of 32x32 frame. */
    fun drawShoulders(mainColor: Int, trimColor: Int, collarColor: Int = WHITE) {
        fillEllipse(16f, 31f, 11.5f, 6.2f, mainColor)
        fillRect(12, 25, 8, 2, collarColor)
        fillRect(14, 27, 4, 5, trimColor)
    }

    /**
     * Composites a bright pastel two-tone backdrop with cute corner sparkles,
     * applies a crisp 1px dark comic outline around the foreground silhouette,
     * and returns the final 32x32 ARGB pixel array.
     */
    fun finish(): IntArray {
        val out = IntArray(SIZE * SIZE)
        // 1. Paint vivid pastel gradient backdrop + subtle cute corner sparkles
        for (y in 0 until SIZE) {
            val t = y.toFloat() / (SIZE - 1).toFloat()
            val bgColor = lerpArgb(bgTop, bgBottom, t)
            for (x in 0 until SIZE) {
                out[y * SIZE + x] = bgColor
            }
        }
        // Subtle 4-point pixel sparkles in upper corners (only visible outside character)
        drawSparkleOn(out, 4, 5, sparkle)
        drawSparkleOn(out, 27, 6, sparkle)
        drawSparkleOn(out, 5, 25, sparkle)

        // 2. Compute 1px dark comic outline around every foreground pixel
        val outlined = fg.copyOf()
        for (y in 0 until SIZE) {
            for (x in 0 until SIZE) {
                if (fg[y * SIZE + x] == 0) {
                    val touchesFg = (x > 0 && fg[y * SIZE + (x - 1)] != 0) ||
                        (x < SIZE - 1 && fg[y * SIZE + (x + 1)] != 0) ||
                        (y > 0 && fg[(y - 1) * SIZE + x] != 0) ||
                        (y < SIZE - 1 && fg[(y + 1) * SIZE + x] != 0)
                    if (touchesFg) {
                        outlined[y * SIZE + x] = INK
                    }
                }
            }
        }

        // 3. Composite outlined foreground onto backdrop
        for (i in 0 until SIZE * SIZE) {
            val p = outlined[i]
            if (p != 0) out[i] = p
        }
        return out
    }

    private fun drawSparkleOn(buf: IntArray, cx: Int, cy: Int, color: Int) {
        fun put(x: Int, y: Int) {
            if (x in 0 until SIZE && y in 0 until SIZE) buf[y * SIZE + x] = color
        }
        put(cx, cy)
        put(cx - 1, cy)
        put(cx + 1, cy)
        put(cx, cy - 1)
        put(cx, cy + 1)
    }

    private fun lerpArgb(a: Int, b: Int, t: Float): Int {
        val ar = (a ushr 16) and 0xFF
        val ag = (a ushr 8) and 0xFF
        val ab = a and 0xFF
        val br = (b ushr 16) and 0xFF
        val bg = (b ushr 8) and 0xFF
        val bb = b and 0xFF
        val r = (ar + (br - ar) * t).toInt().coerceIn(0, 255)
        val g = (ag + (bg - ag) * t).toInt().coerceIn(0, 255)
        val bl = (ab + (bb - ab) * t).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }
}

/**
 * 30 handcrafted 32x32 (1,024-pixel) funny & cute 1960s Chinatown retro pixel-art portraits:
 * 15 adorable funny animals + 15 eccentric 1960s Chinatown characters.
 * Rendered with nearest-neighbor scaling (FilterQuality.None) for ultra-sharp pixels at any size.
 */
object PixelAvatarCatalog {

    const val GRID_SIZE = PixelCanvas32.SIZE

    private val bitmapCache = ConcurrentHashMap<Int, ImageBitmap>()
    private val pixelCache = ConcurrentHashMap<Int, IntArray>()

    val all: List<PixelAvatarSpec> = listOf(
        // 0: Steamed-Bun Cat — fluffy white kitty balancing a steaming bamboo dim sum steamer on its head!
        PixelAvatarSpec(
            id = 0,
            titleEn = "Steamed-Bun Cat",
            titleFa = "گربه دیم‌سام",
            bgHex = 0xFFFFE4D6,
            bgBottomHex = 0xFFFFC8B4,
            sparkleHex = 0xFFFFFAF0,
        ) {
            drawShoulders(0xFFD92B36.toInt(), 0xFFFFCB42.toInt(), 0xFFFFE599.toInt())
            // Cat ears
            drawTriangle(7, 16, 9, 9, 13, 13, 0xFFFFFAF2.toInt())
            drawTriangle(24, 16, 22, 9, 18, 13, 0xFFFFFAF2.toInt())
            drawTriangle(9, 14, 10, 11, 12, 13, 0xFFFF9DB0.toInt())
            drawTriangle(22, 14, 21, 11, 19, 13, 0xFFFF9DB0.toInt())
            // Fluffy chubby head
            fillEllipse(16f, 19.5f, 9.5f, 7.6f, 0xFFFFFAF2.toInt())
            fillEllipse(16f, 22f, 8.5f, 4.5f, 0xFFF7EFE4.toInt())
            // Cute bamboo dim sum basket + smiling bao bun balanced on head!
            fillEllipse(16f, 6.2f, 5.2f, 3.2f, 0xFFFFFCF7.toInt()) // bao bun
            set(14, 6, PixelCanvas32.INK); set(18, 6, PixelCanvas32.INK) // tiny bun eyes!
            set(16, 7, 0xFFFF8DA6.toInt()) // tiny bun smile
            fillRoundedRect(10, 8, 12, 5, 0xFFE3A857.toInt()) // bamboo steamer
            fillRect(10, 10, 12, 1, 0xFFA86D28.toInt()) // bamboo rim band
            // Steam wisps above bun
            set(13, 2, 0xFFFFFFFF.toInt()); set(14, 1, 0xFFFFFFFF.toInt())
            set(19, 2, 0xFFFFFFFF.toInt()); set(20, 1, 0xFFFFFFFF.toInt())
            // Face
            drawKawaiiEyes(11, 18, 17)
            drawBlush(8, 21, 21)
            set(15, 20, 0xFFFF7A96.toInt()); set(16, 20, 0xFFFF7A96.toInt()) // pink nose
            drawCatMouth(16, 22)
            // Whiskers
            drawLine(6, 20, 8, 20, 0xFF7A6860.toInt()); drawLine(6, 22, 8, 22, 0xFF7A6860.toInt())
            drawLine(23, 20, 25, 20, 0xFF7A6860.toInt()); drawLine(23, 22, 25, 22, 0xFF7A6860.toInt())
        },

        // 1: Grumpy Dim Sum Chef — giant puffy chef hat, furrowed eyebrows & glorious walrus mustache!
        PixelAvatarSpec(
            id = 1,
            titleEn = "Grumpy Chef",
            titleFa = "سرآشپز اخمو",
            bgHex = 0xFFD2F4EA,
            bgBottomHex = 0xFF9EE0CC,
            sparkleHex = 0xFFFFFFFF,
        ) {
            drawShoulders(0xFFFFFCF7.toInt(), 0xFFD92B36.toInt(), 0xFFD92B36.toInt())
            // Head
            fillEllipse(16f, 19.5f, 8.2f, 7.2f, 0xFFF7C9A2.toInt())
            // Giant puffy chef toque hat
            fillEllipse(11.5f, 7f, 4.2f, 3.8f, 0xFFFFFCF7.toInt())
            fillEllipse(16f, 5.5f, 4.8f, 4.2f, 0xFFFFFCF7.toInt())
            fillEllipse(20.5f, 7f, 4.2f, 3.8f, 0xFFFFFCF7.toInt())
            fillRect(9, 8, 14, 6, 0xFFFFFCF7.toInt())
            fillRect(9, 12, 14, 2, 0xFFE3DBD0.toInt())
            // Grumpy furrowed V-eyebrows
            drawLine(10, 15, 14, 17, 0xFF3E2920.toInt())
            drawLine(10, 16, 14, 18, 0xFF3E2920.toInt())
            drawLine(21, 15, 17, 17, 0xFF3E2920.toInt())
            drawLine(21, 16, 17, 18, 0xFF3E2920.toInt())
            // Eyes peeking under brows
            fillRect(11, 18, 3, 2, PixelCanvas32.INK); set(11, 18, PixelCanvas32.WHITE)
            fillRect(18, 18, 3, 2, PixelCanvas32.INK); set(18, 18, PixelCanvas32.WHITE)
            drawBlush(9, 20, 20, PixelCanvas32.BLUSH_CORAL)
            // Glorious bushy brown mustache
            fillEllipse(13f, 22.5f, 4.2f, 2.2f, 0xFF4F3428.toInt())
            fillEllipse(19f, 22.5f, 4.2f, 2.2f, 0xFF4F3428.toInt())
            fillEllipse(16f, 21f, 2.0f, 1.5f, 0xFFE8A47C.toInt()) // round red-ish nose
        },

        // 2: Wok Dragon — adorable chibi jade dragon with curved golden horns, goofy grin & mini flame!
        PixelAvatarSpec(
            id = 2,
            titleEn = "Wok Dragon",
            titleFa = "اژدهای وُک‌باز",
            bgHex = 0xFFFFDFC4,
            bgBottomHex = 0xFFFFB58C,
            sparkleHex = 0xFFFFF5B8,
        ) {
            drawShoulders(0xFF289E64.toInt(), 0xFFFFCB42.toInt(), 0xFFFFE599.toInt())
            // Golden curved horns
            drawTriangle(7, 13, 6, 4, 12, 9, 0xFFFFCB42.toInt())
            drawTriangle(24, 13, 25, 4, 19, 9, 0xFFFFCB42.toInt())
            // Cute jade dragon head + snout
            fillEllipse(16f, 17.5f, 9.5f, 8.2f, 0xFF37C47D.toInt())
            fillEllipse(16f, 21.5f, 7.5f, 4.2f, 0xFF9DF0A8.toInt()) // light snout belly
            // Spiky crest tuft
            drawTriangle(14, 9, 16, 4, 18, 9, 0xFFFF5938.toInt())
            // Big sparkling dragon eyes
            drawKawaiiEyes(10, 19, 14, 0xFFFFCB42.toInt())
            drawBlush(8, 21, 19, 0xFFFF7A66.toInt())
            // Cute nostrils + big goofy toothy grin
            set(14, 19, 0xFF1A6642.toInt()); set(17, 19, 0xFF1A6642.toInt())
            drawWideGrin(16, 21, w = 10)
            // Little fire puff next to cheek!
            fillEllipse(27f, 22f, 2.8f, 3.2f, 0xFFFF5E2B.toInt())
            fillEllipse(27f, 22.5f, 1.6f, 1.8f, 0xFFFFDF4F.toInt())
        },

        // 3: Mahjong Raccoon — fluffy bandit mask, striped ears, cheeky wink & red Mahjong tile!
        PixelAvatarSpec(
            id = 3,
            titleEn = "Mahjong Raccoon",
            titleFa = "راکون ماهجونگ",
            bgHex = 0xFFD9EAFF,
            bgBottomHex = 0xFFAECFFF,
            sparkleHex = 0xFFFFFFFF,
        ) {
            drawShoulders(0xFF8C96A6.toInt(), 0xFFD92B36.toInt(), 0xFFFFFAF2.toInt())
            // Pointed fluffy raccoon ears
            drawTriangle(6, 16, 7, 7, 13, 12, 0xFF7B8596.toInt())
            drawTriangle(25, 16, 24, 7, 18, 12, 0xFF7B8596.toInt())
            drawTriangle(8, 13, 8, 9, 11, 12, 0xFFFFFAF2.toInt())
            drawTriangle(23, 13, 23, 9, 20, 12, 0xFFFFFAF2.toInt())
            // Fluffy round head
            fillEllipse(16f, 18.5f, 10f, 8f, 0xFF9AA4B5.toInt())
            // Classic dark bandit mask
            fillEllipse(11.5f, 17.5f, 4.3f, 3.2f, 0xFF2F3542.toInt())
            fillEllipse(20.5f, 17.5f, 4.3f, 3.2f, 0xFF2F3542.toInt())
            fillRect(12, 16, 8, 3, 0xFF2F3542.toInt())
            // White snout & forehead blaze
            fillEllipse(16f, 22f, 5.2f, 3.5f, 0xFFFFFAF2.toInt())
            fillRect(15, 11, 2, 5, 0xFFFFFAF2.toInt())
            // Cute eyes (bright white sclera pops against dark mask!)
            fillRect(10, 16, 3, 3, PixelCanvas32.WHITE); fillRect(11, 17, 2, 2, PixelCanvas32.INK)
            // Wink on right eye
            drawLine(19, 17, 21, 16, PixelCanvas32.WHITE); drawLine(19, 17, 21, 18, PixelCanvas32.WHITE)
            // Nose & smile
            fillRect(15, 20, 2, 2, PixelCanvas32.INK)
            drawCatMouth(16, 22)
            // Holding a bright red-dragon Mahjong tile on bottom right!
            fillRoundedRect(22, 21, 7, 9, 0xFFFFFCF7.toInt())
            fillRect(24, 23, 3, 5, 0xFFD92B36.toInt())
            set(25, 25, 0xFFFFFCF7.toInt())
        },

        // 4: Fortune Auntie — vintage bun with gold hairpins, huge turquoise glasses & warm grin!
        PixelAvatarSpec(
            id = 4,
            titleEn = "Fortune Auntie",
            titleFa = "عمه فال‌گیر",
            bgHex = 0xFFFADDF0,
            bgBottomHex = 0xFFF2B6DF,
            sparkleHex = 0xFFFFFAF0,
        ) {
            drawShoulders(0xFFD92B4B.toInt(), 0xFFFFCB42.toInt(), 0xFFFFCB42.toInt())
            // High black hair bun + crossed golden hairpins with red beads
            drawLine(8, 5, 23, 8, 0xFFFFCB42.toInt())
            drawLine(8, 8, 23, 5, 0xFFFFCB42.toInt())
            fillEllipse(7.5f, 5f, 1.5f, 1.5f, 0xFFD92B36.toInt())
            fillEllipse(24.5f, 5f, 1.5f, 1.5f, 0xFFD92B36.toInt())
            fillEllipse(16f, 6.5f, 4.8f, 3.8f, 0xFF281F29.toInt())
            // Hair framing round face
            fillEllipse(16f, 16.5f, 9.5f, 7.8f, 0xFF281F29.toInt())
            fillEllipse(16f, 19.5f, 8.2f, 7.2f, 0xFFF8CCA6.toInt())
            // Cute bangs
            fillEllipse(11.5f, 12.5f, 4.2f, 2.4f, 0xFF281F29.toInt())
            fillEllipse(20.5f, 12.5f, 4.2f, 2.4f, 0xFF281F29.toInt())
            // Pearl earrings
            fillEllipse(7.5f, 21f, 1.6f, 1.6f, 0xFFFFFCF7.toInt())
            fillEllipse(24.5f, 21f, 1.6f, 1.6f, 0xFFFFFCF7.toInt())
            // Huge adorable round turquoise glasses!
            fillEllipse(12f, 18.5f, 3.9f, 3.6f, 0xFFFFCB42.toInt())
            fillEllipse(20f, 18.5f, 3.9f, 3.6f, 0xFFFFCB42.toInt())
            fillEllipse(12f, 18.5f, 2.9f, 2.6f, 0xFF8BE8F5.toInt())
            fillEllipse(20f, 18.5f, 2.9f, 2.6f, 0xFF8BE8F5.toInt())
            fillRect(15, 18, 2, 1, 0xFFFFCB42.toInt())
            // Sparkling eyes behind lenses
            fillRect(11, 18, 2, 2, PixelCanvas32.INK); set(10, 17, PixelCanvas32.WHITE)
            fillRect(19, 18, 2, 2, PixelCanvas32.INK); set(18, 17, PixelCanvas32.WHITE)
            drawBlush(9, 20, 22)
            // Warm rosy lipstick smile
            fillRect(14, 23, 4, 2, 0xFFD93654.toInt())
            set(13, 22, 0xFFD93654.toInt()); set(18, 22, 0xFFD93654.toInt())
        },

        // 5: Jazz Sax Cat — groovy orange tabby wearing cool cyan shades with gleaming brass sax!
        PixelAvatarSpec(
            id = 5,
            titleEn = "Jazz Sax Cat",
            titleFa = "گربه جازباز",
            bgHex = 0xFFDCE2FF,
            bgBottomHex = 0xFFAAB8FF,
            sparkleHex = 0xFFFFE77A,
        ) {
            drawShoulders(0xFF262A40.toInt(), 0xFFFFCB42.toInt(), 0xFFFFFCF7.toInt())
            // Orange tabby ears
            drawTriangle(6, 16, 8, 6, 13, 12, 0xFFF29544.toInt())
            drawTriangle(25, 16, 23, 6, 18, 12, 0xFFF29544.toInt())
            drawTriangle(8, 13, 9, 9, 11, 12, 0xFFFFB2C2.toInt())
            drawTriangle(23, 13, 22, 9, 20, 12, 0xFFFFB2C2.toInt())
            // Round orange tabby head + forehead stripes
            fillEllipse(16f, 18.5f, 9.5f, 7.8f, 0xFFF7A14D.toInt())
            fillRect(13, 11, 1, 3, 0xFFC7631C.toInt())
            fillRect(15, 10, 2, 4, 0xFFC7631C.toInt())
            fillRect(18, 11, 1, 3, 0xFFC7631C.toInt())
            // Cream muzzle
            fillEllipse(16f, 22f, 5.5f, 3.2f, 0xFFFFF2DB.toInt())
            // Cool oversized retro sunglasses with cyan gloss!
            fillRoundedRect(8, 14, 7, 5, PixelCanvas32.INK)
            fillRoundedRect(17, 14, 7, 5, PixelCanvas32.INK)
            fillRect(15, 15, 2, 2, PixelCanvas32.INK)
            fillRect(9, 15, 5, 3, 0xFF2B99C7.toInt())
            fillRect(18, 15, 5, 3, 0xFF2B99C7.toInt())
            // Glossy white diagonal lens shine
            set(10, 15, PixelCanvas32.WHITE); set(11, 16, 0xFF9DF2FF.toInt())
            set(19, 15, PixelCanvas32.WHITE); set(20, 16, 0xFF9DF2FF.toInt())
            // Cool smirk & pink nose
            fillRect(15, 20, 2, 1, 0xFFFF7A96.toInt())
            drawCatMouth(16, 22)
            // Gleaming golden saxophone bell on bottom-right!
            drawLine(23, 28, 26, 22, 0xFFFFCB42.toInt())
            drawLine(24, 28, 27, 22, 0xFFD9951E.toInt())
            fillEllipse(27f, 20.5f, 3.0f, 2.2f, 0xFFFFCB42.toInt())
            fillEllipse(27f, 20.5f, 1.5f, 1.1f, 0xFFA36214.toInt())
        },

        // 6: Kung Fu Shiba — chubby Shiba Inu with red martial arts headband, fluttering tails & fang!
        PixelAvatarSpec(
            id = 6,
            titleEn = "Kung Fu Shiba",
            titleFa = "شیبا کونگ‌فوکار",
            bgHex = 0xFFFFE9BD,
            bgBottomHex = 0xFFFFCC78,
            sparkleHex = 0xFFFFFAF0,
        ) {
            drawShoulders(0xFF2B242A.toInt(), 0xFFFFCB42.toInt(), 0xFFD92B36.toInt())
            // Perky Shiba ears
            drawTriangle(7, 15, 8, 6, 13, 11, 0xFFED9B40.toInt())
            drawTriangle(24, 15, 23, 6, 18, 11, 0xFFED9B40.toInt())
            drawTriangle(8, 12, 9, 9, 11, 11, 0xFFFFF4DE.toInt())
            drawTriangle(23, 12, 22, 9, 20, 11, 0xFFFFF4DE.toInt())
            // Chubby golden Shiba head + classic cream lower cheeks
            fillEllipse(16f, 18.5f, 9.6f, 8f, 0xFFED9B40.toInt())
            fillEllipse(16f, 21.8f, 8.6f, 4.8f, 0xFFFFF4DE.toInt())
            // Crimson karate headband + fluttering ribbon tails on right!
            fillRect(7, 12, 18, 3, 0xFFD92B36.toInt())
            fillRect(14, 12, 4, 3, 0xFFFFCB42.toInt()) // gold medallion on headband
            drawLine(25, 13, 29, 10, 0xFFD92B36.toInt())
            drawLine(25, 14, 29, 11, 0xFFD92B36.toInt())
            drawLine(25, 14, 29, 16, 0xFFAD1C25.toInt())
            // Cute Shiba round eyebrows + determined sparkling eyes
            fillRect(10, 15, 2, 1, 0xFFFFF4DE.toInt())
            fillRect(20, 15, 2, 1, 0xFFFFF4DE.toInt())
            drawKawaiiEyes(10, 19, 16)
            drawBlush(8, 21, 20)
            // Cute snout, nose & happy fang smile!
            fillRect(15, 20, 2, 2, PixelCanvas32.INK)
            drawCatMouth(16, 22)
            set(18, 23, PixelCanvas32.WHITE) // tiny cute fang!
        },

        // 7: Lucky Fortune Frog — chubby happy emerald frog with huge popping eyes & gold coin on forehead!
        PixelAvatarSpec(
            id = 7,
            titleEn = "Fortune Frog",
            titleFa = "قورباغه طلایی",
            bgHex = 0xFFD4F7C5,
            bgBottomHex = 0xFF9AE38B,
            sparkleHex = 0xFFFFF8B8,
        ) {
            drawShoulders(0xFFD92B36.toInt(), 0xFFFFCB42.toInt(), 0xFFFFCB42.toInt())
            // Big popping frog eye bumps on top!
            fillEllipse(10f, 11f, 4.5f, 4.5f, 0xFF56C45C.toInt())
            fillEllipse(22f, 11f, 4.5f, 4.5f, 0xFF56C45C.toInt())
            // Wide chubby frog face + cream belly chin
            fillEllipse(16f, 19.5f, 11f, 7.6f, 0xFF56C45C.toInt())
            fillEllipse(16f, 23.2f, 8.8f, 4.2f, 0xFFDCF7B2.toInt())
            // Huge cute glossy frog eyes
            fillEllipse(10f, 11f, 3.2f, 3.2f, PixelCanvas32.WHITE)
            fillEllipse(22f, 11f, 3.2f, 3.2f, PixelCanvas32.WHITE)
            fillRect(9, 10, 3, 3, PixelCanvas32.INK); set(9, 10, PixelCanvas32.WHITE)
            fillRect(20, 10, 3, 3, PixelCanvas32.INK); set(20, 10, PixelCanvas32.WHITE)
            // Gleaming gold Chinatown lucky coin right on forehead!
            fillEllipse(16f, 13.5f, 3.2f, 3.2f, 0xFFFFCB42.toInt())
            fillRect(15, 12, 2, 2, 0xFF8C5314.toInt()) // classic square coin hole!
            // Rosy cheeks + giant cheerful frog smile
            drawBlush(7, 22, 19, PixelCanvas32.BLUSH_CORAL)
            drawLine(10, 20, 13, 22, PixelCanvas32.INK)
            drawLine(13, 22, 19, 22, PixelCanvas32.INK)
            drawLine(19, 22, 22, 20, PixelCanvas32.INK)
        },

        // 8: Yellow Cab Joe — 1960s NYC taxi driver with checkered cap, big cheerful grin & shades!
        PixelAvatarSpec(
            id = 8,
            titleEn = "Yellow Cab Joe",
            titleFa = "راننده تاکسی",
            bgHex = 0xFFCFE8FF,
            bgBottomHex = 0xFF91C7FF,
            sparkleHex = 0xFFFFF5A8,
        ) {
            drawShoulders(0xFF335C8A.toInt(), 0xFFFFCB42.toInt(), 0xFFFFCB42.toInt())
            // Face
            fillEllipse(16f, 19.5f, 8.2f, 7.2f, 0xFFF5C49B.toInt())
            // Classic yellow NYC cabbie cap with black-and-white checker band!
            fillEllipse(16f, 10.5f, 9.2f, 4.8f, 0xFFFFCA2E.toInt())
            fillRect(7, 11, 18, 3, 0xFF1F2229.toInt())
            for (x in 8 until 24 step 2) {
                set(x, 12, PixelCanvas32.WHITE)
                set(x + 1, 11, 0xFFFFCA2E.toInt())
            }
            fillRect(6, 13, 20, 2, 0xFF282C36.toInt()) // cap brim
            // Happy eyes & cheeks
            drawKawaiiEyes(11, 18, 16)
            drawBlush(9, 20, 20)
            // Big friendly grin!
            drawWideGrin(16, 22, w = 8)
        },

        // 9: Abacus Hamster — mega puffed snack cheeks, round gold glasses & tiny wooden abacus!
        PixelAvatarSpec(
            id = 9,
            titleEn = "Abacus Hamster",
            titleFa = "همستر چرتکه‌باز",
            bgHex = 0xFFFFE8C8,
            bgBottomHex = 0xFFFFCE94,
            sparkleHex = 0xFFFFFAF0,
        ) {
            drawShoulders(0xFF8C4F28.toInt(), 0xFFFFCB42.toInt(), 0xFFFFF4E0.toInt())
            // Round pink-lined hamster ears
            fillEllipse(8.5f, 10f, 3.4f, 3.4f, 0xFFEB9F52.toInt())
            fillEllipse(23.5f, 10f, 3.4f, 3.4f, 0xFFEB9F52.toInt())
            fillEllipse(8.5f, 10f, 1.8f, 1.8f, 0xFFFF9BB0.toInt())
            fillEllipse(23.5f, 10f, 1.8f, 1.8f, 0xFFFF9BB0.toInt())
            // Super round chubby-cheeked face!
            fillEllipse(16f, 17f, 8.8f, 7.6f, 0xFFF2AA5E.toInt())
            fillEllipse(9.5f, 20.5f, 5.2f, 4.4f, 0xFFFFF4DF.toInt()) // giant puffed left cheek
            fillEllipse(22.5f, 20.5f, 5.2f, 4.4f, 0xFFFFF4DF.toInt()) // giant puffed right cheek
            fillEllipse(16f, 21f, 6.2f, 4.2f, 0xFFFFF4DF.toInt())
            // Cute tiny round gold glasses
            fillEllipse(12f, 16f, 3.2f, 3.0f, 0xFFFFCB42.toInt())
            fillEllipse(20f, 16f, 3.2f, 3.0f, 0xFFFFCB42.toInt())
            fillEllipse(12f, 16f, 2.2f, 2.0f, 0xFFFFFCF7.toInt())
            fillEllipse(20f, 16f, 2.2f, 2.0f, 0xFFFFFCF7.toInt())
            fillRect(15, 16, 2, 1, 0xFFFFCB42.toInt())
            fillRect(11, 15, 2, 2, PixelCanvas32.INK); set(11, 15, PixelCanvas32.WHITE)
            fillRect(19, 15, 2, 2, PixelCanvas32.INK); set(19, 15, PixelCanvas32.WHITE)
            drawBlush(7, 22, 20)
            // Tiny pink nose & cute 'w' nibble mouth
            fillRect(15, 19, 2, 1, 0xFFFF7A96.toInt())
            drawCatMouth(16, 20)
            // Mini wooden abacus held in front
            fillRoundedRect(10, 25, 12, 6, 0xFF6B3A1E.toInt())
            fillRect(11, 27, 10, 1, 0xFFD9B482.toInt())
            fillRect(11, 29, 10, 1, 0xFFD9B482.toInt())
            set(12, 27, 0xFFD92B36.toInt()); set(15, 27, 0xFFFFCB42.toInt()); set(18, 27, 0xFFD92B36.toInt())
            set(13, 29, 0xFFFFCB42.toInt()); set(17, 29, 0xFFD92B36.toInt()); set(20, 29, 0xFFFFCB42.toInt())
        },

        // 10: NYC Pigeon — goofy wide googly-eyed city pigeon with iridescent teal neck & red bow tie!
        PixelAvatarSpec(
            id = 10,
            titleEn = "NYC Pigeon",
            titleFa = "کبوتر نیویورکی",
            bgHex = 0xFFD6F0FF,
            bgBottomHex = 0xFFA2D8FA,
            sparkleHex = 0xFFFFFFFF,
        ) {
            // Plump pigeon body + iridescent teal & violet neck ring
            fillEllipse(16f, 26f, 9.5f, 6.8f, 0xFF8C9BB0.toInt())
            fillEllipse(16f, 21f, 7.6f, 3.4f, 0xFF2EB593.toInt()) // iridescent green neck
            fillEllipse(16f, 23f, 8.2f, 2.2f, 0xFF995EC9.toInt()) // iridescent purple sheen
            // Pigeon head + funny feather tuft
            fillEllipse(16f, 13.5f, 6.8f, 6.6f, 0xFFA6B4C7.toInt())
            drawTriangle(14, 7, 16, 3, 18, 7, 0xFF8C9BB0.toInt())
            // Hilarious big slightly cross-eyed orange-rimmed pigeon eyes!
            fillEllipse(11.5f, 13f, 3.2f, 3.2f, 0xFFFFB830.toInt())
            fillEllipse(20.5f, 13f, 3.2f, 3.2f, 0xFFFFB830.toInt())
            fillEllipse(11.5f, 13f, 2.2f, 2.2f, PixelCanvas32.WHITE)
            fillEllipse(20.5f, 13f, 2.2f, 2.2f, PixelCanvas32.WHITE)
            fillRect(11, 12, 2, 2, PixelCanvas32.INK) // looking slightly inward!
            fillRect(19, 13, 2, 2, PixelCanvas32.INK)
            // Bright orange beak + white cere bump
            fillEllipse(16f, 16f, 2.2f, 1.4f, PixelCanvas32.WHITE)
            drawTriangle(13, 17, 19, 17, 16, 21, 0xFFFF8826.toInt())
            // Dapper red bow tie!
            drawTriangle(10, 24, 10, 28, 15, 26, 0xFFD92B36.toInt())
            drawTriangle(22, 24, 22, 28, 17, 26, 0xFFD92B36.toInt())
            fillRect(15, 25, 2, 2, 0xFFFFCB42.toInt())
        },

        // 11: Boba Panda — chubby baby panda happily sipping a pastel milk-tea boba cup!
        PixelAvatarSpec(
            id = 11,
            titleEn = "Boba Panda",
            titleFa = "پاندای چای‌حبابی",
            bgHex = 0xFFD4F5E5,
            bgBottomHex = 0xFF9CE6C4,
            sparkleHex = 0xFFFFFFFF,
        ) {
            drawShoulders(0xFF28262B.toInt(), 0xFFFFFCF7.toInt(), 0xFFFFFCF7.toInt())
            // Round black panda ears
            fillEllipse(8f, 9f, 3.8f, 3.8f, 0xFF262429.toInt())
            fillEllipse(24f, 9f, 3.8f, 3.8f, 0xFF262429.toInt())
            // Super round white panda face
            fillEllipse(16f, 17.5f, 10f, 8.6f, 0xFFFFFCF7.toInt())
            // Iconic tilted dark panda eye patches
            fillEllipse(11.5f, 16.5f, 3.4f, 4.0f, 0xFF262429.toInt())
            fillEllipse(20.5f, 16.5f, 3.4f, 4.0f, 0xFF262429.toInt())
            // Big sparkling cute white eye highlights inside patches!
            fillRect(10, 15, 2, 2, PixelCanvas32.WHITE); set(12, 18, 0xFF9DF2FF.toInt())
            fillRect(19, 15, 2, 2, PixelCanvas32.WHITE); set(21, 18, 0xFF9DF2FF.toInt())
            // Rosy blush & tiny black nose
            drawBlush(7, 22, 20)
            fillEllipse(16f, 19.5f, 2.0f, 1.4f, 0xFF262429.toInt())
            drawCatMouth(16, 21)
            // Pastel milk-tea boba cup with mint straw & tapioca pearls on right!
            drawLine(21, 21, 25, 16, 0xFF3FD6B5.toInt()) // straw going to mouth!
            drawLine(22, 21, 26, 16, 0xFF3FD6B5.toInt())
            fillRoundedRect(21, 21, 8, 9, 0xFFEBC294.toInt()) // milk tea cup
            fillRect(20, 21, 10, 2, 0xFFFFFCF7.toInt()) // cup lid
            // Cute dark boba pearls at bottom of cup!
            set(22, 28, 0xFF261C18.toInt()); set(24, 27, 0xFF261C18.toInt())
            set(26, 28, 0xFF261C18.toInt()); set(27, 26, 0xFF261C18.toInt())
        },

        // 12: Rickshaw Duck — chubby white duck wearing a huge golden conical bamboo hat & orange bill!
        PixelAvatarSpec(
            id = 12,
            titleEn = "Rickshaw Duck",
            titleFa = "اردک ریکشاسوار",
            bgHex = 0xFFD4F1FF,
            bgBottomHex = 0xFF8CD6FA,
            sparkleHex = 0xFFFFF8B8,
        ) {
            drawShoulders(0xFFFFFCF7.toInt(), 0xFFD92B36.toInt(), 0xFFD92B36.toInt())
            // Chubby white duck head
            fillEllipse(16f, 19.5f, 8.8f, 7.6f, 0xFFFFFCF7.toInt())
            // Giant wide conical bamboo sun hat!
            drawTriangle(2, 14, 16, 4, 30, 14, 0xFFEBC26C.toInt())
            drawLine(4, 13, 28, 13, 0xFFB88332.toInt())
            drawLine(8, 10, 24, 10, 0xFFD49E48.toInt())
            fillRect(15, 4, 2, 2, 0xFFD92B36.toInt()) // red knot on top of hat
            // Cute sparkling duck eyes + blush
            drawKawaiiEyes(10, 19, 15)
            drawBlush(8, 21, 19)
            // Big glossy bright orange duck bill!
            fillEllipse(16f, 21.8f, 5.8f, 3.0f, 0xFFFF8824.toInt())
            fillEllipse(16f, 20.6f, 4.4f, 1.4f, 0xFFFFB04D.toInt())
            drawLine(12, 22, 20, 22, 0xFFC75310.toInt())
        },

        // 13: Midnight Noodle Boss — cheerful chef slurping golden noodles with rosy cheeks!
        PixelAvatarSpec(
            id = 13,
            titleEn = "Noodle Boss",
            titleFa = "استاد نودل",
            bgHex = 0xFFFFDFD4,
            bgBottomHex = 0xFFFFB29E,
            sparkleHex = 0xFFFFF5B8,
        ) {
            drawShoulders(0xFF2C4D80.toInt(), 0xFFD92B36.toInt(), 0xFFFFFCF7.toInt())
            // Spiky black hair + round friendly face
            fillEllipse(16f, 14.5f, 9.5f, 7.8f, 0xFF261E1C.toInt())
            drawTriangle(10, 8, 12, 4, 15, 8, 0xFF261E1C.toInt())
            drawTriangle(16, 8, 19, 4, 22, 8, 0xFF261E1C.toInt())
            fillEllipse(16f, 19.5f, 8.2f, 7.0f, 0xFFF7C9A2.toInt())
            // White chef headband with crimson circle!
            fillRect(7, 11, 18, 3, 0xFFFFFCF7.toInt())
            fillEllipse(16f, 12.5f, 1.8f, 1.8f, 0xFFD92B36.toInt())
            // Super happy laughing ^ ^ eyes!
            drawHappyArcEyes(10, 18, 16)
            drawBlush(8, 21, 19)
            // Open slurping mouth with dangling golden noodles!
            fillEllipse(16f, 22.5f, 2.4f, 2.0f, 0xFF9E1F2A.toInt())
            drawLine(15, 23, 14, 30, 0xFFFFDC5E.toInt())
            drawLine(16, 23, 16, 31, 0xFFFFCA36.toInt())
            drawLine(17, 23, 18, 30, 0xFFFFDC5E.toInt())
            // Red chopsticks holding noodles from right
            drawLine(18, 27, 29, 24, 0xFFD92B36.toInt())
            drawLine(18, 29, 29, 27, 0xFFD92B36.toInt())
        },

        // 14: Master Grandpa — adorable kung-fu grandmaster with giant fluffy eyebrows & mega beard!
        PixelAvatarSpec(
            id = 14,
            titleEn = "Master Grandpa",
            titleFa = "استاد بزرگ",
            bgHex = 0xFFE5DCFF,
            bgBottomHex = 0xFFC2B2FA,
            sparkleHex = 0xFFFFF5B8,
        ) {
            drawShoulders(0xFFB5222E.toInt(), 0xFFFFCB42.toInt(), 0xFFFFCB42.toInt())
            // Cute shiny bald head with white side hair tufts
            fillEllipse(16f, 15.5f, 8.4f, 8.2f, 0xFFF7CAA4.toInt())
            fillEllipse(13f, 10.5f, 2.2f, 1.2f, 0xFFFFE7D1.toInt()) // cute head shine!
            fillEllipse(7.5f, 17f, 2.4f, 3.0f, 0xFFFFFCF7.toInt())
            fillEllipse(24.5f, 17f, 2.4f, 3.0f, 0xFFFFFCF7.toInt())
            // HUGE fluffy snowy eyebrows
            fillEllipse(11.5f, 14.5f, 4.0f, 1.8f, 0xFFFFFCF7.toInt())
            fillEllipse(20.5f, 14.5f, 4.0f, 1.8f, 0xFFFFFCF7.toInt())
            // Wise gentle smiling eyes + rosy cheeks
            drawHappyArcEyes(10, 18, 17)
            drawBlush(9, 20, 19)
            fillEllipse(16f, 19f, 1.8f, 1.4f, 0xFFEB9B7A.toInt())
            // Mega flowing snowy white beard!
            fillEllipse(16f, 24.5f, 7.6f, 5.5f, 0xFFFFFCF7.toInt())
            drawTriangle(10, 26, 22, 26, 16, 31, 0xFFFFFCF7.toInt())
            fillRect(14, 22, 4, 1, 0xFFD9364E.toInt()) // tiny smile peeking through beard
        },

        // 15: Jade Turtle — adorable bright-jade baby turtle wearing a fancy gold monocle!
        PixelAvatarSpec(
            id = 15,
            titleEn = "Jade Turtle",
            titleFa = "لاک‌پشت یشمی",
            bgHex = 0xFFCFF7EE,
            bgBottomHex = 0xFF8BE3D0,
            sparkleHex = 0xFFFFF8B8,
        ) {
            // Emerald patterned turtle shell peeking up behind shoulders!
            fillEllipse(16f, 27.5f, 12.2f, 7.6f, 0xFF1F7A52.toInt())
            fillEllipse(16f, 27.5f, 9.2f, 5.2f, 0xFF2FA86E.toInt())
            fillRect(14, 24, 4, 4, 0xFFFFCB42.toInt()) // jade gold shell hex!
            // Cute smooth green turtle head
            fillEllipse(16f, 16.5f, 8.6f, 7.8f, 0xFF72D978.toInt())
            fillEllipse(16f, 20f, 7.0f, 3.8f, 0xFFC5F59A.toInt())
            // Left cute sparkling eye
            fillRect(10, 14, 3, 4, PixelCanvas32.INK); set(10, 14, PixelCanvas32.WHITE)
            // Fancy golden monocle on right eye + dangling gold chain!
            fillEllipse(20.5f, 15.5f, 3.8f, 3.8f, 0xFFFFCB42.toInt())
            fillEllipse(20.5f, 15.5f, 2.7f, 2.7f, 0xFFB8F5FF.toInt())
            fillRect(20, 15, 2, 2, PixelCanvas32.INK); set(19, 14, PixelCanvas32.WHITE)
            drawLine(24, 17, 25, 24, 0xFFFFCB42.toInt()) // monocle chain
            drawBlush(8, 21, 19)
            // Happy content smile
            drawLine(13, 21, 15, 22, PixelCanvas32.INK)
            drawLine(15, 22, 17, 22, PixelCanvas32.INK)
            drawLine(17, 22, 19, 21, PixelCanvas32.INK)
        },

        // 16: Dim-Sum Corgi — HUGE perky ears, starry eyes, blushing cheeks & silly pink blep tongue!
        PixelAvatarSpec(
            id = 16,
            titleEn = "Dim-Sum Corgi",
            titleFa = "کورگی بامزه",
            bgHex = 0xFFFFE3EC,
            bgBottomHex = 0xFFFFB5CE,
            sparkleHex = 0xFFFFFAF0,
        ) {
            drawShoulders(0xFFD92B36.toInt(), 0xFFFFCB42.toInt(), 0xFFFFFCF7.toInt())
            // MASSIVE adorable tall corgi ears!
            drawTriangle(5, 16, 6, 3, 13, 11, 0xFFF29A42.toInt())
            drawTriangle(26, 16, 25, 3, 18, 11, 0xFFF29A42.toInt())
            drawTriangle(7, 13, 7, 6, 11, 11, 0xFFFFA8BF.toInt())
            drawTriangle(24, 13, 24, 6, 20, 11, 0xFFFFA8BF.toInt())
            // Fluffy corgi head + white blaze & cheeks
            fillEllipse(16f, 18.5f, 9.6f, 7.8f, 0xFFF29A42.toInt())
            fillEllipse(16f, 22f, 8.6f, 4.6f, 0xFFFFFCF7.toInt())
            fillRect(14, 11, 4, 8, 0xFFFFFCF7.toInt()) // classic white forehead blaze
            // Big sparkling eyes + blush
            drawKawaiiEyes(10, 19, 15)
            drawBlush(7, 22, 19)
            // Cute heart nose & goofy sticking-out pink tongue!
            fillRect(15, 19, 2, 2, PixelCanvas32.INK)
            drawBlepMouth(16, 21)
        },

        // 17: Lantern Owl — chubby round owl with MASSIVE golden eyes & glowing red Chinatown lantern!
        PixelAvatarSpec(
            id = 17,
            titleEn = "Lantern Owl",
            titleFa = "جغد فانوس‌دار",
            bgHex = 0xFFD9E3FF,
            bgBottomHex = 0xFFA3B8FF,
            sparkleHex = 0xFFFFEA78,
        ) {
            // Plump owl body with scalloped cream belly feathers
            fillEllipse(15f, 22f, 9.5f, 9.2f, 0xFF9E6B47.toInt())
            fillEllipse(15f, 24.5f, 6.2f, 5.5f, 0xFFF5DEC0.toInt())
            set(13, 24, 0xFF9E6B47.toInt()); set(17, 24, 0xFF9E6B47.toInt()); set(15, 26, 0xFF9E6B47.toInt())
            // Cute ear tufts
            drawTriangle(6, 13, 7, 6, 11, 10, 0xFF7A4D30.toInt())
            drawTriangle(24, 13, 23, 6, 19, 10, 0xFF7A4D30.toInt())
            // Owl head
            fillEllipse(15f, 14f, 9.0f, 7.6f, 0xFF9E6B47.toInt())
            // MASSIVE gleaming golden owl eyes!
            fillEllipse(11f, 14f, 4.2f, 4.2f, 0xFFFFD84D.toInt())
            fillEllipse(19f, 14f, 4.2f, 4.2f, 0xFFFFD84D.toInt())
            fillEllipse(11f, 14f, 2.5f, 2.5f, PixelCanvas32.INK)
            fillEllipse(19f, 14f, 2.5f, 2.5f, PixelCanvas32.INK)
            set(10, 12, PixelCanvas32.WHITE); set(12, 15, PixelCanvas32.WHITE)
            set(18, 12, PixelCanvas32.WHITE); set(20, 15, PixelCanvas32.WHITE)
            // Tiny golden-orange beak
            drawTriangle(13, 17, 17, 17, 15, 20, 0xFFFF9426.toInt())
            // Glowing mini red Chinatown lantern dangling on the right!
            drawLine(26, 14, 26, 18, 0xFFFFCB42.toInt())
            fillEllipse(26f, 21.5f, 3.4f, 3.6f, 0xFFE62E36.toInt())
            fillRect(24, 18, 4, 1, 0xFFFFCB42.toInt())
            fillRect(24, 25, 4, 1, 0xFFFFCB42.toInt())
            set(26, 21, 0xFFFFEA78.toInt()) // warm candle glow
            drawLine(26, 26, 26, 29, 0xFFFFCB42.toInt()) // tassel
        },

        // 18: Lucky Koi — adorable plump orange-and-white koi fish with surprised 'o' mouth & water bubbles!
        PixelAvatarSpec(
            id = 18,
            titleEn = "Lucky Koi",
            titleFa = "ماهی کوی",
            bgHex = 0xFFC7F2FF,
            bgBottomHex = 0xFF7AD8FA,
            sparkleHex = 0xFFFFFFFF,
        ) {
            // Fluttering golden-white side fins
            drawTriangle(4, 19, 10, 15, 10, 23, 0xFFFFD86B.toInt())
            drawTriangle(28, 19, 22, 15, 22, 23, 0xFFFFD86B.toInt())
            // Cute dorsal fin + tail tuft
            drawTriangle(13, 8, 16, 3, 19, 8, 0xFFFF7A33.toInt())
            // Plump snow-white koi face-on body with vivid koi orange spots!
            fillEllipse(16f, 18.5f, 9.2f, 9.6f, 0xFFFFFCF7.toInt())
            fillEllipse(16f, 11.5f, 5.4f, 3.6f, 0xFFFF6824.toInt()) // classic red-orange tancho crown spot!
            fillEllipse(10f, 22f, 3.4f, 3.2f, 0xFFFF7A33.toInt())
            fillEllipse(22f, 23f, 3.0f, 2.8f, 0xFFFF7A33.toInt())
            // Big cute wide-set koi eyes + blush
            drawKawaiiEyes(9, 20, 15)
            drawBlush(8, 21, 20)
            // Surprised cute 'o' fish mouth!
            fillEllipse(16f, 21.5f, 2.4f, 2.2f, 0xFFFF6B82.toInt())
            fillEllipse(16f, 21.5f, 1.2f, 1.1f, 0xFF9E1F32.toInt())
            // Bright cyan & white bubbles floating up top-right!
            fillEllipse(25f, 8f, 2.2f, 2.2f, 0xFF9DF2FF.toInt()); set(24, 7, PixelCanvas32.WHITE)
            fillEllipse(27.5f, 4.5f, 1.4f, 1.4f, 0xFFFFFFFF.toInt())
        },

        // 19: Chopstick Otter — cute brown sea otter with cream face hugging a giant steaming dumpling!
        PixelAvatarSpec(
            id = 19,
            titleEn = "Chopstick Otter",
            titleFa = "سمور چاپستیک",
            bgHex = 0xFFCFF7F5,
            bgBottomHex = 0xFF8BE3DF,
            sparkleHex = 0xFFFFFFFF,
        ) {
            drawShoulders(0xFF8C5B3A.toInt(), 0xFFBF8A60.toInt(), 0xFFF5DEC0.toInt())
            // Tiny round otter ears
            fillEllipse(8f, 11.5f, 2.8f, 2.8f, 0xFF7D4E30.toInt())
            fillEllipse(24f, 11.5f, 2.8f, 2.8f, 0xFF7D4E30.toInt())
            // Round otter head + creamy face oval
            fillEllipse(16f, 16.5f, 9.5f, 8.0f, 0xFF966342.toInt())
            fillEllipse(16f, 18.2f, 7.6f, 6.2f, 0xFFF7E5CE.toInt())
            // Sparkling happy eyes + rosy blush
            drawKawaiiEyes(10, 19, 14)
            drawBlush(8, 21, 18)
            // Cute diamond nose & smile
            fillEllipse(16f, 18f, 2.0f, 1.4f, 0xFF3A241A.toInt())
            drawCatMouth(16, 19)
            // Giant pearly white dumpling hugged with paws at bottom!
            fillEllipse(16f, 26.5f, 6.2f, 4.2f, 0xFFFFFCF7.toInt())
            set(14, 23, 0xFFD9CFC1.toInt()); set(16, 23, 0xFFD9CFC1.toInt()); set(18, 23, 0xFFD9CFC1.toInt()) // pleats!
            fillEllipse(10f, 26.5f, 2.4f, 2.2f, 0xFF966342.toInt()) // left otter paw
            fillEllipse(22f, 26.5f, 2.4f, 2.2f, 0xFF966342.toInt()) // right otter paw
        },

        // 20: Gold-Tooth Boss — cheeky tycoon in bowler hat with mustache & sparkling GOLD tooth!
        PixelAvatarSpec(
            id = 20,
            titleEn = "Gold-Tooth Boss",
            titleFa = "بانکدار طلایی",
            bgHex = 0xFFFFEAC4,
            bgBottomHex = 0xFFFFCA78,
            sparkleHex = 0xFFFFFAF0,
        ) {
            drawShoulders(0xFF2B2830.toInt(), 0xFFD92B36.toInt(), 0xFFFFFCF7.toInt())
            // Face
            fillEllipse(16f, 19.5f, 8.4f, 7.2f, 0xFFF5C49B.toInt())
            // Stylish 1960s black bowler hat with gold silk band!
            fillEllipse(16f, 9.2f, 7.8f, 5.2f, 0xFF28252E.toInt())
            fillRect(9, 11, 14, 2, 0xFFFFCB42.toInt()) // gleaming gold hatband
            fillRect(6, 13, 20, 2, 0xFF28252E.toInt()) // curved brim
            // Cheeky eyes + blush
            drawKawaiiEyes(11, 18, 16)
            drawBlush(9, 20, 19)
            // Huge wide grin with one SPARKLING GOLD TOOTH!
            drawWideGrin(16, 21, w = 10, goldToothOffset = 5)
            // Sparkle star right off the gold tooth!
            set(18, 20, 0xFFFFFFFF.toInt()); set(19, 21, 0xFFFFEA78.toInt())
        },

        // 21: Neon Tailor — stylish fashionista with giant hot-pink cat-eye shades & yellow measuring tape!
        PixelAvatarSpec(
            id = 21,
            titleEn = "Neon Tailor",
            titleFa = "خیاط نئونی",
            bgHex = 0xFFF5D4FF,
            bgBottomHex = 0xFFD99EFF,
            sparkleHex = 0xFFFFF5B8,
        ) {
            drawShoulders(0xFF473380.toInt(), 0xFFFF4D9E.toInt(), 0xFFFFD84D.toInt())
            // Yellow tailor's measuring tape draped across shoulders with black tick marks!
            fillRect(10, 25, 3, 7, 0xFFFFD84D.toInt())
            fillRect(19, 25, 3, 7, 0xFFFFD84D.toInt())
            set(11, 26, PixelCanvas32.INK); set(11, 28, PixelCanvas32.INK); set(11, 30, PixelCanvas32.INK)
            set(20, 26, PixelCanvas32.INK); set(20, 28, PixelCanvas32.INK); set(20, 30, PixelCanvas32.INK)
            // Stylish voluminous dark hair swoop + face
            fillEllipse(16f, 15.5f, 9.8f, 8.6f, 0xFF291D38.toInt())
            fillEllipse(16f, 19f, 7.8f, 6.8f, 0xFFF7C9A4.toInt())
            fillEllipse(14f, 10.5f, 7.5f, 3.6f, 0xFF3E2957.toInt()) // stylish purple-tinted sheen
            // Giant hot-pink 1960s cat-eye sunglasses with cyan lenses!
            drawTriangle(6, 14, 15, 16, 10, 20, 0xFFFF388E.toInt())
            drawTriangle(26, 14, 17, 16, 22, 20, 0xFFFF388E.toInt())
            fillRoundedRect(8, 15, 7, 5, 0xFFFF388E.toInt())
            fillRoundedRect(17, 15, 7, 5, 0xFFFF388E.toInt())
            fillRect(15, 16, 2, 2, 0xFFFF388E.toInt())
            fillRect(9, 16, 5, 3, 0xFF4CE8FF.toInt())
            fillRect(18, 16, 5, 3, 0xFF4CE8FF.toInt())
            set(10, 16, PixelCanvas32.WHITE); set(19, 16, PixelCanvas32.WHITE)
            // Confident cheeky smile
            drawLine(14, 22, 18, 22, 0xFFD92B68.toInt())
            set(18, 21, 0xFFD92B68.toInt())
        },

        // 22: Opera Star — cute Peking Opera performer with ornate gold-and-pom-pom headdress & face paint!
        PixelAvatarSpec(
            id = 22,
            titleEn = "Opera Star",
            titleFa = "ستاره اپرا",
            bgHex = 0xFFFFD6D9,
            bgBottomHex = 0xFFFFA8B0,
            sparkleHex = 0xFFFFEA78,
        ) {
            drawShoulders(0xFFD92332.toInt(), 0xFFFFCB42.toInt(), 0xFF2FB5C9.toInt())
            // Ornate Peking Opera crown + bouncing twin golden pom-poms!
            drawLine(9, 9, 5, 4, 0xFFFFCB42.toInt())
            drawLine(23, 9, 27, 4, 0xFFFFCB42.toInt())
            fillEllipse(5f, 4f, 2.2f, 2.2f, 0xFFFF5E7E.toInt()) // left pom-pom
            fillEllipse(27f, 4f, 2.2f, 2.2f, 0xFFFF5E7E.toInt()) // right pom-pom
            fillRoundedRect(9, 7, 14, 6, 0xFFFFCB42.toInt())
            fillEllipse(16f, 9.5f, 2.2f, 2.2f, 0xFF2FB5C9.toInt()) // jade crown jewel
            // Painted ivory theatrical face with iconic crimson opera forehead & cheek markings!
            fillEllipse(16f, 19.5f, 8.6f, 7.6f, 0xFFFFFCF7.toInt())
            drawTriangle(12, 13, 20, 13, 16, 18, 0xFFD92332.toInt()) // crimson diamond brow
            fillEllipse(10.5f, 20f, 3.0f, 2.4f, 0xFFFF7A96.toInt())
            fillEllipse(21.5f, 20f, 3.0f, 2.4f, 0xFFFF7A96.toInt())
            // Dramatic cute winged opera eyes
            drawKawaiiEyes(10, 19, 16)
            set(9, 16, 0xFFD92332.toInt()); set(22, 16, 0xFFD92332.toInt())
            // Cute ruby smile
            fillRect(14, 23, 4, 2, 0xFFD92332.toInt())
        },

        // 23: Tea Alchemist — eccentric tea brewer with spiky hair, giant glowing jade goggles & steaming cup!
        PixelAvatarSpec(
            id = 23,
            titleEn = "Tea Alchemist",
            titleFa = "عطار چای‌ساز",
            bgHex = 0xFFCFF7DB,
            bgBottomHex = 0xFF8BE8AA,
            sparkleHex = 0xFFFFF8B8,
        ) {
            drawShoulders(0xFF238A5C.toInt(), 0xFFFFCB42.toInt(), 0xFF8CF5B5.toInt())
            // Wild spiky dark scientist hair!
            fillEllipse(16f, 13.5f, 9.5f, 7.4f, 0xFF261E1C.toInt())
            drawTriangle(8, 10, 6, 4, 13, 8, 0xFF261E1C.toInt())
            drawTriangle(14, 8, 16, 3, 19, 8, 0xFF261E1C.toInt())
            drawTriangle(20, 9, 26, 4, 24, 11, 0xFF261E1C.toInt())
            // Face
            fillEllipse(16f, 19.5f, 8.0f, 6.8f, 0xFFF5C69E.toInt())
            // Giant glowing emerald alchemy goggles!
            fillEllipse(11.5f, 17f, 4.1f, 4.0f, 0xFFD99B2E.toInt())
            fillEllipse(20.5f, 17f, 4.1f, 4.0f, 0xFFD99B2E.toInt())
            fillEllipse(11.5f, 17f, 3.0f, 2.9f, 0xFF6EF5A8.toInt())
            fillEllipse(20.5f, 17f, 3.0f, 2.9f, 0xFF6EF5A8.toInt())
            fillRect(15, 16, 2, 2, 0xFFD99B2E.toInt())
            // Sparkly lens reflections + mischievous pupils
            fillRect(11, 16, 2, 2, PixelCanvas32.INK); set(10, 15, PixelCanvas32.WHITE)
            fillRect(20, 16, 2, 2, PixelCanvas32.INK); set(19, 15, PixelCanvas32.WHITE)
            // Mischievous grin
            drawLine(13, 23, 19, 22, PixelCanvas32.INK)
            set(19, 21, PixelCanvas32.INK)
            // Steaming tiny teacup on bottom-right!
            fillRoundedRect(23, 24, 6, 5, 0xFFFFFCF7.toInt())
            fillRect(24, 24, 4, 1, 0xFF42D67B.toInt())
            set(25, 22, PixelCanvas32.WHITE); set(27, 21, PixelCanvas32.WHITE)
        },

        // 24: Mott Tycoon — slicked glossy 1960s pompadour hair, cheeky eyebrow, pencil mustache & gold tie!
        PixelAvatarSpec(
            id = 24,
            titleEn = "Mott Tycoon",
            titleFa = "تاجر بزرگ",
            bgHex = 0xFFD4E6FF,
            bgBottomHex = 0xFF9BC2FA,
            sparkleHex = 0xFFFFF5B8,
        ) {
            drawShoulders(0xFF2D426B.toInt(), 0xFFFFCB42.toInt(), 0xFFFFFCF7.toInt())
            // Face
            fillEllipse(16f, 19.5f, 8.2f, 7.2f, 0xFFF5C49B.toInt())
            // Glorious oversized glossy 1960s pompadour curl!
            fillEllipse(15f, 9.5f, 9.6f, 5.2f, 0xFF22222B.toInt())
            fillEllipse(11.5f, 8.5f, 5.2f, 3.2f, 0xFF3B4259.toInt())
            drawLine(10, 7, 17, 7, PixelCanvas32.WHITE) // glossy hair highlight!
            // Sideburns
            fillRect(7, 14, 2, 5, 0xFF22222B.toInt())
            fillRect(23, 14, 2, 5, 0xFF22222B.toInt())
            // Cheeky raised eyebrow + sparkling eyes
            drawLine(10, 15, 13, 15, 0xFF22222B.toInt())
            drawLine(18, 14, 21, 13, 0xFF22222B.toInt()) // cocky raised right brow!
            drawKawaiiEyes(11, 18, 16)
            drawBlush(9, 20, 20)
            // Classic dapper pencil mustache + smirk
            drawLine(12, 22, 15, 21, 0xFF22222B.toInt())
            drawLine(17, 21, 20, 22, 0xFF22222B.toInt())
            drawLine(14, 23, 18, 23, PixelCanvas32.WHITE)
        },

        // 25: Lantern Kid — playful grinning kid in backwards red star cap & cyan paint smudge on cheek!
        PixelAvatarSpec(
            id = 25,
            titleEn = "Lantern Kid",
            titleFa = "بچه فانوس‌کش",
            bgHex = 0xFFFFF2C2,
            bgBottomHex = 0xFFFFDA78,
            sparkleHex = 0xFFFFFFFF,
        ) {
            drawShoulders(0xFF32A8D9.toInt(), 0xFFFFD84D.toInt(), 0xFFFFFCF7.toInt())
            // Cute round kid face
            fillEllipse(16f, 19.5f, 8.4f, 7.2f, 0xFFF8CCA6.toInt())
            // Backwards red baseball cap with golden star emblem!
            fillEllipse(16f, 11.5f, 8.8f, 5.2f, 0xFFE6323C.toInt())
            fillRect(22, 12, 6, 3, 0xFFAD1F28.toInt()) // backwards cap bill poking right!
            fillRect(14, 9, 4, 4, 0xFFFFD84D.toInt()) // gold star patch
            // Cute messy bangs peeking under cap
            drawTriangle(10, 14, 12, 17, 14, 14, 0xFF2B201C.toInt())
            drawTriangle(16, 14, 18, 16, 20, 14, 0xFF2B201C.toInt())
            // Big sparkling happy eyes + cheeky cyan paint smudge on left cheek!
            drawKawaiiEyes(10, 18, 16)
            drawBlush(8, 21, 20)
            fillRect(9, 20, 4, 2, 0xFF42D6F5.toInt()) // funny cyan paint smudge!
            // Big cheerful kid grin!
            drawWideGrin(16, 22, w = 8)
        },

        // 26: Fan Gossip — sly winking lady with twin buns & red ribbons peeking over a golden folding fan!
        PixelAvatarSpec(
            id = 26,
            titleEn = "Fan Gossip",
            titleFa = "بادبزن‌به‌دست",
            bgHex = 0xFFFFD9F0,
            bgBottomHex = 0xFFFFACE0,
            sparkleHex = 0xFFFFF8B8,
        ) {
            drawShoulders(0xFFE0528B.toInt(), 0xFFFFCB42.toInt(), 0xFFFFFCF7.toInt())
            // Cute twin hair buns with crimson ribbons!
            fillEllipse(7.5f, 9f, 3.6f, 3.6f, 0xFF261B29.toInt())
            fillEllipse(24.5f, 9f, 3.6f, 3.6f, 0xFF261B29.toInt())
            fillRect(9, 10, 2, 3, 0xFFD92B36.toInt())
            fillRect(21, 10, 2, 3, 0xFFD92B36.toInt())
            // Hair + face
            fillEllipse(16f, 15.5f, 9.2f, 7.6f, 0xFF261B29.toInt())
            fillEllipse(16f, 18.5f, 8.0f, 6.8f, 0xFFF8CCA6.toInt())
            // Cute bangs
            fillRect(10, 10, 12, 3, 0xFF261B29.toInt())
            // Sly winking eyes peeking right over the fan!
            drawWinkEyes(10, 18, 15)
            drawBlush(8, 21, 18)
            // Wide decorative golden & crimson folding fan held across mouth!
            drawTriangle(5, 22, 27, 22, 16, 30, 0xFFFFD859.toInt())
            fillEllipse(16f, 23f, 10.5f, 3.2f, 0xFFFFD859.toInt())
            // Crimson decorative fan ribs & blossom dots
            drawLine(16, 29, 8, 21, 0xFFD92B36.toInt())
            drawLine(16, 29, 13, 20, 0xFFD92B36.toInt())
            drawLine(16, 29, 19, 20, 0xFFD92B36.toInt())
            drawLine(16, 29, 24, 21, 0xFFD92B36.toInt())
        },

        // 27: Beret Monkey — cheeky brown monkey wearing a tilted red jazz beret & sticking out tongue!
        PixelAvatarSpec(
            id = 27,
            titleEn = "Beret Monkey",
            titleFa = "میمون جازباز",
            bgHex = 0xFFD9F7E0,
            bgBottomHex = 0xFF9EE8B2,
            sparkleHex = 0xFFFFF5B8,
        ) {
            drawShoulders(0xFFFFCA36.toInt(), 0xFF7A4B2B.toInt(), 0xFFFFCA36.toInt())
            // Big cute round monkey ears!
            fillEllipse(6.5f, 18f, 3.4f, 3.6f, 0xFF8C5632.toInt())
            fillEllipse(25.5f, 18f, 3.4f, 3.6f, 0xFF8C5632.toInt())
            fillEllipse(6.5f, 18f, 1.8f, 2.0f, 0xFFF5CCA6.toInt())
            fillEllipse(25.5f, 18f, 1.8f, 2.0f, 0xFFF5CCA6.toInt())
            // Monkey head + heart-shaped tan face mask
            fillEllipse(16f, 18.5f, 8.8f, 7.8f, 0xFF8C5632.toInt())
            fillEllipse(12.5f, 17f, 4.2f, 3.6f, 0xFFF7D4AE.toInt())
            fillEllipse(19.5f, 17f, 4.2f, 3.6f, 0xFFF7D4AE.toInt())
            fillEllipse(16f, 21.5f, 6.8f, 4.4f, 0xFFF7D4AE.toInt())
            // Jaunty tilted crimson jazz beret with tiny stem!
            fillEllipse(15f, 9.5f, 9.5f, 4.0f, 0xFFD92B3B.toInt())
            drawLine(14, 5, 16, 7, 0xFF8C1924.toInt())
            // Cheeky wink + silly blep tongue!
            drawWinkEyes(10, 19, 15)
            drawBlush(8, 21, 20)
            drawBlepMouth(16, 21)
        },

        // 28: Mahjong Shark — chubby baby blue shark with cute dorsal fin, wide goofy grin & red silk vest!
        PixelAvatarSpec(
            id = 28,
            titleEn = "Mahjong Shark",
            titleFa = "کوسه ماهجونگ",
            bgHex = 0xFFC7EBFF,
            bgBottomHex = 0xFF7AC9FA,
            sparkleHex = 0xFFFFFFFF,
        ) {
            drawShoulders(0xFFD92B36.toInt(), 0xFFFFCB42.toInt(), 0xFFFFFCF7.toInt())
            // Cute dorsal fin poking up on top!
            drawTriangle(12, 10, 17, 3, 20, 10, 0xFF4C8EC2.toInt())
            // Chubby baby blue shark head + snowy white belly chin
            fillEllipse(16f, 18f, 10.2f, 8.6f, 0xFF5CA2D9.toInt())
            fillEllipse(16f, 22.5f, 8.2f, 4.6f, 0xFFFFFCF7.toInt())
            // Cute friendly wide-set sparkling eyes + blush
            drawKawaiiEyes(9, 20, 14)
            drawBlush(7, 22, 18)
            // Hilarious goofy wide toothy shark grin!
            fillRect(10, 20, 12, 4, PixelCanvas32.INK)
            for (tx in 11..20 step 2) {
                set(tx, 20, PixelCanvas32.WHITE)
                set(tx, 21, PixelCanvas32.WHITE)
                set(tx + 1, 23, PixelCanvas32.WHITE)
            }
            fillRect(12, 22, 8, 1, 0xFFFF6E8A.toInt()) // happy pink tongue inside grin
        },

        // 29: Antique Clerk — funny wide-eyed shopkeeper with GIGANTIC magnifying-glass eyes & bow tie!
        PixelAvatarSpec(
            id = 29,
            titleEn = "Antique Clerk",
            titleFa = "عتیقه‌فروش",
            bgHex = 0xFFFFEED1,
            bgBottomHex = 0xFFFFD294,
            sparkleHex = 0xFFFFFFFF,
        ) {
            drawShoulders(0xFF6B4C35.toInt(), 0xFFD92B36.toInt(), 0xFFFFFCF7.toInt())
            // Fluffy silver side-tufts + round face
            fillEllipse(7.5f, 15.5f, 3.0f, 3.6f, 0xFFD6D2CC.toInt())
            fillEllipse(24.5f, 15.5f, 3.0f, 3.6f, 0xFFD6D2CC.toInt())
            fillEllipse(16f, 18f, 8.4f, 8.0f, 0xFFF7C9A2.toInt())
            fillEllipse(16f, 11f, 6.2f, 2.2f, 0xFFD6D2CC.toInt())
            // COMICALLY HUGE magnifying-glass spectacles making eyes look giant!
            fillEllipse(11f, 17f, 5.0f, 5.0f, 0xFFFFCB42.toInt())
            fillEllipse(21f, 17f, 5.0f, 5.0f, 0xFFFFCB42.toInt())
            fillEllipse(11f, 17f, 3.8f, 3.8f, 0xFFEBFBFF.toInt())
            fillEllipse(21f, 17f, 3.8f, 3.8f, 0xFFEBFBFF.toInt())
            fillRect(15, 16, 2, 2, 0xFFFFCB42.toInt())
            // Hilariously magnified giant pupils (one slightly higher than the other!)
            fillEllipse(11f, 17.5f, 2.2f, 2.2f, PixelCanvas32.INK)
            fillEllipse(21f, 16.5f, 2.2f, 2.2f, PixelCanvas32.INK)
            set(10, 16, PixelCanvas32.WHITE); set(12, 18, 0xFF9DF2FF.toInt())
            set(20, 15, PixelCanvas32.WHITE); set(22, 17, 0xFF9DF2FF.toInt())
            // Cute surprised 'o' smile + bright red bow tie!
            fillEllipse(16f, 23f, 1.8f, 1.5f, 0xFF9E1F2A.toInt())
            drawTriangle(11, 26, 11, 30, 15, 28, 0xFFD92B36.toInt())
            drawTriangle(21, 26, 21, 30, 17, 28, 0xFFD92B36.toInt())
            fillRect(15, 27, 2, 2, 0xFFFFCB42.toInt())
        },
    )

    fun specFor(avatarId: Int): PixelAvatarSpec {
        val normalized = ((avatarId % all.size) + all.size) % all.size
        return all[normalized]
    }

    /** Pure JVM 32x32 ARGB pixel raster for unit testing and bitmap creation. */
    fun renderPixels(avatarId: Int): IntArray {
        val spec = specFor(avatarId)
        return pixelCache.getOrPut(spec.id) {
            val canvas = PixelCanvas32(
                bgTop = spec.bgHex.toInt(),
                bgBottom = spec.bgBottomHex.toInt(),
                sparkle = spec.sparkleHex.toInt(),
            )
            spec.draw(canvas)
            canvas.finish()
        }
    }

    fun imageBitmapFor(avatarId: Int): ImageBitmap {
        val spec = specFor(avatarId)
        return bitmapCache.getOrPut(spec.id) {
            val pixels = renderPixels(spec.id)
            val androidBitmap = Bitmap.createBitmap(GRID_SIZE, GRID_SIZE, Bitmap.Config.ARGB_8888)
            androidBitmap.setPixels(pixels, 0, GRID_SIZE, 0, 0, GRID_SIZE, GRID_SIZE)
            androidBitmap.asImageBitmap()
        }
    }

    fun backgroundColor(avatarId: Int): Color = Color(specFor(avatarId).bgHex)
}
