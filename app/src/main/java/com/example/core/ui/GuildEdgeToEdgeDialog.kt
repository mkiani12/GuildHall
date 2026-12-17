package com.example.core.ui

import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Computes safe navigation bar padding that remains resilient and fully reactive across:
 * - Android 3-button navigation bars (portrait bottom & landscape side)
 * - Gesture navigation pills
 * - Android 15/16 enforced edge-to-edge dialogs (including Frame 1 before dialog inset dispatch)
 * - Transient/immersive system bar states (via `navigationBarsIgnoringVisibility` + Activity decorView floor)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun rememberPersistentNavBarPadding(): PaddingValues {
    val view = LocalView.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val liveNav = WindowInsets.navigationBars.asPaddingValues()
    val ignoringComposeNav = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues()

    var fallbackNav by remember(view, layoutDirection) { mutableStateOf(PaddingValues(0.dp)) }

    DisposableEffect(view, density, layoutDirection) {
        fun readFallbackInsets() {
            val viewInsets = ViewCompat.getRootWindowInsets(view)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
            val activityDecor = view.context.findHostActivity()?.window?.decorView
            val activityInsets = activityDecor?.let { decor ->
                ViewCompat.getRootWindowInsets(decor)
                    ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
            }
            val leftPx = maxOf(viewInsets?.left ?: 0, activityInsets?.left ?: 0)
            val topPx = maxOf(viewInsets?.top ?: 0, activityInsets?.top ?: 0)
            val rightPx = maxOf(viewInsets?.right ?: 0, activityInsets?.right ?: 0)
            val bottomPx = maxOf(viewInsets?.bottom ?: 0, activityInsets?.bottom ?: 0)

            val leftDp = with(density) { leftPx.toDp() }
            val topDp = with(density) { topPx.toDp() }
            val rightDp = with(density) { rightPx.toDp() }
            val bottomDp = with(density) { bottomPx.toDp() }

            val startDp = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Ltr) leftDp else rightDp
            val endDp = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Ltr) rightDp else leftDp

            fallbackNav = PaddingValues(
                start = startDp,
                top = topDp,
                end = endDp,
                bottom = bottomDp,
            )
        }

        readFallbackInsets()
        val layoutListener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            readFallbackInsets()
        }
        view.addOnLayoutChangeListener(layoutListener)
        onDispose {
            view.removeOnLayoutChangeListener(layoutListener)
        }
    }

    val start = max(
        max(liveNav.calculateLeftPadding(layoutDirection), ignoringComposeNav.calculateLeftPadding(layoutDirection)),
        fallbackNav.calculateLeftPadding(layoutDirection),
    )
    val top = max(
        max(liveNav.calculateTopPadding(), ignoringComposeNav.calculateTopPadding()),
        fallbackNav.calculateTopPadding(),
    )
    val end = max(
        max(liveNav.calculateRightPadding(layoutDirection), ignoringComposeNav.calculateRightPadding(layoutDirection)),
        fallbackNav.calculateRightPadding(layoutDirection),
    )
    val bottom = max(
        max(liveNav.calculateBottomPadding(), ignoringComposeNav.calculateBottomPadding()),
        fallbackNav.calculateBottomPadding(),
    )

    return PaddingValues(
        start = start,
        top = top,
        end = end,
        bottom = bottom,
    )
}

/**
 * Applies guaranteed bottom and horizontal safe-area clearance above Android 3-button
 * navigation bars, gesture navigation pills, display cutouts, and soft keyboards (IME).
 */
fun Modifier.guildNavBarSafePadding(extraBottom: Dp = 0.dp): Modifier = composed {
    val persistentNav = rememberPersistentNavBarPadding()
    val layoutDirection = LocalLayoutDirection.current
    val imeAndCutout = WindowInsets.ime.union(WindowInsets.displayCutout).asPaddingValues()

    val start = max(
        persistentNav.calculateLeftPadding(layoutDirection),
        imeAndCutout.calculateLeftPadding(layoutDirection),
    )
    val end = max(
        persistentNav.calculateRightPadding(layoutDirection),
        imeAndCutout.calculateRightPadding(layoutDirection),
    )
    val bottom = max(
        persistentNav.calculateBottomPadding(),
        imeAndCutout.calculateBottomPadding(),
    ) + extraBottom

    this.padding(
        start = start,
        end = end,
        bottom = bottom,
    )
}

/**
 * Applies full safe-drawing clearance (status bar, display cutout, persistent 3-button or
 * gesture navigation bar, and soft keyboard) on all four edges.
 */
fun Modifier.guildSafeDrawingPadding(): Modifier = composed {
    val persistentNav = rememberPersistentNavBarPadding()
    val safeDrawing = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current

    this.padding(
        start = max(
            safeDrawing.calculateLeftPadding(layoutDirection),
            persistentNav.calculateLeftPadding(layoutDirection),
        ),
        top = max(safeDrawing.calculateTopPadding(), persistentNav.calculateTopPadding()),
        end = max(
            safeDrawing.calculateRightPadding(layoutDirection),
            persistentNav.calculateRightPadding(layoutDirection),
        ),
        bottom = max(safeDrawing.calculateBottomPadding(), persistentNav.calculateBottomPadding()),
    )
}

/**
 * Universal edge-to-edge full-screen Dialog wrapper for GuildHall & all 4 games.
 *
 * Fixes Android 15/16 Compose Dialog inset starvation where `decorFitsSystemWindows = true`
 * caused bottom buttons (e.g., Preparation Color Picker and full-screen game overlays) to
 * render underneath Android's 3-button system navigation bar.
 *
 * @param applySafeDrawingPadding When `true` (default for card/modal dialogs), automatically
 * applies safe-drawing + persistent navigation bar insets around [content]. Set to `false`
 * for full-bleed background overlays (such as [com.example.core.preparation.GamePreparationOverlay])
 * that draw their backdrop edge-to-edge and apply [guildNavBarSafePadding] / `statusBarsPadding()`
 * on their internal header and footer.
 */
@Composable
fun GuildEdgeToEdgeDialog(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    applySafeDrawingPadding: Boolean = true,
    scrimColor: Color = Color.Transparent,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val configuration = LocalConfiguration.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = LocalView.current
        LaunchedEffect(configuration) {
            dialogView.post {
                (dialogView.parent as? DialogWindowProvider)?.window?.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                dialogView.requestLayout()
            }
        }
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                @Suppress("DEPRECATION")
                window.statusBarColor = AndroidColor.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = AndroidColor.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val attrs = window.attributes
                    if (attrs.layoutInDisplayCutoutMode !=
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    ) {
                        attrs.layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        window.attributes = attrs
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                ViewCompat.requestApplyInsets(dialogView)
            }
        }

        val scrimProgress = remember { Animatable(0f) }
        val contentProgress = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            launch {
                scrimProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                )
            }
            launch {
                contentProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = if (applySafeDrawingPadding) {
                        spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMedium,
                        )
                    } else {
                        tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    },
                )
            }
        }

        val animatedScrim = if (scrimColor == Color.Transparent) {
            Color.Transparent
        } else {
            scrimColor.copy(alpha = scrimColor.alpha * scrimProgress.value.coerceIn(0f, 1f))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(animatedScrim),
        ) {
            if (dismissOnClickOutside) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(onDismissRequest) {
                            detectTapGestures(onTap = { onDismissRequest() })
                        },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (applySafeDrawingPadding) {
                            Modifier.guildSafeDrawingPadding()
                        } else {
                            Modifier
                        },
                    )
                    .graphicsLayer {
                        val p = contentProgress.value
                        alpha = p.coerceIn(0f, 1f)
                        val startScale = if (applySafeDrawingPadding) 0.93f else 0.98f
                        val s = startScale + (1f - startScale) * p
                        scaleX = s
                        scaleY = s
                        if (applySafeDrawingPadding) {
                            translationY = (1f - p) * 20f
                        }
                    },
                contentAlignment = contentAlignment,
            ) {
                if (dismissOnClickOutside) {
                    Box(
                        modifier = Modifier.pointerInput(Unit) {
                            detectTapGestures(onTap = { /* absorb tap inside dialog content */ })
                        },
                        contentAlignment = contentAlignment,
                        content = content,
                    )
                } else {
                    content()
                }
            }
        }
    }
}
