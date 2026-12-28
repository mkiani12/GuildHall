package com.example.core.ui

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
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

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val decodeDispatcher = Dispatchers.IO.limitedParallelism(2)

    fun shouldSkipAsyncDecodeInTests(): Boolean = isRobolectricRuntime

    fun ioDispatcher() = decodeDispatcher

    // Only bundled WebP drawables that genuinely require an alpha channel stay ARGB_8888.
    private val alphaWebpDrawables: Set<Int> = setOf(
        com.example.R.drawable.img_dow_die_face_bite,
    )

    internal fun shouldUseRgb565(mimeType: String?, @DrawableRes resId: Int): Boolean {
        return mimeType == "image/jpeg" ||
            (mimeType == "image/webp" && resId !in alphaWebpDrawables)
    }

    fun decodeSubsampled(
        resources: Resources,
        @DrawableRes resId: Int,
        reqWidthPx: Int,
        reqHeightPx: Int,
    ): ImageBitmap? {
        if (isRobolectricRuntime) return null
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
            val isOpaqueFormat = shouldUseRgb565(boundsOpts.outMimeType, resId)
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
    placeholderColor: Color = MahoganyInk,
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

        val cacheKey = remember(resId, reqWidthPx, reqHeightPx) {
            DrawableBitmapCacheKey(resId, reqWidthPx, reqHeightPx)
        }
        var bitmap by remember(cacheKey) {
            mutableStateOf(AsyncDrawableBitmapCache.get(cacheKey))
        }

        LaunchedEffect(cacheKey) {
            if (bitmap == null && !AsyncDrawableBitmapCache.shouldSkipAsyncDecodeInTests()) {
                val decoded = withContext(AsyncDrawableBitmapCache.ioDispatcher()) {
                    AsyncDrawableBitmapCache.get(cacheKey)
                        ?: AsyncDrawableBitmapCache.decodeSubsampled(
                            resources = context.resources,
                            resId = resId,
                            reqWidthPx = reqWidthPx,
                            reqHeightPx = reqHeightPx,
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
        mutableStateOf(AsyncDrawableBitmapCache.get(cacheKey))
    }
    LaunchedEffect(cacheKey) {
        if (bitmap == null && !AsyncDrawableBitmapCache.shouldSkipAsyncDecodeInTests()) {
            val decoded = withContext(AsyncDrawableBitmapCache.ioDispatcher()) {
                AsyncDrawableBitmapCache.get(cacheKey)
                    ?: AsyncDrawableBitmapCache.decodeSubsampled(
                        resources = context.resources,
                        resId = resId,
                        reqWidthPx = bucketW,
                        reqHeightPx = bucketH,
                    )?.also { AsyncDrawableBitmapCache.put(cacheKey, it) }
            }
            if (decoded != null) {
                bitmap = decoded
            }
        }
    }
    return bitmap
}
