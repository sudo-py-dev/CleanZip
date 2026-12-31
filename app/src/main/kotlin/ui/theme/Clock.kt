package com.cleanzip.app.ui.theme

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private val Activity.bars get() = WindowCompat.getInsetsController(window, window.decorView)

/** The clock is white on the cobalt bar. Android's buttons below can be read on the app's own theme. */
@Composable
internal fun ClockFor(dark: Boolean) {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity, dark) {
        activity.bars.isAppearanceLightStatusBars = false
        activity.bars.isAppearanceLightNavigationBars = !dark
        onDispose {}
    }
}

/** Without [showsBars] nothing but the page is there. On a black one all signs of Android are white. */
@Composable
internal fun QuietRoom(
    showsBars: Boolean,
    isBlack: Boolean = true,
) {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity) {
        val before = activity.bars.isAppearanceLightNavigationBars
        if (isBlack) activity.bars.isAppearanceLightNavigationBars = false
        activity.bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            activity.bars.isAppearanceLightNavigationBars = before
            activity.bars.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    LaunchedEffect(activity, showsBars) {
        val all = WindowInsetsCompat.Type.systemBars()
        if (showsBars) activity.bars.show(all) else activity.bars.hide(all)
    }
}
