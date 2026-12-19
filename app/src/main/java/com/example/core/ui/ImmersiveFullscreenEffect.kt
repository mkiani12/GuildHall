package com.example.core.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Unwraps nested [ContextWrapper] layers to locate the hosting [Activity], or `null` if none exists.
 * Single canonical helper shared across all GuildHall modules (do not duplicate in game screens).
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Engages Android sticky immersive full-screen mode (hiding both the system status bar and
 * navigation bar, including 3-button Samsung/OEM nav bars) while a game match screen is active,
 * and cleanly restores visible system bars upon disposing back to menus, lobbies, or settings.
 */
@Composable
fun GameImmersiveFullscreenEffect() {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(context, view, lifecycleOwner) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }

        fun enterImmersive() {
            controller?.apply {
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }

        enterImmersive()

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                enterImmersive()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller?.apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}

/**
 * Locks the hosting [Activity] to [orientation] (defaulting to
 * [ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE]) while composed, and cleanly restores the
 * previous requested orientation when disposed.
 */
@Composable
fun GameOrientationEffect(
    orientation: Int = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
) {
    val context = LocalContext.current

    DisposableEffect(context, orientation) {
        val activity = context.findActivity()
        val previousOrientation = activity?.requestedOrientation
            ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = orientation
        onDispose {
            activity?.requestedOrientation = previousOrientation
        }
    }
}

/**
 * Convenience composition combining [GameImmersiveFullscreenEffect] and [GameOrientationEffect]
 * for horizontal landscape tabletop match workspaces.
 */
@Composable
fun GameLandscapeImmersiveEffect() {
    GameImmersiveFullscreenEffect()
    GameOrientationEffect(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
}
