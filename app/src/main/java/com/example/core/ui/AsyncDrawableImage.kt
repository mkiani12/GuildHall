package com.example.core.ui

import android.annotation.SuppressLint
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.example.core.theme.MahoganyInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

internal data class DrawableBitmapCacheKey(
    @DrawableRes val resId: Int,
    val widthBucketPx: Int,
    val heightBucketPx: Int,
)

/**
 * Shared LRU cache of subsampled [ImageBitmap]s decoded on [Dispatchers.IO].
 * Prevents decoding multi-megabyte `drawable-nodpi` JPEGs synchronously on the main thread
 * during cold-start Frame 0 composition, which otherwise stalls Android's SurfaceSyncGroup (>1000ms).
 */
internal object AsyncDrawableBitmapCache {
    private val maxCacheBytes: Int = run {
        val maxMem = Runtime.getRuntime().maxMemory()
        ((maxMem / 10L).coerceIn(10L * 1024L * 1024L, 32L * 1024L * 1024L)).toInt()
    }

    private val cache = object : LruCache<DrawableBitmapCacheKey, ImageBitmap>(maxCacheBytes) {
        override fun sizeOf(key: DrawableBitmapCacheKey, value: ImageBitmap): Int {
            val bytes = runCatching {
                value.asAndroidBitmap().allocationByteCount.toLong()
            }.getOrElse {
                value.width.toLong() * value.height.toLong() * 2L
            }
            return bytes.coerceIn(1024L, Int.MAX_VALUE.toLong()).toInt()
        }
    }

    fun get(key: DrawableBitmapCacheKey): ImageBitmap? = cache.get(key)

    fun put(key: DrawableBitmapCacheKey, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun bucketPx(px: Int, maxPx: Int = 1088): Int {
        val clamped = px.coerceIn(96, maxPx)
        return ((clamped + 63) / 64) * 64
    }

    fun computeInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        var inSampleSize = 1
        if (rawHeight > reqHeight || rawWidth > reqWidth) {
            val halfHeight = rawHeight / 2
            val halfWidth = rawWidth / 2
            while (
                halfHeight / inSampleSize >= reqHeight &&
                halfWidth / inSampleSize >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }
        return max(1, inSampleSize)
    }

    private val isRobolectricRuntime: Boolean by lazy {
        android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    }

    private val syncTestDecodeThreadLocal: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }

    internal var allowSyncTestDecodeInRobolectric: Boolean
        get() = syncTestDecodeThreadLocal.get() == true
        set(value) {
            if (value) {
                syncTestDecodeThreadLocal.set(true)
            } else {
                syncTestDecodeThreadLocal.remove()
            }
        }

    internal inline fun <T> withSyncTestDecodeInRobolectric(block: () -> T): T {
        val previous = allowSyncTestDecodeInRobolectric
        allowSyncTestDecodeInRobolectric = true
        return try {
            block()
        } finally {
            allowSyncTestDecodeInRobolectric = previous
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val decodeDispatcher = Dispatchers.IO.limitedParallelism(2)

    fun shouldSkipAsyncDecodeInTests(): Boolean = isRobolectricRuntime && !allowSyncTestDecodeInRobolectric

    fun shouldUseSyncDecodeInTests(): Boolean = isRobolectricRuntime && allowSyncTestDecodeInRobolectric

    fun ioDispatcher() = decodeDispatcher

    private val webpAlphaCache = java.util.concurrent.ConcurrentHashMap<Int, Boolean>()

    /**
     * Pure RIFF/WebP header alpha inspector (RFC 9649 / WebP container spec).
     * - `VP8 ` (lossy without extended header): never has alpha -> `false`.
     * - `VP8X` (extended format): alpha flag is bit 4 (`0x10`) of flags byte at offset 20.
     * - `VP8L` (lossless bitstream): signature `0x2F` at offset 20, `alpha_is_used` is bit 4 (`0x10`) of byte 24.
     * Any unrecognized or truncated header fails safe to `true` (keeps ARGB_8888).
     */
    internal fun webpHeaderHasAlpha(header: ByteArray, length: Int = header.size): Boolean {
        if (length < 16) return true
        val isRiff = header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte()
        val isWebp = header[8] == 'W'.code.toByte() &&
            header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() &&
            header[11] == 'P'.code.toByte()
        if (!isRiff || !isWebp) return true

        val c0 = header[12].toInt().toChar()
        val c1 = header[13].toInt().toChar()
        val c2 = header[14].toInt().toChar()
        val c3 = header[15].toInt().toChar()
        return when {
            c0 == 'V' && c1 == 'P' && c2 == '8' && c3 == ' ' -> false
            c0 == 'V' && c1 == 'P' && c2 == '8' && c3 == 'X' ->
                length < 21 || (header[20].toInt() and 0x10) != 0
            c0 == 'V' && c1 == 'P' && c2 == '8' && c3 == 'L' ->
                length < 25 || header[20].toInt() != 0x2F || (header[24].toInt() and 0x10) != 0
            else -> true
        }
    }

    // Bundled drawable-nodpi WebPs are read as raw bytes for header inspection; lint's @RawRes
    // expectation does not model this drawable inspection path.
    @SuppressLint("ResourceType")
    private fun detectWebpAlpha(resources: Resources, @DrawableRes resId: Int): Boolean {
        webpAlphaCache[resId]?.let { return it }
        val detected = runCatching {
            resources.openRawResource(resId).use { input ->
                val header = ByteArray(30)
                val read = input.read(header)
                webpHeaderHasAlpha(header, read.coerceAtLeast(0))
            }
        }.getOrDefault(true)
        webpAlphaCache[resId] = detected
        return detected
    }

    internal fun shouldUseRgb565(mimeType: String?, hasAlpha: Boolean): Boolean {
        return mimeType == "image/jpeg" ||
            (mimeType == "image/webp" && !hasAlpha)
    }

    /**
     * Decodes a subsampled [ImageBitmap] from [resources].
     * Callers MUST explicitly pass [allowSyncTestDecode] captured on the invoking test/main thread
     * before switching to [ioDispatcher], so worker threads never read a stale [ThreadLocal].
     */
    fun decodeSubsampled(
        resources: Resources,
        @DrawableRes resId: Int,
        reqWidthPx: Int,
        reqHeightPx: Int,
        allowSyncTestDecode: Boolean,
    ): ImageBitmap? {
        if (isRobolectricRuntime && !allowSyncTestDecode) return null
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeResource(resources, resId, boundsOpts)
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) {
                return@runCatching BitmapFactory.decodeResource(resources, resId)?.asImageBitmap()
            }
            val sampleSize = computeInSampleSize(
                rawWidth = rawW,
                rawHeight = rawH,
                reqWidth = reqWidthPx,
                reqHeight = reqHeightPx,
            )
            val mime = boundsOpts.outMimeType
            val hasAlpha = if (mime == "image/webp") detectWebpAlpha(resources, resId) else mime != "image/jpeg"
            val isOpaqueFormat = shouldUseRgb565(mime, hasAlpha)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                // Use RGB_565 for opaque JPEG & WebP artwork (halves decode RAM & doubles LRU cache capacity)
                inPreferredConfig = if (isOpaqueFormat) {
                    Bitmap.Config.RGB_565
                } else {
                    Bitmap.Config.ARGB_8888
                }
            }
            BitmapFactory.decodeResource(resources, resId, decodeOpts)?.asImageBitmap()
        }.getOrNull()
    }
}

/**
 * Off-main-thread, resolution-aware drawable [Image] for large `drawable-nodpi` illustrations,
 * banners, and icons. Commits Frame 0 immediately with [placeholderColor], decodes subsampled
 * bitmaps on a bounded IO dispatcher, and serves subsequent renders instantaneously from an LRU cache.
 */
@Composable
fun AsyncDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    placeholderColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant,
    targetWidthDp: Dp? = null,
    targetHeightDp: Dp? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    if (targetWidthDp != null && targetHeightDp != null) {
        var measuredSize by remember(resId, targetWidthDp, targetHeightDp) { mutableStateOf(IntSize.Zero) }
        val targetWidthPx = with(density) { targetWidthDp.toPx().roundToInt() }
        val targetHeightPx = with(density) { targetHeightDp.toPx().roundToInt() }
        val hasMeasured = measuredSize.width > 0 && measuredSize.height > 0
        val clampedWidthPx = if (hasMeasured) minOf(targetWidthPx, measuredSize.width) else targetWidthPx
        val clampedHeightPx = if (hasMeasured) minOf(targetHeightPx, measuredSize.height) else targetHeightPx
        val reqWidthPx = AsyncDrawableBitmapCache.bucketPx(clampedWidthPx)
        val reqHeightPx = AsyncDrawableBitmapCache.bucketPx(clampedHeightPx)
        Box(
            modifier = modifier
                .onSizeChanged { measuredSize = it }
                .background(placeholderColor)
                .then(semanticsModifier),
        ) {
            AsyncDrawableImageContent(
                resId = resId,
                reqWidthPx = reqWidthPx,
                reqHeightPx = reqHeightPx,
                contentScale = contentScale,
                alignment = alignment,
                placeholderColor = placeholderColor,
                resources = context.resources,
                readyToDecode = hasMeasured || AsyncDrawableBitmapCache.shouldUseSyncDecodeInTests(),
            )
        }
    } else {
        BoxWithConstraints(
            modifier = modifier
                .background(placeholderColor)
                .then(semanticsModifier),
        ) {
            val reqWidthPx = with(density) {
                val measured = targetWidthDp?.toPx()
                    ?: if (constraints.hasBoundedWidth && constraints.maxWidth > 0) {
                        constraints.maxWidth.toFloat()
                    } else {
                        320f * density.density
                    }
                AsyncDrawableBitmapCache.bucketPx(measured.roundToInt())
            }
            val reqHeightPx = with(density) {
                val measured = targetHeightDp?.toPx()
                    ?: if (constraints.hasBoundedHeight && constraints.maxHeight > 0) {
                        constraints.maxHeight.toFloat()
                    } else {
                        220f * density.density
                    }
                AsyncDrawableBitmapCache.bucketPx(measured.roundToInt())
            }
            AsyncDrawableImageContent(
                resId = resId,
                reqWidthPx = reqWidthPx,
                reqHeightPx = reqHeightPx,
                contentScale = contentScale,
                alignment = alignment,
                placeholderColor = placeholderColor,
                resources = context.resources,
            )
        }
    }
}

@Composable
private fun AsyncDrawableImageContent(
    @DrawableRes resId: Int,
    reqWidthPx: Int,
    reqHeightPx: Int,
    contentScale: ContentScale,
    alignment: Alignment,
    placeholderColor: Color,
    resources: Resources,
    readyToDecode: Boolean = true,
) {
    val cacheKey = remember(resId, reqWidthPx, reqHeightPx) {
        DrawableBitmapCacheKey(resId, reqWidthPx, reqHeightPx)
    }
    var bitmap by remember(cacheKey) {
        val initial = AsyncDrawableBitmapCache.get(cacheKey)
            ?: if (AsyncDrawableBitmapCache.shouldUseSyncDecodeInTests()) {
                AsyncDrawableBitmapCache.decodeSubsampled(
                    resources = resources,
                    resId = resId,
                    reqWidthPx = reqWidthPx,
                    reqHeightPx = reqHeightPx,
                    allowSyncTestDecode = true,
                )?.also { AsyncDrawableBitmapCache.put(cacheKey, it) }
            } else {
                null
            }
        mutableStateOf(initial)
    }

    LaunchedEffect(cacheKey, readyToDecode) {
        if (!readyToDecode) return@LaunchedEffect
        val allowSyncTestDecode = AsyncDrawableBitmapCache.allowSyncTestDecodeInRobolectric
        if (bitmap == null && !AsyncDrawableBitmapCache.shouldSkipAsyncDecodeInTests()) {
            val decoded = withContext(AsyncDrawableBitmapCache.ioDispatcher()) {
                AsyncDrawableBitmapCache.get(cacheKey)
                    ?: AsyncDrawableBitmapCache.decodeSubsampled(
                        resources = resources,
                        resId = resId,
                        reqWidthPx = reqWidthPx,
                        reqHeightPx = reqHeightPx,
                        allowSyncTestDecode = allowSyncTestDecode,
                    )?.also { AsyncDrawableBitmapCache.put(cacheKey, it) }
            }
            if (decoded != null) {
                bitmap = decoded
            }
        }
    }

    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap,
            contentDescription = null,
            contentScale = contentScale,
            alignment = alignment,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(placeholderColor),
        )
    }
}

/**
 * Off-main-thread, LRU-cached drawable [ImageBitmap] loader for Compose `Canvas` board art.
 * Avoids synchronous main-thread `ImageBitmap.imageResource(...)` stalls on large `drawable-nodpi` maps.
 */
@Composable
fun rememberAsyncDrawableBitmap(
    @DrawableRes resId: Int,
    reqWidthPx: Int = 1280,
    reqHeightPx: Int = 900,
): ImageBitmap? {
    val context = LocalContext.current
    val bucketW = AsyncDrawableBitmapCache.bucketPx(reqWidthPx, maxPx = 1408)
    val bucketH = AsyncDrawableBitmapCache.bucketPx(reqHeightPx, maxPx = 1408)
    val cacheKey = remember(resId, bucketW, bucketH) {
        DrawableBitmapCacheKey(resId, bucketW, bucketH)
    }
    var bitmap by remember(cacheKey) {
        val initial = AsyncDrawableBitmapCache.get(cacheKey)
            ?: if (AsyncDrawableBitmapCache.shouldUseSyncDecodeInTests()) {
                AsyncDrawableBitmapCache.decodeSubsampled(
                    resources = context.resources,
                    resId = resId,
                    reqWidthPx = bucketW,
                    reqHeightPx = bucketH,
                    allowSyncTestDecode = true,
                )?.also { AsyncDrawableBitmapCache.put(cacheKey, it) }
            } else {
                null
            }
        mutableStateOf(initial)
    }
    LaunchedEffect(cacheKey) {
        val allowSyncTestDecode = AsyncDrawableBitmapCache.allowSyncTestDecodeInRobolectric
        if (bitmap == null && !AsyncDrawableBitmapCache.shouldSkipAsyncDecodeInTests()) {
            val decoded = withContext(AsyncDrawableBitmapCache.ioDispatcher()) {
                AsyncDrawableBitmapCache.get(cacheKey)
                    ?: AsyncDrawableBitmapCache.decodeSubsampled(
                        resources = context.resources,
                        resId = resId,
                        reqWidthPx = bucketW,
                        reqHeightPx = bucketH,
                        allowSyncTestDecode = allowSyncTestDecode,
                    )?.also { AsyncDrawableBitmapCache.put(cacheKey, it) }
            }
            if (decoded != null) {
                bitmap = decoded
            }
        }
    }
    return bitmap
}
