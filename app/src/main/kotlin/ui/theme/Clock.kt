package com.cleanzip.app.ui.theme

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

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
